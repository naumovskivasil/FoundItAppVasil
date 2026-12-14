package com.example.founditappvasil;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.SearchView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class ResolvedActivity extends AppCompatActivity {

    private static final String[] DATE_FORMATS = {
            "dd/MM/yyyy", "d/M/yyyy", "dd.MM.yyyy", "d.M.yyyy",
            "yyyy-MM-dd", "dd-MM-yyyy", "d-M-yyyy"
    };

    private Database db;
    private Toolbar resolvedToolbar;
    private TextView tvResolvedActiveFilters;
    private RecyclerView rvResolved;
    private TextView tvEmptyResolved;
    private SearchView searchResolved;
    private ItemAdapter adapter;
    private final List<Item> allResolvedItems = new ArrayList<>();
    private final List<Item> displayedResolvedItems = new ArrayList<>();
    private String currentQuery = "";
    private DateSortHelper.Order sortOrder = DateSortHelper.Order.DESC;
    private boolean onlyLast30Days = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_resolved);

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

        resolvedToolbar = findViewById(R.id.resolvedToolbar);
        tvResolvedActiveFilters = findViewById(R.id.tvResolvedActiveFilters);
        if (resolvedToolbar != null) {
            setSupportActionBar(resolvedToolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayShowTitleEnabled(false);
            }
            resolvedToolbar.setTitle("");
            resolvedToolbar.setSubtitle(null);
            updateResolvedSelectionIndicator();
        }

        db = new Database(this);
        rvResolved = findViewById(R.id.rvResolvedItems);
        tvEmptyResolved = findViewById(R.id.tvEmptyResolved);
        searchResolved = findViewById(R.id.searchResolvedItems);
        Button btnBack = findViewById(R.id.btnBackResolved);

        setupSearchView();

        rvResolved.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ItemAdapter(this, displayedResolvedItems);
        rvResolved.setAdapter(adapter);

        btnBack.setOnClickListener(v -> finish());

        loadResolvedItems();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_resolved_options, menu);
        MenuItem optionsItem = menu.findItem(R.id.action_resolved_options);
        if (optionsItem != null && optionsItem.getActionView() != null) {
            optionsItem.getActionView().setOnClickListener(this::showResolvedOptionsPopup);
        }
        updateMenuTitles(menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        updateMenuTitles(menu);
        return super.onPrepareOptionsMenu(menu);
    }

    private void showResolvedOptionsPopup(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.menu_resolved_options, popup.getMenu());
        popup.getMenu().removeItem(R.id.action_resolved_options);
        for (int i = 0; i < popup.getMenu().size(); i++) {
            MenuItem mi = popup.getMenu().getItem(i);
            if (mi.getItemId() != R.id.action_resolved_options) {
                mi.setVisible(true);
            }
        }
        updateMenuTitles(popup.getMenu());
        popup.setOnMenuItemClickListener(this::onOptionsItemSelected);
        popup.show();
    }

    private void updateMenuTitles(Menu menu) {
        if (menu == null) return;
        MenuItem descItem = menu.findItem(R.id.action_resolved_sort_desc);
        MenuItem ascItem = menu.findItem(R.id.action_resolved_sort_asc);
        MenuItem last30Item = menu.findItem(R.id.action_resolved_last_30_days);

        if (descItem != null) {
            descItem.setTitle(sortOrder == DateSortHelper.Order.DESC ? "✓ датум: опаѓачки" : "датум: опаѓачки");
        }
        if (ascItem != null) {
            ascItem.setTitle(sortOrder == DateSortHelper.Order.ASC ? "✓ датум: растечки" : "датум: растечки");
        }
        if (last30Item != null) {
            last30Item.setTitle(onlyLast30Days
                    ? "✓ само во последните 30 дена"
                    : "само во последните 30 дена");
        }
    }

    private void updateResolvedSelectionIndicator() {
        if (resolvedToolbar != null) {
            resolvedToolbar.setSubtitle(null);
        }
        if (tvResolvedActiveFilters != null) {
            String sortLabel = (sortOrder == DateSortHelper.Order.ASC)
                    ? "датум: растечки"
                    : "датум: опаѓачки";
            String text = onlyLast30Days
                    ? sortLabel + " · само во последните 30 дена"
                    : sortLabel;
            tvResolvedActiveFilters.setText(text);
            tvResolvedActiveFilters.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_resolved_sort_asc) {
            sortOrder = DateSortHelper.Order.ASC;
            updateResolvedSelectionIndicator();
            invalidateOptionsMenu();
            applyFilter();
            return true;
        } else if (id == R.id.action_resolved_sort_desc) {
            sortOrder = DateSortHelper.Order.DESC;
            updateResolvedSelectionIndicator();
            invalidateOptionsMenu();
            applyFilter();
            return true;
        } else if (id == R.id.action_resolved_last_30_days) {
            onlyLast30Days = !onlyLast30Days;
            updateResolvedSelectionIndicator();
            invalidateOptionsMenu();
            applyFilter();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (db != null) {
            loadResolvedItems();
        }
    }

    private void setupSearchView() {
        if (searchResolved == null) return;

        int editTextId = searchResolved.getContext().getResources()
                .getIdentifier("android:id/search_src_text", null, null);
        EditText searchEditText = searchResolved.findViewById(editTextId);
        if (searchEditText != null) {
            searchEditText.setTextColor(ContextCompat.getColor(this, R.color.deep_brown));
            searchEditText.setHintTextColor(ContextCompat.getColor(this, R.color.coffee));
        }

        searchResolved.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                currentQuery = query != null ? query.trim() : "";
                applyFilter();
                searchResolved.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                currentQuery = newText != null ? newText.trim() : "";
                applyFilter();
                return true;
            }
        });
    }

    private void loadResolvedItems() {
        allResolvedItems.clear();
        allResolvedItems.addAll(db.getResolvedItems());
        applyFilter();
    }

    private void applyFilter() {
        displayedResolvedItems.clear();
        String q = currentQuery.toLowerCase(Locale.ROOT);

        for (Item item : allResolvedItems) {
            if (onlyLast30Days && !isWithinLast30Days(item.getDate())) {
                continue;
            }
            if (q.isEmpty()
                    || containsIgnoreCase(item.getTitle(), q)
                    || containsIgnoreCase(item.getLocation(), q)
                    || containsIgnoreCase(item.getDescription(), q)
                    || containsIgnoreCase(item.getCategory(), q)
                    || containsIgnoreCase(item.getDate(), q)) {
                displayedResolvedItems.add(item);
            }
        }

        DateSortHelper.sortByDate(displayedResolvedItems, sortOrder);
        adapter.notifyDataSetChanged();

        boolean isEmpty = displayedResolvedItems.isEmpty();
        tvEmptyResolved.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rvResolved.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        if (isEmpty) {
            if (onlyLast30Days) {
                tvEmptyResolved.setText("Нема разрешени објави во последните 30 дена.");
            } else if (!currentQuery.isEmpty()) {
                tvEmptyResolved.setText("Нема пронајдени разрешени објави за пребарувањето.");
            } else {
                tvEmptyResolved.setText("Нема разрешени објави.");
            }
        }
    }

    private boolean isWithinLast30Days(String rawDate) {
        if (rawDate == null || rawDate.trim().isEmpty()) return false;
        String firstToken = rawDate.trim().split("\\s+")[0];
        Date parsed = null;
        for (String pattern : DATE_FORMATS) {
            SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.ROOT);
            sdf.setLenient(false);
            try {
                parsed = sdf.parse(firstToken);
                if (parsed != null) break;
            } catch (ParseException ignored) {
            }
        }
        if (parsed == null) return false;

        long now = System.currentTimeMillis();
        long thirtyDaysMs = TimeUnit.DAYS.toMillis(30);
        long diff = now - parsed.getTime();
        return diff <= thirtyDaysMs;
    }

    private boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }
}