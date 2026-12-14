package com.example.founditapp;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.card.MaterialCardView;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.util.MapTileIndex;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class MapFragment extends Fragment {

    private static final String ARG_FOCUS_LAT = "focus_lat";
    private static final String ARG_FOCUS_LNG = "focus_lng";
    private static final String ARG_FOCUS_TITLE = "focus_title";

    private MapView mapView;
    private DatabaseHelper dbHelper;
    private MaterialCardView pinCard;
    private TextView tvPinTitle;
    private TextView tvPinMeta;
    private Item selectedPinItem;

    public MapFragment() {

    }

    public static MapFragment newInstanceWithFocus(double lat, double lng, String title) {
        MapFragment fragment = new MapFragment();
        Bundle args = new Bundle();
        args.putDouble(ARG_FOCUS_LAT, lat);
        args.putDouble(ARG_FOCUS_LNG, lng);
        args.putString(ARG_FOCUS_TITLE, title);
        fragment.setArguments(args);
        return fragment;
    }

    public static OnlineTileSourceBase createFreeMapTileSource() {
        return new XYTileSource(
                "EsriWorldStreetMap",
                0,
                19,
                256,
                ".png",
                new String[]{
                        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"
                },
                "Tiles © Esri"
        ) {
            @Override
            public String getTileURLString(long pMapTileIndex) {
                int zoom = MapTileIndex.getZoom(pMapTileIndex);
                int y = MapTileIndex.getY(pMapTileIndex);
                int x = MapTileIndex.getX(pMapTileIndex);
                return getBaseUrl() + zoom + "/" + y + "/" + x;
            }
        };
    }

    public static void configureOsmdroid(Context context) {
        Context appCtx = context.getApplicationContext();
        Configuration.getInstance().load(appCtx, PreferenceManager.getDefaultSharedPreferences(appCtx));
        Configuration.getInstance().setUserAgentValue(appCtx.getPackageName() + "/1.0 (Android)");
        File osmBase = new File(appCtx.getCacheDir(), "osmdroid");
        Configuration.getInstance().setOsmdroidBasePath(osmBase);
        Configuration.getInstance().setOsmdroidTileCache(new File(osmBase, "tiles"));
        Configuration.getInstance().setTileDownloadThreads((short) 2);
        Configuration.getInstance().setTileDownloadMaxQueueSize((short) 20);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Context ctx = getContext();
        if (ctx != null) {
            configureOsmdroid(ctx);
            dbHelper = new DatabaseHelper(ctx);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Context ctx = getContext();
        if (ctx != null) {
            configureOsmdroid(ctx);
            if (dbHelper == null) {
                dbHelper = new DatabaseHelper(ctx);
            }
        }
        View view = inflater.inflate(R.layout.fragment_map, container, false);

        mapView = view.findViewById(R.id.osmMapView);
        SearchView searchView = view.findViewById(R.id.mapSearchView);
        pinCard = view.findViewById(R.id.selectedPinCard);
        tvPinTitle = view.findViewById(R.id.tvPinTitle);
        tvPinMeta = view.findViewById(R.id.tvPinMeta);
        Button btnMoreDetails = view.findViewById(R.id.btnPinMoreDetails);

        mapView.setTileSource(createFreeMapTileSource());
        mapView.setMultiTouchControls(true);
        mapView.setBuiltInZoomControls(false);

        IMapController controller = mapView.getController();
        Bundle args = getArguments();
        if (args != null && (args.getDouble(ARG_FOCUS_LAT) != 0.0 || args.getDouble(ARG_FOCUS_LNG) != 0.0)) {
            controller.setZoom(16.0);
            controller.setCenter(new GeoPoint(args.getDouble(ARG_FOCUS_LAT), args.getDouble(ARG_FOCUS_LNG)));
        } else {
            controller.setZoom(13.5);
            controller.setCenter(new GeoPoint(41.9981, 21.4254));
        }

        btnMoreDetails.setOnClickListener(v -> {
            if (selectedPinItem != null && isAdded()) {
                Intent intent = new Intent(requireContext(), DetailsActivity.class);
                intent.putExtra(DetailsActivity.EXTRA_ITEM, selectedPinItem);
                startActivity(intent);
            }
        });

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                if (!isAdded()) return false;
                searchLocation(query);
                searchView.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                return false;
            }
        });

        loadItemMarkers();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
            loadItemMarkers();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }

    private void loadItemMarkers() {
        if (!isAdded() || mapView == null || dbHelper == null) return;
        Context ctx = getContext();
        if (ctx == null) return;

        mapView.getOverlays().clear();

        MapEventsOverlay tapClearOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                if (pinCard != null) {
                    pinCard.setVisibility(View.GONE);
                }
                selectedPinItem = null;
                return false;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        });
        mapView.getOverlays().add(tapClearOverlay);

        Drawable resolvedIcon = createColoredPinDrawable(0xFF2E7D32);
        Drawable lostIcon = createColoredPinDrawable(ContextCompat.getColor(ctx, R.color.redText));
        Drawable foundIcon = createColoredPinDrawable(0xFF1565C0);

        List<Item> allItems = dbHelper.getAllItems();
        for (Item item : allItems) {
            if (item.getLatitude() == 0.0 && item.getLongitude() == 0.0) continue;

            GeoPoint pinPos = new GeoPoint(item.getLatitude(), item.getLongitude());
            Marker marker = new Marker(mapView);
            marker.setPosition(pinPos);
            marker.setTitle(item.getTitle());
            marker.setSnippet(item.getLocation());
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);

            if (item.isResolved()) {
                marker.setIcon(resolvedIcon);
            } else if ("ИЗГУБЕНО".equals(item.getType())) {
                marker.setIcon(lostIcon);
            } else {
                marker.setIcon(foundIcon);
            }

            marker.setOnMarkerClickListener((m, mv) -> {
                mv.getController().animateTo(m.getPosition());
                if (mv.getZoomLevelDouble() < 15.0) {
                    mv.getController().setZoom(15.5);
                }
                showPinCard(item);
                return true;
            });

            mapView.getOverlays().add(marker);
        }
        mapView.invalidate();
    }

    private Drawable createColoredPinDrawable(int fillColor) {
        Context ctx = getContext();
        if (ctx == null) return null;

        int size = (int) (30 * ctx.getResources().getDisplayMetrics().density);
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(fillColor);
        fillPaint.setStyle(Paint.Style.FILL);

        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setColor(0xFFFFFFFF);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(size * 0.1f);

        float radius = size * 0.36f;
        float cx = size / 2f;
        float cy = size * 0.42f;
        canvas.drawCircle(cx, cy, radius, fillPaint);
        canvas.drawCircle(cx, cy, radius, borderPaint);

        return new BitmapDrawable(ctx.getResources(), bitmap);
    }

    private void showPinCard(Item item) {
        selectedPinItem = item;
        String statusBadge = item.isResolved() ? " • РЕШЕНО" : "";
        tvPinTitle.setText(item.getTitle() + " (" + item.getType() + statusBadge + ")");
        tvPinMeta.setText(item.getLocation() + " • " + item.getDate() + "\n" + item.getDescription());
        pinCard.setVisibility(View.VISIBLE);
    }

    private void searchLocation(String rawQuery) {
        if (!isAdded() || mapView == null || rawQuery == null || rawQuery.trim().isEmpty()) return;
        Context ctx = getContext();
        if (ctx == null) return;

        String q = rawQuery.trim().toLowerCase();

        GeoPoint known = matchKnownSkopjePlace(q);
        if (known != null) {
            mapView.getController().animateTo(known);
            mapView.getController().setZoom(15.5);
            return;
        }

        if (Geocoder.isPresent()) {
            try {
                Geocoder geocoder = new Geocoder(ctx, new Locale("mk", "MK"));
                List<Address> list = geocoder.getFromLocationName(rawQuery.trim() + ", Скопје", 1);
                if (list != null && !list.isEmpty()) {
                    Address a = list.get(0);
                    GeoPoint found = new GeoPoint(a.getLatitude(), a.getLongitude());
                    mapView.getController().animateTo(found);
                    mapView.getController().setZoom(15.5);
                    return;
                }
            } catch (IOException ignored) {
            }
        }

        Toast.makeText(ctx, "Не е пронајдена таа локација.", Toast.LENGTH_SHORT).show();
    }

    private GeoPoint matchKnownSkopjePlace(String lower) {
        if (lower.contains("феит") || lower.contains("feit")) return new GeoPoint(42.0047, 21.4096);
        if (lower.contains("карпош")) return new GeoPoint(42.0052, 21.4083);
        if (lower.contains("центар")) return new GeoPoint(41.9965, 21.4314);
        if (lower.contains("кисела вода")) return new GeoPoint(41.9765, 21.4410);
        if (lower.contains("аеродром")) return new GeoPoint(41.9854, 21.4648);
        if (lower.contains("ѓорче")) return new GeoPoint(42.0076, 21.3518);
        if (lower.contains("рампа")) return new GeoPoint(41.9886, 21.4342);
        return null;
    }
}