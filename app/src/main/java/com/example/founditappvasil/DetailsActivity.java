package com.example.founditappvasil;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.io.File;
import java.util.regex.Matcher;

public class DetailsActivity extends AppCompatActivity {

    public static final String ItemData = "item_data";
    public static final String EXTRA_OPEN_MAP = "open_map";
    public static final String EXTRA_FOCUS_LOCATION = "focus_location";

    private Database dbHelper;
    private Item item;
    private boolean isOwner;
    private boolean isSaved;
    private String currentUserEmail = "";

    private TextView Category;
    private TextView Title;
    private ImageView DetailImage;
    private TextView Location;
    private TextView Date;
    private TextView Description;
    private TextView Contact;
    private Button btnSaveItem;
    private Button btnResolveItem;
    private Button btnEdit;
    private Button btnDelete;

    private final ActivityResultLauncher<Intent> editItemLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && item != null && item.getId() > 0) {
                    Item refreshed = dbHelper.getItemById(item.getId());
                    if (refreshed != null) {
                        item = refreshed;
                        isOwner = checkIsOwner(item);
                        bindItem();
                        updateOwnerActionsVisibility();
                        updateSaveButtonState();
                        updateResolveButtonState();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_details);

        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(true);
        insetsController.setAppearanceLightNavigationBars(false);

        int basePaddingPx = (int) (16 * getResources().getDisplayMetrics().density);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    systemBars.left + basePaddingPx,
                    systemBars.top + basePaddingPx,
                    systemBars.right + basePaddingPx,
                    systemBars.bottom + basePaddingPx
            );
            return insets;
        });

        dbHelper = new Database(this);
        currentUserEmail = resolveCurrentUserEmail();

        Category = findViewById(R.id.DetailCategory);
        Title = findViewById(R.id.DetailTitle);
        DetailImage = findViewById(R.id.DetailImage);
        Location = findViewById(R.id.DetailLocation);
        Date = findViewById(R.id.DetailDate);
        Description = findViewById(R.id.DetailDescription);
        Contact = findViewById(R.id.ContactInfo);
        btnSaveItem = findViewById(R.id.btnSaveItem);
        btnResolveItem = findViewById(R.id.btnResolveItem);
        btnEdit = findViewById(R.id.btnEdit);
        btnDelete = findViewById(R.id.btnDelete);
        Button btnBack = findViewById(R.id.btnBack);

        item = (Item) getIntent().getSerializableExtra(ItemData);
        if (item != null && item.getId() > 0) {
            Item fromDb = dbHelper.getItemById(item.getId());
            if (fromDb != null) {
                item = fromDb;
            }
        }
        isOwner = checkIsOwner(item);
        isSaved = item != null && item.getId() > 0 && dbHelper.isItemSaved(currentUserEmail, item.getId());

        bindItem();
        updateOwnerActionsVisibility();
        updateSaveButtonState();
        updateResolveButtonState();

        Location.setOnClickListener(v -> {
            if (item == null || item.getLocation() == null || item.getLocation().trim().isEmpty()) {
                Toast.makeText(this, "Нема локација за прикажување на мапа.", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent mapIntent = new Intent(DetailsActivity.this, MainActivity.class);
            mapIntent.putExtra(EXTRA_OPEN_MAP, true);
            mapIntent.putExtra(EXTRA_FOCUS_LOCATION, item.getLocation().trim());
            mapIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(mapIntent);
            finish();
        });

        Contact.setOnClickListener(v -> handleDirectContact());

        btnSaveItem.setOnClickListener(v -> toggleSaveItem());

        if (btnResolveItem != null) {
            btnResolveItem.setOnClickListener(v -> toggleResolvedStatus());
        }

        btnEdit.setOnClickListener(v -> {
            if (!isOwner) {
                Toast.makeText(this, "Можете да уредувате само сопствени објави.", Toast.LENGTH_SHORT).show();
                return;
            }
            openEditScreen();
        });

        btnDelete.setOnClickListener(v -> {
            if (!isOwner) {
                Toast.makeText(this, "Можете да бришете само сопствени објави.", Toast.LENGTH_SHORT).show();
                return;
            }
            confirmAndDelete();
        });

        btnBack.setOnClickListener(v -> finish());
    }

    private String resolveCurrentUserEmail() {
        SessionManager session = new SessionManager(this);
        String email = session.getUserEmail();
        if (email == null || email.trim().isEmpty()) {
            email = getSharedPreferences("FoundItPrefs", MODE_PRIVATE).getString("usr_email", "");
        }
        return email.trim();
    }

    private String formatContactLines(String rawContact) {
        if (rawContact == null) return "";
        String[] parts = rawContact.split("\\|");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append("\n");
                }
                sb.append(trimmed);
            }
        }
        return sb.toString();
    }

    private void toggleResolvedStatus() {
        if (!isOwner || item == null || item.getId() <= 0) {
            Toast.makeText(this, "Само сопственикот може да го менува статусот на објавата.", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean nextResolved = !item.isResolved();
        dbHelper.setItemResolved(item.getId(), nextResolved);
        item.setResolved(nextResolved);
        updateResolveButtonState();

        if (nextResolved) {
            Toast.makeText(this, "Објавата е означена како разрешена.", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Објавата е тргната од разрешени.", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateResolveButtonState() {
        if (btnResolveItem == null) return;
        if (!isOwner) {
            btnResolveItem.setVisibility(View.GONE);
            return;
        }
        btnResolveItem.setVisibility(View.VISIBLE);
        if (item != null && item.isResolved()) {
            btnResolveItem.setText("тргни од разрешени");
        } else {
            btnResolveItem.setText("означи како разрешено");
        }
    }

    private void toggleSaveItem() {
        if (item == null || item.getId() <= 0) {
            Toast.makeText(this, "Објавата не може да се зачува.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (currentUserEmail.isEmpty()) {
            Toast.makeText(this, "Нема активен кориснички профил.", Toast.LENGTH_SHORT).show();
            return;
        }

        isSaved = dbHelper.toggleSavedItem(currentUserEmail, item.getId());
        updateSaveButtonState();

        if (isSaved) {
            Toast.makeText(this, "Објавата е додадена во зачувани објави.", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Објавата е отстранета од зачувани објави.", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateSaveButtonState() {
        if (btnSaveItem == null) return;
        if (isSaved) {
            btnSaveItem.setText("отстрани ја од зачувани објави");
        } else {
            btnSaveItem.setText("зачувај објава");
        }
    }

    private void openEditScreen() {
        if (item == null || !isOwner) return;
        Intent editIntent = new Intent(DetailsActivity.this, NewItemActivity.class);
        editIntent.putExtra(NewItemActivity.EXTRA_EDIT_ITEM, item);
        editItemLauncher.launch(editIntent);
    }

    private void handleDirectContact() {
        if (item == null || item.getContact() == null || item.getContact().trim().isEmpty()) {
            Toast.makeText(this, "Нема контакт информации.", Toast.LENGTH_SHORT).show();
            return;
        }

        String rawContact = item.getContact().trim();
        String email = extractEmail(rawContact);
        String phone = extractPhone(rawContact);

        if (email != null && phone != null) {
            String[] options = {"Испрати е-пошта (" + email + ")", "Повикај (" + phone + ")"};
            new AlertDialog.Builder(this)
                    .setTitle("Контакт:")
                    .setItems(options, (dialog, which) -> {
                        if (which == 0) {
                            openEmailIntent(email);
                        } else {
                            openDialIntent(phone);
                        }
                    })
                    .show();
        } else if (email != null) {
            openEmailIntent(email);
        } else if (phone != null) {
            openDialIntent(phone);
        } else {
            Toast.makeText(this, "Контакт: " + formatContactLines(rawContact), Toast.LENGTH_SHORT).show();
        }
    }

    private String extractEmail(String text) {
        Matcher matcher = Patterns.EMAIL_ADDRESS.matcher(text);
        if (matcher.find()) {
            return matcher.group();
        }
        return null;
    }

    private String extractPhone(String text) {
        String withoutEmail = text.replaceAll("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}", "");
        String cleaned = withoutEmail.replaceAll("[^0-9+]", "");
        if (cleaned.length() >= 6) {
            return cleaned;
        }
        return null;
    }

    private void openEmailIntent(String email) {
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("mailto:" + email));
        intent.putExtra(Intent.EXTRA_SUBJECT, "Found It: " + (item != null && item.getTitle() != null ? item.getTitle() : "Предмет"));
        try {
            startActivity(Intent.createChooser(intent, "Избери апликација за е-пошта"));
        } catch (Exception e) {
            Toast.makeText(this, "Нема достапна апликација за е-пошта.", Toast.LENGTH_SHORT).show();
        }
    }

    private void openDialIntent(String phone) {
        Intent intent = new Intent(Intent.ACTION_DIAL);
        intent.setData(Uri.parse("tel:" + phone));
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Не може да се отвори телефонот.", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean checkIsOwner(Item targetItem) {
        if (targetItem == null) return false;
        String ownerEmail = targetItem.getOwnerEmail();
        if (ownerEmail == null || ownerEmail.trim().isEmpty()) return false;

        return !currentUserEmail.isEmpty()
                && ownerEmail.trim().equalsIgnoreCase(currentUserEmail);
    }

    private void updateOwnerActionsVisibility() {
        int visibility = isOwner ? View.VISIBLE : View.GONE;
        btnEdit.setVisibility(visibility);
        btnDelete.setVisibility(visibility);
        updateResolveButtonState();
    }

    private void bindItem() {
        if (item == null) return;

        Category.setText(item.getCategory());
        Title.setText(item.getTitle());
        Location.setText(getString(R.string.location) + " " + item.getLocation());
        Location.setPaintFlags(Location.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        Date.setText(getString(R.string.date) + " " + item.getDate());
        Description.setText(item.getDescription());
        String formattedContact = formatContactLines(item.getContact());
        Contact.setText(getString(R.string.contact) + (formattedContact.isEmpty() ? "" : "\n" + formattedContact));
        Contact.setPaintFlags(Contact.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);

        Bitmap bitmap = loadImageBitmap(item.getImageUri());
        if (bitmap != null) {
            DetailImage.setVisibility(View.VISIBLE);
            DetailImage.setImageBitmap(bitmap);
        } else {
            DetailImage.setVisibility(View.GONE);
        }
    }

    private Bitmap loadImageBitmap(String imagePath) {
        if (imagePath == null || imagePath.trim().isEmpty()) return null;
        String clean = imagePath.trim();

        if (clean.startsWith("android.resource://")) {
            try {
                Uri uri = Uri.parse(clean);
                String lastSegment = uri.getLastPathSegment();
                if (lastSegment != null) {
                    int resId = getResources().getIdentifier(lastSegment, "drawable", getPackageName());
                    if (resId != 0) {
                        return BitmapFactory.decodeResource(getResources(), resId);
                    }
                }
            } catch (Exception ignored) {
            }
            return null;
        }

        File imgFile = new File(clean);
        if (imgFile.exists()) {
            return BitmapFactory.decodeFile(imgFile.getAbsolutePath());
        }
        return null;
    }

    private void confirmAndDelete() {
        if (item == null || !isOwner) return;

        new AlertDialog.Builder(this)
                .setTitle("избриши објава")
                .setMessage("Дали сте сигурни дека сакате да ја избришете оваа објава?")
                .setPositiveButton("избриши", (dialog, which) -> {
                    if (item.getId() > 0) {
                        dbHelper.deleteItem(item.getId());
                    }
                    Toast.makeText(this, "Објавата е избришана.", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("откажи", null)
                .show();
    }
}