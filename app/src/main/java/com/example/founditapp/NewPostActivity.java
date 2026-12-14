package com.example.founditapp;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NewPostActivity extends AppCompatActivity {

    public static final String EXTRA_EDIT_ITEM = DetailsActivity.EXTRA_EDIT_ITEM;

    private static final String DATE_FORMAT = "dd-MM-yyyy";

    private static final String[] CATEGORIES = {
            "Чанти",
            "Електроника",
            "Клучеви",
            "Документи",
            "Облека",
            "Паричници",
            "Разно"
    };

    private static final String[] SKOPJE_LOCATIONS = {
            "Скопје - Центар",
            "Скопје - Карпош (ФЕИТ)",
            "Скопје - Карпош",
            "Скопје - Кисела Вода",
            "Скопје - Аеродром",
            "Скопје - Ѓорче Петров",
            "Скопје - Рампа"
    };

    private final ExecutorService imageExecutor = Executors.newSingleThreadExecutor();

    private DatabaseHelper dbHelper;
    private SessionManager sessionManager;
    private FusedLocationProviderClient fusedLocationClient;

    private Spinner spCategory;
    private TextView tvLocationSummary;
    private EditText etDate;
    private ImageView ivPreview;
    private Button btnCropImage;

    private String savedImagePath = "";
    private File cameraTempFile = null;
    private Bitmap originalBitmap = null;
    private int rotationDegrees = 0;

    private Item editingItem = null;
    private double resolvedLat = 41.9981;
    private double resolvedLng = 21.4254;
    private String selectedLocationText = SKOPJE_LOCATIONS[0];
    private boolean usingCustomLocation = false;
    private boolean spinnerInitialized = false;

    private final ActivityResultLauncher<Intent> mapPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    resolvedLat = data.getDoubleExtra(MapPickerActivity.RESULT_LAT, resolvedLat);
                    resolvedLng = data.getDoubleExtra(MapPickerActivity.RESULT_LNG, resolvedLng);
                    String addr = data.getStringExtra(MapPickerActivity.RESULT_ADDRESS);
                    if (addr != null && !addr.trim().isEmpty()) {
                        selectedLocationText = addr.trim();
                    }
                    usingCustomLocation = true;
                    updateLocationSummary();
                    Toast.makeText(this, "Локацијата е избрана од мапа.", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<String> pickGalleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    imageExecutor.execute(() -> {
                        Bitmap bmp = ImageUtils.loadBitmapWithExifRotation(this, uri);
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            if (bmp != null) {
                                setNewOriginalBitmap(bmp);
                            } else {
                                Toast.makeText(this, "Не може да се вчита сликата", Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                }
            });

    private final ActivityResultLauncher<Uri> takeCameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (Boolean.TRUE.equals(success) && cameraTempFile != null && cameraTempFile.exists()) {
                    String path = cameraTempFile.getAbsolutePath();
                    imageExecutor.execute(() -> {
                        Bitmap bmp = ImageUtils.loadBitmapFromFileWithExif(path);
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            if (bmp != null) {
                                setNewOriginalBitmap(bmp);
                            }
                        });
                    });
                }
            });

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (Boolean.TRUE.equals(granted)) {
                    launchCamera();
                } else {
                    Toast.makeText(this, "Дозволата за камера е одбиена", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fine = result.get(Manifest.permission.ACCESS_FINE_LOCATION);
                Boolean coarse = result.get(Manifest.permission.ACCESS_COARSE_LOCATION);
                if (Boolean.TRUE.equals(fine) || Boolean.TRUE.equals(coarse)) {
                    fetchCurrentLocation();
                } else {
                    Toast.makeText(this, "Дозволата за локација е одбиена", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_new_post);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomPadding = Math.max(systemBars.bottom, imeInsets.bottom);
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, bottomPadding);
            return insets;
        });

        dbHelper = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        TextView tvHeader = findViewById(R.id.NewPost);
        EditText etTitle = findViewById(R.id.PostTitle);
        spCategory = findViewById(R.id.PostCategorySpinner);
        Spinner spLocation = findViewById(R.id.PostLocationSpinner);
        Button btnCurrentLocation = findViewById(R.id.UseCurrentLocationBtn);
        Button btnPickFromMap = findViewById(R.id.PickFromMapBtn);
        tvLocationSummary = findViewById(R.id.SelectedLocationSummary);
        etDate = findViewById(R.id.PostDate);
        EditText etDescription = findViewById(R.id.PostDescription);
        EditText etPhone = findViewById(R.id.PostPhone);
        EditText etEmail = findViewById(R.id.PostEmail);
        RadioGroup rgType = findViewById(R.id.PostType);
        RadioButton rbLost = findViewById(R.id.TypeLost);
        RadioButton rbFound = findViewById(R.id.TypeFound);
        ivPreview = findViewById(R.id.PostImagePreview);
        Button btnPickImage = findViewById(R.id.PickImageBtn);
        Button btnTakePhoto = findViewById(R.id.TakePhotoBtn);
        btnCropImage = findViewById(R.id.CropImageBtn);
        Button btnSave = findViewById(R.id.SavePost);
        Button btnCancel = findViewById(R.id.CancelPost);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, CATEGORIES
        );
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(categoryAdapter);

        ArrayAdapter<String> locationAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, SKOPJE_LOCATIONS
        );
        locationAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spLocation.setAdapter(locationAdapter);

        etDate.setText(getTodayDate());
        etDate.setInputType(InputType.TYPE_NULL);
        etDate.setFocusable(false);
        etDate.setFocusableInTouchMode(false);
        etDate.setCursorVisible(false);
        etDate.setClickable(true);
        etDate.setOnClickListener(v -> {
            hideKeyboard();
            showDatePickerDialog();
        });

        String currentUserEmail = sessionManager.getUserEmail();
        if (currentUserEmail != null && !currentUserEmail.trim().isEmpty()) {
            etEmail.setText(currentUserEmail.trim());
        }

        double[] initCoords = guessCoordinatesForLocation(selectedLocationText);
        resolvedLat = initCoords[0];
        resolvedLng = initCoords[1];
        updateLocationSummary();

        spLocation.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!spinnerInitialized) {
                    spinnerInitialized = true;
                    if (usingCustomLocation) return;
                }
                if (usingCustomLocation) {
                    usingCustomLocation = false;
                    return;
                }
                selectedLocationText = SKOPJE_LOCATIONS[position];
                double[] coords = guessCoordinatesForLocation(selectedLocationText);
                resolvedLat = coords[0];
                resolvedLng = coords[1];
                updateLocationSummary();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        btnCurrentLocation.setOnClickListener(v -> requestLocationAndFetch());

        btnPickFromMap.setOnClickListener(v -> {
            Intent pickIntent = new Intent(NewPostActivity.this, MapPickerActivity.class);
            pickIntent.putExtra(MapPickerActivity.EXTRA_INIT_LAT, resolvedLat);
            pickIntent.putExtra(MapPickerActivity.EXTRA_INIT_LNG, resolvedLng);
            mapPickerLauncher.launch(pickIntent);
        });

        btnPickImage.setOnClickListener(v -> pickGalleryLauncher.launch("image/*"));
        btnTakePhoto.setOnClickListener(v -> checkCameraPermissionAndLaunch());
        btnCropImage.setOnClickListener(v -> showCropOrRotateDialog());

        Object extra = extractEditItemExtra(getIntent());
        if (extra instanceof Item) {
            editingItem = (Item) extra;
            tvHeader.setText("Измени објава");
            btnSave.setText("Ажурирај");

            etTitle.setText(editingItem.getTitle());
            setSpinnerToValue(spCategory, editingItem.getCategory(), CATEGORIES.length - 1);

            if (editingItem.getDate() != null && !editingItem.getDate().trim().isEmpty()) {
                etDate.setText(editingItem.getDate());
            }
            etDescription.setText(editingItem.getDescription());

            etPhone.setText("");
            etEmail.setText("");
            splitContactToFields(editingItem.getContactInfo(), etPhone, etEmail);

            if ("НАЈДЕНО".equals(editingItem.getType())) {
                rbFound.setChecked(true);
            } else {
                rbLost.setChecked(true);
            }

            if (editingItem.getLocation() != null && !editingItem.getLocation().trim().isEmpty()) {
                selectedLocationText = editingItem.getLocation().trim();
                int spinnerIdx = indexOfIgnoreCase(SKOPJE_LOCATIONS, selectedLocationText);
                if (spinnerIdx >= 0) {
                    spLocation.setSelection(spinnerIdx);
                } else {
                    usingCustomLocation = true;
                }
            }

            if (editingItem.getLatitude() != 0.0 || editingItem.getLongitude() != 0.0) {
                resolvedLat = editingItem.getLatitude();
                resolvedLng = editingItem.getLongitude();
            }
            updateLocationSummary();

            if (editingItem.getImageUri() != null && !editingItem.getImageUri().trim().isEmpty()) {
                loadExistingImage(editingItem.getImageUri().trim());
            }
        }

        btnSave.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String category = (String) spCategory.getSelectedItem();
            String date = etDate.getText().toString().trim();
            String description = etDescription.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String email = etEmail.getText().toString().trim();

            if (title.isEmpty()) {
                etTitle.setError("Внеси наслов на предметот");
                etTitle.requestFocus();
                Toast.makeText(this, "Внеси наслов на предметот", Toast.LENGTH_SHORT).show();
                return;
            }

            if (date.isEmpty()) {
                date = getTodayDate();
                etDate.setText(date);
            } else if (isDateAfterToday(date)) {
                etDate.setError("Датумот не може да биде после денешниот ден");
                Toast.makeText(this, "Датумот не може да биде после денешниот ден.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.setError("Внеси валидна е-пошта");
                etEmail.requestFocus();
                Toast.makeText(this, "Внеси валидна е-пошта.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (description.isEmpty()) {
                description = title;
            }

            String contact = buildContactString(phone, email);
            String type = (rgType.getCheckedRadioButtonId() == rbLost.getId()) ? "ИЗГУБЕНО" : "НАЈДЕНО";

            if (editingItem != null) {
                editingItem.setTitle(title);
                editingItem.setCategory(category);
                editingItem.setLocation(selectedLocationText);
                editingItem.setDate(date);
                editingItem.setDescription(description);
                editingItem.setContactInfo(contact);
                editingItem.setType(type);
                editingItem.setLatitude(resolvedLat);
                editingItem.setLongitude(resolvedLng);
                editingItem.setImageUri(savedImagePath);

                dbHelper.updateItem(editingItem);
                Toast.makeText(this, "Објавата е успешно изменета", Toast.LENGTH_SHORT).show();
            } else {
                String ownerEmail = sessionManager.getUserEmail();
                Item newItem = new Item(
                        0, title, description, category, date, selectedLocationText,
                        resolvedLat, resolvedLng, type, contact, savedImagePath,
                        ownerEmail, Item.STATUS_ACTIVE
                );
                long insertedId = dbHelper.insertItem(newItem);
                newItem.setId((int) insertedId);
                Toast.makeText(this, "Успешно објави нов предмет", Toast.LENGTH_SHORT).show();
            }

            finish();
        });

        btnCancel.setOnClickListener(v -> finish());
    }

    private void hideKeyboard() {
        View currentFocus = getCurrentFocus();
        if (currentFocus != null) {
            currentFocus.clearFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(currentFocus.getWindowToken(), 0);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        imageExecutor.shutdown();
    }

    @SuppressWarnings("deprecation")
    private Object extractEditItemExtra(Intent intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return intent.getSerializableExtra(EXTRA_EDIT_ITEM, Item.class);
        }
        return intent.getSerializableExtra(EXTRA_EDIT_ITEM);
    }

    private String getTodayDate() {
        return new SimpleDateFormat(DATE_FORMAT, Locale.getDefault()).format(new Date());
    }

    private long getEndOfTodayMillis() {
        Calendar endOfToday = Calendar.getInstance();
        endOfToday.set(Calendar.HOUR_OF_DAY, 23);
        endOfToday.set(Calendar.MINUTE, 59);
        endOfToday.set(Calendar.SECOND, 59);
        endOfToday.set(Calendar.MILLISECOND, 999);
        return endOfToday.getTimeInMillis();
    }

    private boolean isDateAfterToday(String dateStr) {
        SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());
        sdf.setLenient(false);
        try {
            Date parsed = sdf.parse(dateStr);
            if (parsed == null) return false;
            Calendar chosenCal = Calendar.getInstance();
            chosenCal.setTime(parsed);
            chosenCal.set(Calendar.HOUR_OF_DAY, 0);
            chosenCal.set(Calendar.MINUTE, 0);
            chosenCal.set(Calendar.SECOND, 0);
            chosenCal.set(Calendar.MILLISECOND, 0);

            Calendar todayCal = Calendar.getInstance();
            todayCal.set(Calendar.HOUR_OF_DAY, 0);
            todayCal.set(Calendar.MINUTE, 0);
            todayCal.set(Calendar.SECOND, 0);
            todayCal.set(Calendar.MILLISECOND, 0);

            return chosenCal.after(todayCal);
        } catch (ParseException e) {
            return false;
        }
    }

    private void showDatePickerDialog() {
        Calendar cal = Calendar.getInstance();
        String currentText = etDate.getText().toString().trim();
        try {
            SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());
            sdf.setLenient(false);
            Date parsed = sdf.parse(currentText);
            if (parsed != null && parsed.getTime() <= getEndOfTodayMillis()) {
                cal.setTime(parsed);
            }
        } catch (Exception ignored) {
        }

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, y, m, d) -> {
                    Calendar chosen = Calendar.getInstance();
                    chosen.set(y, m, d);
                    String formatted = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault())
                            .format(chosen.getTime());
                    etDate.setText(formatted);
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        dialog.getDatePicker().setMaxDate(getEndOfTodayMillis());
        dialog.show();
    }

    private String buildContactString(String phone, String email) {
        boolean hasPhone = phone != null && !phone.trim().isEmpty();
        boolean hasEmail = email != null && !email.trim().isEmpty();
        if (hasPhone && hasEmail) {
            return phone.trim() + " | " + email.trim();
        } else if (hasPhone) {
            return phone.trim();
        } else if (hasEmail) {
            return email.trim();
        }
        return getString(R.string.contact);
    }

    private void splitContactToFields(String contactInfo, EditText etPhone, EditText etEmail) {
        if (contactInfo == null || contactInfo.trim().isEmpty()) return;
        String[] parts = contactInfo.split("\\|");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.contains("@")) {
                etEmail.setText(trimmed);
            } else if (trimmed.matches(".*[0-9].*")) {
                etPhone.setText(trimmed);
            }
        }
    }

    private void checkCameraPermissionAndLaunch() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        try {
            File cacheDir = new File(getCacheDir(), "camera_temp");
            if (!cacheDir.exists() && !cacheDir.mkdirs()) return;
            cameraTempFile = new File(cacheDir, "photo_" + System.currentTimeMillis() + ".jpg");
            Uri uri = FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", cameraTempFile
            );
            takeCameraLauncher.launch(uri);
        } catch (Exception e) {
            Toast.makeText(this, "Не може да се отвори камерата", Toast.LENGTH_SHORT).show();
        }
    }

    private void setNewOriginalBitmap(Bitmap bmp) {
        if (bmp == null) return;
        originalBitmap = bmp;
        rotationDegrees = 0;
        imageExecutor.execute(() -> {
            String localPath = ImageUtils.saveBitmapToFolder(this, originalBitmap, "item_images", "img");
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (localPath != null) {
                    savedImagePath = localPath;
                    ivPreview.setVisibility(View.VISIBLE);
                    ivPreview.setImageBitmap(originalBitmap);
                    btnCropImage.setVisibility(View.VISIBLE);
                } else {
                    Toast.makeText(this, "Не може да се зачува сликата", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void loadExistingImage(String filePath) {
        if (filePath != null && filePath.trim().startsWith("drawable:")) {
            String resName = filePath.trim().substring("drawable:".length()).trim();
            int resId = getResources().getIdentifier(resName, "drawable", getPackageName());
            if (resId != 0) {
                savedImagePath = filePath.trim();
                rotationDegrees = 0;
                ivPreview.setVisibility(View.VISIBLE);
                ivPreview.setImageResource(resId);
                btnCropImage.setVisibility(View.VISIBLE);
                imageExecutor.execute(() -> {
                    Bitmap decoded = BitmapFactory.decodeResource(getResources(), resId);
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed() && decoded != null) {
                            originalBitmap = decoded;
                        }
                    });
                });
                return;
            }
        }

        imageExecutor.execute(() -> {
            Bitmap bmp = ImageUtils.loadBitmapFromFileWithExif(filePath);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || bmp == null) return;
                originalBitmap = bmp;
                rotationDegrees = 0;
                savedImagePath = filePath;
                ivPreview.setVisibility(View.VISIBLE);
                ivPreview.setImageBitmap(bmp);
                btnCropImage.setVisibility(View.VISIBLE);
            });
        });
    }

    private void showCropOrRotateDialog() {
        if (originalBitmap == null && (savedImagePath == null || savedImagePath.trim().isEmpty())) {
            return;
        }

        String[] options = {
                "Квадратен исечок (1:1)",
                "Зумиран исечок (75%)",
                "Ротирај 90° надесно",
                "Ротирај 90° налево",
                "Врати оригинал"
        };

        new AlertDialog.Builder(this)
                .setTitle("Уреди слика")
                .setItems(options, (dialog, which) -> {
                    String pathSnapshot = savedImagePath;
                    int rotSnapshot = rotationDegrees;

                    imageExecutor.execute(() -> {
                        Bitmap baseOriginal = originalBitmap;
                        if (baseOriginal == null && pathSnapshot != null && !pathSnapshot.trim().isEmpty()) {
                            baseOriginal = ImageUtils.loadBitmapFromFileWithExif(pathSnapshot);
                        }
                        if (baseOriginal == null) return;

                        int nextRotation = rotSnapshot;
                        Bitmap result = null;
                        if (which == 0) {
                            Bitmap base = ImageUtils.rotateBitmap(baseOriginal, nextRotation);
                            result = ImageUtils.cropSquareCenter(base);
                        } else if (which == 1) {
                            Bitmap base = ImageUtils.rotateBitmap(baseOriginal, nextRotation);
                            result = ImageUtils.cropZoomCenter(base, 0.75f);
                        } else if (which == 2) {
                            nextRotation = (nextRotation + 90) % 360;
                            result = ImageUtils.rotateBitmap(baseOriginal, nextRotation);
                        } else if (which == 3) {
                            nextRotation = (nextRotation - 90 + 360) % 360;
                            result = ImageUtils.rotateBitmap(baseOriginal, nextRotation);
                        } else if (which == 4) {
                            nextRotation = 0;
                            result = baseOriginal;
                        }

                        if (result == null) return;
                        String newPath = ImageUtils.saveBitmapToFolder(this, result, "item_images", "edit");
                        Bitmap finalOriginal = baseOriginal;
                        int finalRotation = nextRotation;
                        Bitmap finalResult = result;

                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            originalBitmap = finalOriginal;
                            rotationDegrees = finalRotation;
                            if (newPath != null) {
                                savedImagePath = newPath;
                                ivPreview.setVisibility(View.VISIBLE);
                                ivPreview.setImageBitmap(finalResult);
                                btnCropImage.setVisibility(View.VISIBLE);
                                Toast.makeText(this, "Сликата е ажурирана", Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                })
                .show();
    }

    private void requestLocationAndFetch() {
        boolean hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (hasFine || hasCoarse) {
            fetchCurrentLocation();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void fetchCurrentLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Toast.makeText(this, "Се бара моменталната локација...", Toast.LENGTH_SHORT).show();
        CancellationTokenSource cts = new CancellationTokenSource();

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.getToken())
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        applyCurrentLocation(location.getLatitude(), location.getLongitude());
                    } else {
                        fusedLocationClient.getLastLocation().addOnSuccessListener(lastLoc -> {
                            if (lastLoc != null) {
                                applyCurrentLocation(lastLoc.getLatitude(), lastLoc.getLongitude());
                            } else {
                                Toast.makeText(this, "Не може да се добие локација. Вклучи GPS.", Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Грешка при читање локација", Toast.LENGTH_SHORT).show());
    }

    private void applyCurrentLocation(double lat, double lng) {
        resolvedLat = lat;
        resolvedLng = lng;
        usingCustomLocation = true;
        selectedLocationText = resolveAddressText(lat, lng);
        updateLocationSummary();
        Toast.makeText(this, "Моменталната локација е поставена", Toast.LENGTH_SHORT).show();
    }

    private String resolveAddressText(double lat, double lng) {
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

    private void updateLocationSummary() {
        if (tvLocationSummary != null) {
            tvLocationSummary.setText(String.format(Locale.US, "Одбрано: %s (%.4f, %.4f)", selectedLocationText, resolvedLat, resolvedLng));
        }
    }

    private double[] guessCoordinatesForLocation(String location) {
        String lower = location != null ? location.toLowerCase() : "";
        if (lower.contains("феит") || lower.contains("feit")) {
            return new double[]{42.0047, 21.4096};
        } else if (lower.contains("карпош")) {
            return new double[]{42.0052, 21.4083};
        } else if (lower.contains("центар")) {
            return new double[]{41.9965, 21.4314};
        } else if (lower.contains("кисела вода")) {
            return new double[]{41.9765, 21.4410};
        } else if (lower.contains("аеродром")) {
            return new double[]{41.9854, 21.4648};
        } else if (lower.contains("ѓорче")) {
            return new double[]{42.0076, 21.3518};
        } else if (lower.contains("рампа")) {
            return new double[]{41.9886, 21.4342};
        }
        return new double[]{41.9981, 21.4254};
    }

    private int indexOfIgnoreCase(String[] arr, String target) {
        for (int i = 0; i < arr.length; i++) {
            if (arr[i].equalsIgnoreCase(target)) {
                return i;
            }
        }
        return -1;
    }

    private void setSpinnerToValue(Spinner spinner, String value, int fallbackIndex) {
        if (value != null && !value.trim().isEmpty()) {
            int idx = indexOfIgnoreCase(NewPostActivity.CATEGORIES, value.trim());
            if (idx >= 0) {
                spinner.setSelection(idx);
                return;
            }
        }
        spinner.setSelection(fallbackIndex);
    }
}