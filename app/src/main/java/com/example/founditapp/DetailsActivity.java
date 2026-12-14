package com.example.founditapp;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Locale;

public class DetailsActivity extends AppCompatActivity {
    public static final String EXTRA_ITEM = "extra_item";
    public static final String EXTRA_EDIT_ITEM = "extra_edit_item";

    private DatabaseHelper dbHelper;
    private SessionManager sessionManager;
    private Item currentItem;
    private ImageView ivImage;
    private TextView tvTitle;
    private TextView tvTypeCat;
    private TextView tvDateLoc;
    private TextView tvDesc;
    private TextView tvContact;
    private Button btnCall;
    private Button btnEmail;
    private Button btnResolve;
    private Button btnEdit;
    private Button btnDelete;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_details);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dbHelper = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);

        ivImage = findViewById(R.id.DetailImage);
        tvTitle = findViewById(R.id.DetailTitle);
        tvTypeCat = findViewById(R.id.DetailTypeCat);
        tvDateLoc = findViewById(R.id.DetailDateLoc);
        tvDesc = findViewById(R.id.DetailDesc);
        tvContact = findViewById(R.id.DetailContact);
        btnCall = findViewById(R.id.btnCallDetail);
        btnEmail = findViewById(R.id.btnEmailDetail);
        btnResolve = findViewById(R.id.btnResolveDetail);
        btnEdit = findViewById(R.id.btnEditDetail);
        btnDelete = findViewById(R.id.btnDeleteDetail);
        Button btnBack = findViewById(R.id.btnBackDetail);

        Object extra = extractItemExtra(getIntent());
        if (extra instanceof Item) {
            currentItem = (Item) extra;
            if (currentItem.getId() > 0) {
                Item fromDb = dbHelper.getItemById(currentItem.getId());
                if (fromDb != null) {
                    currentItem = fromDb;
                }
            }
            bindItemToViews(currentItem);
        }

        tvDateLoc.setOnClickListener(v -> openItemLocationOnMap());
        btnCall.setOnClickListener(v -> openPhoneDialer());
        btnEmail.setOnClickListener(v -> openEmailApp());

        btnResolve.setOnClickListener(v -> {
            if (currentItem == null || currentItem.getId() <= 0) return;
            boolean nextResolved = !currentItem.isResolved();
            dbHelper.markItemResolved(currentItem.getId(), nextResolved);
            currentItem.setStatus(nextResolved ? Item.STATUS_RESOLVED : Item.STATUS_ACTIVE);
            bindItemToViews(currentItem);
            Toast.makeText(
                    this,
                    nextResolved ? "Предметот е означен како решен/вратен." : "Предметот е вратен како активен.",
                    Toast.LENGTH_SHORT
            ).show();
        });

        btnEdit.setOnClickListener(v -> {
            if (currentItem == null) return;
            Intent editIntent = new Intent(this, NewPostActivity.class);
            editIntent.putExtra(EXTRA_EDIT_ITEM, currentItem);
            startActivity(editIntent);
        });

        btnDelete.setOnClickListener(v -> confirmAndDelete());

        btnBack.setOnClickListener(v -> finish());
    }

    private Object extractItemExtra(Intent intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return intent.getSerializableExtra(EXTRA_ITEM, Item.class);
        }
        return intent.getSerializableExtra(EXTRA_ITEM);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (currentItem != null && currentItem.getId() > 0) {
            Item refreshed = dbHelper.getItemById(currentItem.getId());
            if (refreshed != null) {
                currentItem = refreshed;
                bindItemToViews(currentItem);
            }
        }
    }

    private void bindItemToViews(Item item) {
        tvTitle.setText(item.getTitle());

        String typeLabel = "ИЗГУБЕНО".equals(item.getType()) ? "Изгубен" : "Пронајден";
        String statusText = item.isResolved() ? " [РЕШЕНО]" : "";

        tvTypeCat.setText(typeLabel + statusText + " • " + getString(R.string.category) + ": " + item.getCategory());
        tvDateLoc.setText(getString(R.string.date) + ": " + item.getDate() + " • " + getString(R.string.location) + ": " + item.getLocation());
        tvDesc.setText(item.getDescription());

        String contact = item.getContactInfo() != null ? item.getContactInfo().trim() : "";
        tvContact.setText(getString(R.string.contact) + ": " + contact);

        String extractedPhone = extractPhone(contact);
        String extractedEmail = extractEmail(contact);
        btnCall.setEnabled(!extractedPhone.isEmpty());
        btnEmail.setEnabled(!extractedEmail.isEmpty());

        bindImage(item.getImageUri());

        String currentUserEmail = sessionManager.getUserEmail();
        String ownerEmail = item.getOwnerEmail() != null ? item.getOwnerEmail().trim() : "";
        boolean canModify = !ownerEmail.isEmpty() && ownerEmail.equalsIgnoreCase(currentUserEmail);

        btnEdit.setVisibility(canModify ? View.VISIBLE : View.GONE);
        btnDelete.setVisibility(canModify ? View.VISIBLE : View.GONE);
        btnResolve.setVisibility(canModify ? View.VISIBLE : View.GONE);
        btnResolve.setText(item.isResolved() ? "Врати активно" : "Означи решено");
    }

    private void openItemLocationOnMap() {
        if (currentItem == null) return;

        double lat = currentItem.getLatitude();
        double lng = currentItem.getLongitude();

        if (lat == 0.0 && lng == 0.0) {
            double[] fallbackCoords = fallbackCoordinatesFromLocation(currentItem.getLocation());
            if (fallbackCoords != null) {
                lat = fallbackCoords[0];
                lng = fallbackCoords[1];
            }
        }

        if (lat == 0.0 && lng == 0.0) {
            Toast.makeText(this, "Овој предмет нема обележана локација на мапата.", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_OPEN_MAP, true);
        intent.putExtra(MainActivity.EXTRA_FOCUS_LAT, lat);
        intent.putExtra(MainActivity.EXTRA_FOCUS_LNG, lng);
        intent.putExtra(MainActivity.EXTRA_FOCUS_TITLE, currentItem.getTitle());
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private double[] fallbackCoordinatesFromLocation(String location) {
        if (location == null || location.trim().isEmpty()) return null;
        String lower = location.trim().toLowerCase(Locale.ROOT);
        if (lower.contains("феит") || lower.contains("feit")) return new double[]{42.0047, 21.4096};
        if (lower.contains("карпош")) return new double[]{42.0052, 21.4083};
        if (lower.contains("центар")) return new double[]{41.9965, 21.4314};
        if (lower.contains("кисела вода")) return new double[]{41.9765, 21.4410};
        if (lower.contains("аеродром")) return new double[]{41.9854, 21.4648};
        if (lower.contains("ѓорче")) return new double[]{42.0076, 21.3518};
        if (lower.contains("рампа")) return new double[]{41.9886, 21.4342};
        return null;
    }

    private void bindImage(String imagePath) {
        if (imagePath == null || imagePath.trim().isEmpty()) {
            ivImage.setVisibility(View.GONE);
            return;
        }
        String trimmed = imagePath.trim();
        if (trimmed.startsWith("drawable:")) {
            String resName = trimmed.substring("drawable:".length()).trim();
            int resId = getResources().getIdentifier(resName, "drawable", getPackageName());
            if (resId != 0) {
                ivImage.setVisibility(View.VISIBLE);
                ivImage.setImageResource(resId);
                return;
            }
        }
        try {
            Bitmap bmp = ImageUtils.loadBitmapFromFileWithExif(trimmed);
            if (bmp != null) {
                ivImage.setVisibility(View.VISIBLE);
                ivImage.setImageBitmap(bmp);
                return;
            }
            ivImage.setVisibility(View.VISIBLE);
            ivImage.setImageURI(Uri.parse(trimmed));
        } catch (Exception e) {
            ivImage.setVisibility(View.GONE);
        }
    }

    private String extractPhone(String contact) {
        if (contact == null || contact.isEmpty()) return "";
        for (String part : contact.split("\\|")) {
            String trimmed = part.trim();
            if (!trimmed.contains("@")) {
                String digits = trimmed.replaceAll("[^0-9+]", "");
                if (!digits.isEmpty()) return digits;
            }
        }
        return "";
    }

    private String extractEmail(String contact) {
        if (contact == null || contact.isEmpty()) return "";
        for (String part : contact.split("\\|")) {
            String trimmed = part.trim();
            if (trimmed.contains("@")) {
                return trimmed;
            }
        }
        return "";
    }

    private void openPhoneDialer() {
        if (currentItem == null) return;
        String phone = extractPhone(currentItem.getContactInfo());
        if (phone.isEmpty()) {
            Toast.makeText(this, "Нема внесен телефонски број", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_DIAL);
        intent.setData(Uri.parse("tel:" + phone));
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Нема апликација за повици", Toast.LENGTH_SHORT).show();
        }
    }

    private void openEmailApp() {
        if (currentItem == null) return;
        String email = extractEmail(currentItem.getContactInfo());
        if (email.isEmpty()) {
            Toast.makeText(this, "Нема внесена е-пошта", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("mailto:" + Uri.encode(email)));
        intent.putExtra(Intent.EXTRA_SUBJECT, "Found It: " + currentItem.getTitle());
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Нема апликација за е-пошта", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmAndDelete() {
        if (currentItem == null) return;

        new AlertDialog.Builder(this)
                .setTitle("Бришење на објава")
                .setMessage("Дали си сигурна дека сакаш да го избришеш предметот \"" + currentItem.getTitle() + "\"?")
                .setPositiveButton("Избриши", (dialog, which) -> {
                    if (currentItem.getId() > 0) {
                        dbHelper.deleteItem(currentItem.getId());
                    }
                    Toast.makeText(this, "Предметот е избришан", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Откажи", null)
                .show();
    }
}