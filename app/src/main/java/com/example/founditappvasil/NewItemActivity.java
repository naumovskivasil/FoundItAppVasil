package com.example.founditappvasil;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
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
import androidx.core.view.WindowInsetsControllerCompat;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NewItemActivity extends AppCompatActivity {

    public static final String EXTRA_EDIT_ITEM = "extra_edit_item";
    private static final String DATE_FORMAT = "dd.MM.yyyy";

    private ImageView ivItemPhoto;
    private Button btnPickPhoto;
    private Button btnRotatePhoto;
    private Button btnFlipPhoto;
    private EditText etLocation;
    private EditText etDate;
    private EditText etContactEmail;
    private EditText etContactPhone;
    private String savedImagePath = "";
    private double lastLat = 41.9981;
    private double lastLon = 21.4254;
    private File pendingCameraFile;
    private Database dbHelper;
    private Item editingItem = null;

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (Boolean.TRUE.equals(isGranted)) {
                    launchCamera();
                } else {
                    Toast.makeText(this, "Потребна е дозвола за камера за да сликаш.", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (Boolean.TRUE.equals(success) && pendingCameraFile != null && pendingCameraFile.exists()) {
                    savedImagePath = pendingCameraFile.getAbsolutePath();
                    showPhotoPreview(savedImagePath);
                } else if (pendingCameraFile != null && pendingCameraFile.exists()) {
                    pendingCameraFile.delete();
                }
            });

    private final ActivityResultLauncher<String> pickFromGalleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    String copiedPath = copyUriToInternalStorage(uri);
                    if (copiedPath != null) {
                        savedImagePath = copiedPath;
                        showPhotoPreview(savedImagePath);
                    } else {
                        Toast.makeText(this, "Не успеа вчитувањето на сликата.", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fineGranted = result.get(Manifest.permission.ACCESS_FINE_LOCATION);
                Boolean coarseGranted = result.get(Manifest.permission.ACCESS_COARSE_LOCATION);
                if (Boolean.TRUE.equals(fineGranted) || Boolean.TRUE.equals(coarseGranted)) {
                    fillCurrentLocation();
                } else {
                    Toast.makeText(this, "Не е одобрена дозвола за локација.", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Intent> mapPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    lastLat = result.getData().getDoubleExtra(MapPickerActivity.EXTRA_LAT, lastLat);
                    lastLon = result.getData().getDoubleExtra(MapPickerActivity.EXTRA_LON, lastLon);
                    String pickedText = result.getData().getStringExtra(MapPickerActivity.EXTRA_LOCATION_TEXT);
                    if (pickedText != null && !pickedText.trim().isEmpty()) {
                        etLocation.setText(pickedText.trim());
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_new_item);

        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(true);
        insetsController.setAppearanceLightNavigationBars(false);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dbHelper = new Database(this);

        TextView heading = findViewById(R.id.NewPostHeading);
        EditText Title = findViewById(R.id.PostTitle);
        etLocation = findViewById(R.id.PostLocation);
        Button btnUseLocation = findViewById(R.id.btnUseLocation);
        etDate = findViewById(R.id.PostDate);
        EditText Description = findViewById(R.id.PostDescription);
        etContactEmail = findViewById(R.id.PostContactEmail);
        etContactPhone = findViewById(R.id.PostContactPhone);
        RadioGroup Category = findViewById(R.id.PostCategory);
        RadioButton Lost = findViewById(R.id.CatLost);
        RadioButton Found = findViewById(R.id.CatFound);
        ivItemPhoto = findViewById(R.id.ivItemPhoto);
        btnRotatePhoto = findViewById(R.id.btnRotatePhoto);
        btnFlipPhoto = findViewById(R.id.btnFlipPhoto);
        btnPickPhoto = findViewById(R.id.btnPickPhoto);
        Button btnSave = findViewById(R.id.btnPostItem);
        Button btnCancel = findViewById(R.id.btnCancelPost);

        setupDatePicker();

        if (getIntent() != null && getIntent().hasExtra(EXTRA_EDIT_ITEM)) {
            Object raw = getIntent().getSerializableExtra(EXTRA_EDIT_ITEM);
            if (raw instanceof Item) {
                editingItem = (Item) raw;
            }
        }

        if (editingItem != null) {
            heading.setText("Уреди предмет");
            btnSave.setText("Зачувај промени");
            Title.setText(editingItem.getTitle());
            etLocation.setText(editingItem.getLocation());
            etDate.setText(normalizeDate(editingItem.getDate()));
            Description.setText(editingItem.getDescription());
            populateExistingContact(editingItem.getContact());

            if ("Најдено".equalsIgnoreCase(editingItem.getCategory())) {
                Found.setChecked(true);
            } else {
                Lost.setChecked(true);
            }

            if (editingItem.getImageUri() != null && !editingItem.getImageUri().trim().isEmpty()) {
                savedImagePath = editingItem.getImageUri().trim();
                showPhotoPreview(savedImagePath);
            }
        } else {
            etDate.setText(formatDate(new Date()));
        }

        btnUseLocation.setOnClickListener(v -> showLocationOptionsDialog());
        btnPickPhoto.setOnClickListener(v -> showPhotoSourceDialog());
        if (btnRotatePhoto != null) {
            btnRotatePhoto.setOnClickListener(v -> transformCurrentPhoto(90f, 1f));
        }
        if (btnFlipPhoto != null) {
            btnFlipPhoto.setOnClickListener(v -> transformCurrentPhoto(0f, -1f));
        }

        btnSave.setOnClickListener(v -> {
            String title = Title.getText().toString().trim();
            String location = etLocation.getText().toString().trim();
            String rawDate = etDate.getText().toString().trim();
            String description = Description.getText().toString().trim();
            String email = etContactEmail.getText().toString().trim();
            String phone = etContactPhone.getText().toString().trim();

            if (title.isEmpty() || location.isEmpty()) {
                Toast.makeText(this, "Пополнете ги задолжителните полиња и изберете локација!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (email.isEmpty() && phone.isEmpty()) {
                Toast.makeText(this, "Внесете барем е-адреса или телефон за контакт!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Внесете валидна е-адреса!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!phone.isEmpty() && phone.replaceAll("[^0-9+]", "").length() < 6) {
                Toast.makeText(this, "Внесете валиден телефонски број!", Toast.LENGTH_SHORT).show();
                return;
            }

            String date = rawDate.isEmpty() ? formatDate(new Date()) : normalizeDate(rawDate);
            String contact = buildFormattedContact(email, phone);
            String category = (Category.getCheckedRadioButtonId() == Lost.getId()) ? "Изгубено" : "Најдено";
            if (description.isEmpty()) description = title;

            SessionManager session = new SessionManager(this);
            String ownerEmail = (editingItem != null && editingItem.getOwnerEmail() != null && !editingItem.getOwnerEmail().trim().isEmpty())
                    ? editingItem.getOwnerEmail().trim()
                    : session.getUserEmail();

            if (editingItem != null) {
                Item updatedItem = new Item(
                        editingItem.getId(),
                        title,
                        category,
                        location,
                        date,
                        description,
                        contact,
                        savedImagePath,
                        ownerEmail
                );
                dbHelper.updateItem(updatedItem);
                Toast.makeText(this, "Промените се зачувани!", Toast.LENGTH_SHORT).show();
            } else {
                Item newItem = new Item(
                        -1,
                        title,
                        category,
                        location,
                        date,
                        description,
                        contact,
                        savedImagePath,
                        ownerEmail
                );
                dbHelper.insertItem(newItem);
                Toast.makeText(this, "Успешно објавено!", Toast.LENGTH_SHORT).show();
            }
            setResult(RESULT_OK);
            finish();
        });

        btnCancel.setOnClickListener(v -> finish());
    }

    private void transformCurrentPhoto(float rotateDegrees, float scaleX) {
        if (savedImagePath == null || savedImagePath.trim().isEmpty()) return;
        File currentFile = new File(savedImagePath.trim());
        if (!currentFile.exists()) return;

        Bitmap original = BitmapFactory.decodeFile(currentFile.getAbsolutePath());
        if (original == null) return;

        Matrix matrix = new Matrix();
        if (rotateDegrees != 0f) {
            matrix.postRotate(rotateDegrees);
        }
        if (scaleX != 1f) {
            matrix.preScale(scaleX, (float) 1.0);
        }

        Bitmap transformed = Bitmap.createBitmap(
                original, 0, 0, original.getWidth(), original.getHeight(), matrix, true
        );

        try {
            File outFile = createImageFile();
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                transformed.compress(Bitmap.CompressFormat.JPEG, 90, fos);
                fos.flush();
            }
            savedImagePath = outFile.getAbsolutePath();
            final String previewPath = savedImagePath;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    showPhotoPreview(previewPath);
                }
            });
        } catch (IOException e) {
            Toast.makeText(this, "Не успеа измената на сликата.", Toast.LENGTH_SHORT).show();
        } finally {
            if (transformed != original) {
                original.recycle();
            }
            transformed.recycle();
        }
    }

    private void setupDatePicker() {
        etDate.setFocusable(false);
        etDate.setClickable(true);
        etDate.setCursorVisible(false);

        View.OnClickListener openPicker = v -> {
            Calendar cal = Calendar.getInstance();
            String existing = etDate.getText().toString().trim();
            if (!existing.isEmpty()) {
                try {
                    Date parsed = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault()).parse(existing);
                    if (parsed != null) {
                        cal.setTime(parsed);
                    }
                } catch (ParseException ignored) {
                }
            }

            new DatePickerDialog(
                    this,
                    (view, year, month, dayOfMonth) -> {
                        Calendar picked = Calendar.getInstance();
                        picked.set(year, month, dayOfMonth);
                        etDate.setText(formatDate(picked.getTime()));
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
            ).show();
        };

        etDate.setOnClickListener(openPicker);
    }

    private String formatDate(Date date) {
        return new SimpleDateFormat(DATE_FORMAT, Locale.getDefault()).format(date);
    }

    private String normalizeDate(String input) {
        if (input == null || input.trim().isEmpty()) {
            return formatDate(new Date());
        }
        String clean = input.trim();
        String[] patterns = {DATE_FORMAT, "yyyy-MM-dd", "dd/MM/yyyy", "MM/dd/yyyy"};
        for (String pattern : patterns) {
            try {
                Date parsed = new SimpleDateFormat(pattern, Locale.US).parse(clean);
                if (parsed != null) {
                    return formatDate(parsed);
                }
            } catch (ParseException ignored) {
            }
        }
        return clean;
    }

    private String buildFormattedContact(String email, String phone) {
        StringBuilder sb = new StringBuilder();
        if (!TextUtils.isEmpty(email)) {
            sb.append("Е-адреса: ").append(email.trim());
        }
        if (!TextUtils.isEmpty(phone)) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append("Телефон: ").append(phone.trim());
        }
        return sb.toString();
    }

    private void populateExistingContact(String contactRaw) {
        if (TextUtils.isEmpty(contactRaw)) return;
        String[] parts = contactRaw.split("\\|");
        for (String rawPart : parts) {
            String part = rawPart.trim();
            String lower = part.toLowerCase(Locale.ROOT);
            if (lower.startsWith("е-адреса:") || lower.startsWith("е-пошта:") || lower.startsWith("email:") || Patterns.EMAIL_ADDRESS.matcher(part).matches()) {
                String cleaned = part.replaceFirst("(?i)^(е-адреса|е-пошта|email)\\s*:\\s*", "").trim();
                etContactEmail.setText(cleaned);
            } else if (lower.startsWith("телефон:") || lower.startsWith("phone:") || part.matches(".*[0-9]{5,}.*")) {
                String cleaned = part.replaceFirst("(?i)^(телефон|phone)\\s*:\\s*", "").trim();
                etContactPhone.setText(cleaned);
            } else if (etContactEmail.getText().toString().trim().isEmpty()) {
                etContactEmail.setText(part);
            }
        }
    }

    private void showLocationOptionsDialog() {
        String[] options = {
                "избери од мапа",
                "моментална локација"
        };
        new AlertDialog.Builder(this)
                .setTitle("Локација на предметот")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        openMapPicker();
                    } else {
                        checkLocationPermissionAndFetch();
                    }
                })
                .show();
    }

    private void openMapPicker() {
        Intent intent = new Intent(this, MapPickerActivity.class);
        intent.putExtra(MapPickerActivity.EXTRA_LAT, lastLat);
        intent.putExtra(MapPickerActivity.EXTRA_LON, lastLon);
        mapPickerLauncher.launch(intent);
    }

    private void checkLocationPermissionAndFetch() {
        boolean fineOk = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarseOk = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;

        if (fineOk || coarseOk) {
            fillCurrentLocation();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    @SuppressLint("MissingPermission")
    private void fillCurrentLocation() {
        LocationManager locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (locationManager == null) {
            Toast.makeText(this, "Сервисот за локација не е достапен.", Toast.LENGTH_SHORT).show();
            return;
        }

        Location bestLocation = null;
        for (String provider : locationManager.getProviders(true)) {
            Location loc = locationManager.getLastKnownLocation(provider);
            if (loc != null && (bestLocation == null || loc.getAccuracy() < bestLocation.getAccuracy())) {
                bestLocation = loc;
            }
        }

        if (bestLocation == null) {
            Toast.makeText(this, "Не може да се најде моменталната локација.", Toast.LENGTH_SHORT).show();
            return;
        }

        lastLat = bestLocation.getLatitude();
        lastLon = bestLocation.getLongitude();
        etLocation.setText(resolveAddressText(bestLocation));
    }

    private String resolveAddressText(Location loc) {
        try {
            Geocoder geocoder = new Geocoder(this, new Locale("mk", "MK"));
            List<Address> addresses = geocoder.getFromLocation(loc.getLatitude(), loc.getLongitude(), 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address addr = addresses.get(0);
                String street = addr.getThoroughfare();
                String subLocality = addr.getSubLocality();
                String locality = addr.getLocality();

                StringBuilder sb = new StringBuilder();
                if (street != null && !street.isEmpty()) sb.append(street);
                if (subLocality != null && !subLocality.isEmpty()) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(subLocality);
                }
                if (locality != null && !locality.isEmpty()) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(locality);
                }
                if (sb.length() > 0) return sb.toString();
            }
        } catch (IOException ignored) {
        }
        return String.format(Locale.US, "%.5f, %.5f", loc.getLatitude(), loc.getLongitude());
    }

    private void showPhotoSourceDialog() {
        String[] options = {"сликај со камера", "избери од галерија"};
        new AlertDialog.Builder(this)
                .setTitle(savedImagePath.isEmpty() ? "додај фотографија" : "смени фотографија")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        checkCameraPermissionAndLaunch();
                    } else {
                        pickFromGalleryLauncher.launch("image/*");
                    }
                })
                .show();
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
            File photoFile = createImageFile();
            pendingCameraFile = photoFile;
            Uri pendingCameraUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    photoFile
            );
            takePictureLauncher.launch(pendingCameraUri);
        } catch (IOException e) {
            Toast.makeText(this, "Грешка при отворање на камерата.", Toast.LENGTH_SHORT).show();
        }
    }

    private File createImageFile() throws IOException {
        File dir = new File(getFilesDir(), "item_images");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Не може да се креира директориум за слики");
        }
        String fileName = "item_" + System.currentTimeMillis() + ".jpg";
        return new File(dir, fileName);
    }

    private String copyUriToInternalStorage(Uri sourceUri) {
        try (InputStream in = getContentResolver().openInputStream(sourceUri)) {
            if (in == null) return null;
            File outFile = createImageFile();
            try (OutputStream out = new FileOutputStream(outFile)) {
                byte[] buffer = new byte[4096];
                int len;
                while ((len = in.read(buffer)) != -1) {
                    out.write(buffer, 0, len);
                }
                out.flush();
            }
            return outFile.getAbsolutePath();
        } catch (IOException e) {
            return null;
        }
    }

    private void showPhotoPreview(String imagePath) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(imagePath, bounds);

        int inSampleSize = 1;
        while ((bounds.outWidth / inSampleSize) > 1200 || (bounds.outHeight / inSampleSize) > 1200) {
            inSampleSize *= 2;
        }

        BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
        decodeOpts.inSampleSize = inSampleSize;
        Bitmap bitmap = BitmapFactory.decodeFile(imagePath, decodeOpts);

        if (bitmap != null) {
            ivItemPhoto.setVisibility(ImageView.VISIBLE);
            ivItemPhoto.setImageBitmap(bitmap);
            if (btnRotatePhoto != null) {
                btnRotatePhoto.setVisibility(Button.VISIBLE);
            }
            if (btnFlipPhoto != null) {
                btnFlipPhoto.setVisibility(Button.VISIBLE);
            }
            btnPickPhoto.setVisibility(Button.VISIBLE);
            btnPickPhoto.setText("смени фотографија");
        }
    }
}