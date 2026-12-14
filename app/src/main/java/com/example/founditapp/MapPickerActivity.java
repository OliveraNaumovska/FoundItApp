package com.example.founditapp;

import android.content.Intent;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.widget.Button;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.osmdroid.api.IMapController;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class MapPickerActivity extends AppCompatActivity {

    public static final String EXTRA_INIT_LAT = "init_lat";
    public static final String EXTRA_INIT_LNG = "init_lng";
    public static final String RESULT_LAT = "result_lat";
    public static final String RESULT_LNG = "result_lng";
    public static final String RESULT_ADDRESS = "result_address";

    private MapView mapView;
    private TextView tvPickedCoords;
    private Marker pickedMarker;

    private double selectedLat = 41.9981;
    private double selectedLng = 21.4254;
    private String selectedAddress = "Скопје - Центар";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        MapFragment.configureOsmdroid(this);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_map_picker);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        selectedLat = getIntent().getDoubleExtra(EXTRA_INIT_LAT, 41.9981);
        selectedLng = getIntent().getDoubleExtra(EXTRA_INIT_LNG, 21.4254);

        SearchView searchView = findViewById(R.id.pickerSearchView);
        tvPickedCoords = findViewById(R.id.tvPickedCoords);
        mapView = findViewById(R.id.pickerMapView);
        Button btnCancel = findViewById(R.id.btnCancelPick);
        Button btnConfirm = findViewById(R.id.btnConfirmPick);

        mapView.setTileSource(MapFragment.createFreeMapTileSource());
        mapView.setMultiTouchControls(true);
        mapView.setBuiltInZoomControls(false);

        IMapController controller = mapView.getController();
        controller.setZoom(15.0);
        GeoPoint startPoint = new GeoPoint(selectedLat, selectedLng);
        controller.setCenter(startPoint);

        selectedAddress = resolveAddress(selectedLat, selectedLng);
        placePickedMarker(startPoint);

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchAndSelectLocation(query);
                searchView.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                return false;
            }
        });

        MapEventsOverlay eventsOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                if (p == null) return false;
                selectedLat = p.getLatitude();
                selectedLng = p.getLongitude();
                selectedAddress = resolveAddress(selectedLat, selectedLng);
                placePickedMarker(p);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        });
        mapView.getOverlays().add(0, eventsOverlay);

        btnCancel.setOnClickListener(v -> finish());
        btnConfirm.setOnClickListener(v -> {
            Intent data = new Intent();
            data.putExtra(RESULT_LAT, selectedLat);
            data.putExtra(RESULT_LNG, selectedLng);
            data.putExtra(RESULT_ADDRESS, selectedAddress);
            setResult(RESULT_OK, data);
            finish();
        });
    }

    private void searchAndSelectLocation(String rawQuery) {
        if (mapView == null || rawQuery == null || rawQuery.trim().isEmpty()) return;
        String q = rawQuery.trim().toLowerCase();

        GeoPoint known = matchKnownSkopjePlace(q);
        if (known != null) {
            selectedLat = known.getLatitude();
            selectedLng = known.getLongitude();
            selectedAddress = rawQuery.trim();
            mapView.getController().animateTo(known);
            mapView.getController().setZoom(15.5);
            placePickedMarker(known);
            return;
        }

        if (Geocoder.isPresent()) {
            try {
                Geocoder geocoder = new Geocoder(this, new Locale("mk", "MK"));
                List<Address> list = geocoder.getFromLocationName(rawQuery.trim() + ", Скопје", 1);
                if (list != null && !list.isEmpty()) {
                    Address a = list.get(0);
                    GeoPoint found = new GeoPoint(a.getLatitude(), a.getLongitude());
                    selectedLat = a.getLatitude();
                    selectedLng = a.getLongitude();
                    selectedAddress = resolveAddress(selectedLat, selectedLng);
                    mapView.getController().animateTo(found);
                    mapView.getController().setZoom(15.5);
                    placePickedMarker(found);
                    return;
                }
            } catch (IOException ignored) {
            }
        }

        Toast.makeText(this, "Не е пронајдена таа локација.", Toast.LENGTH_SHORT).show();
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

    private void placePickedMarker(GeoPoint point) {
        if (pickedMarker != null) {
            mapView.getOverlays().remove(pickedMarker);
        }
        pickedMarker = new Marker(mapView);
        pickedMarker.setPosition(point);
        pickedMarker.setTitle("Избрана локација");
        pickedMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        mapView.getOverlays().add(pickedMarker);
        mapView.invalidate();

        tvPickedCoords.setText(String.format(
                Locale.US, "%s\nКоординати: %.5f, %.5f",
                selectedAddress, selectedLat, selectedLng
        ));
    }

    private String resolveAddress(double lat, double lng) {
        if (Geocoder.isPresent()) {
            try {
                Geocoder geocoder = new Geocoder(this, new Locale("mk", "MK"));
                List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address addr = addresses.get(0);
                    String street = addr.getThoroughfare();
                    String locality = addr.getLocality();
                    if (street != null && locality != null) {
                        return street + ", " + locality;
                    } else if (street != null) {
                        return street;
                    } else if (addr.getAddressLine(0) != null) {
                        return addr.getAddressLine(0);
                    }
                }
            } catch (IOException ignored) {
            }
        }
        return String.format(Locale.US, "Локација (%.4f, %.4f)", lat, lng);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }
}