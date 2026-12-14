package com.example.founditappvasil;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.PopupMenu;
import android.widget.SearchView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private Database db;
    private Toolbar homeToolbar;
    private TextView tvHomeActiveFilters;
    private SearchView searchView;
    private FrameLayout subContainer;
    private RecyclerView rvSearchResults;
    private ItemAdapter searchAdapter;

    private Button btnLost;
    private Button btnFound;

    private final List<Item> allItems = new ArrayList<>();
    private final List<Item> searchResults = new ArrayList<>();
    private boolean showingLost = true;
    private String currentQuery = "";
    private DateSortHelper.Order sortOrder = DateSortHelper.Order.DESC;

    public HomeFragment(){

    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        db = new Database(requireContext());

        homeToolbar = view.findViewById(R.id.homeToolbar);
        tvHomeActiveFilters = view.findViewById(R.id.tvHomeActiveFilters);
        searchView = view.findViewById(R.id.searchItems);
        subContainer = view.findViewById(R.id.home_sub_container);
        rvSearchResults = view.findViewById(R.id.rvSearchResults);

        int editTextId = searchView.getContext().getResources()
                .getIdentifier("android:id/search_src_text", null, null);
        EditText searchEditText = searchView.findViewById(editTextId);

        if (searchEditText != null) {
            searchEditText.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.deep_brown)
            );
            searchEditText.setHintTextColor(
                    ContextCompat.getColor(requireContext(), R.color.coffee)
            );
        }

        rvSearchResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        searchAdapter = new ItemAdapter(requireContext(), searchResults);
        rvSearchResults.setAdapter(searchAdapter);

        btnLost = view.findViewById(R.id.btnShowLost);
        btnFound = view.findViewById(R.id.btnShowFound);

        if (savedInstanceState != null) {
            showingLost = savedInstanceState.getBoolean("showing_lost", true);
            String savedOrder = savedInstanceState.getString("home_sort_order", DateSortHelper.Order.DESC.name());
            try {
                sortOrder = DateSortHelper.Order.valueOf(savedOrder);
            } catch (IllegalArgumentException ignored) {
                sortOrder = DateSortHelper.Order.DESC;
            }
        }

        setupToolbarMenu();
        updateFilterButtonColors();

        if (getChildFragmentManager().findFragmentById(R.id.home_sub_container) == null) {
            loadSubFragment(showingLost ? new LostFragment() : new FoundFragment());
        }

        btnLost.setOnClickListener(v -> {
            showingLost = true;
            updateFilterButtonColors();
            clearSearchAndShowSubFragment();
            loadSubFragment(new LostFragment());
        });

        btnFound.setOnClickListener(v -> {
            showingLost = false;
            updateFilterButtonColors();
            clearSearchAndShowSubFragment();
            loadSubFragment(new FoundFragment());
        });

        setupSearchListener();
        loadAllItemsFromDb();

        return view;
    }

    private void setupToolbarMenu() {
        if (homeToolbar == null || !isAdded()) return;
        homeToolbar.getMenu().clear();
        homeToolbar.inflateMenu(R.menu.menu_home_options);
        updateHomeSelectionIndicator();

        MenuItem optionsItem = homeToolbar.getMenu().findItem(R.id.action_home_options);
        if (optionsItem != null && optionsItem.getActionView() != null) {
            optionsItem.getActionView().setOnClickListener(this::showHomeOptionsPopup);
        }

        homeToolbar.setOnMenuItemClickListener(this::handleHomeMenuSelection);
    }

    private void showHomeOptionsPopup(View anchor) {
        if (!isAdded()) return;
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.getMenuInflater().inflate(R.menu.menu_home_options, popup.getMenu());
        popup.getMenu().removeItem(R.id.action_home_options);
        for (int i = 0; i < popup.getMenu().size(); i++) {
            MenuItem mi = popup.getMenu().getItem(i);
            if (mi.getItemId() != R.id.action_home_options) {
                mi.setVisible(true);
            }
        }
        MenuItem descItem = popup.getMenu().findItem(R.id.action_home_sort_desc);
        MenuItem ascItem = popup.getMenu().findItem(R.id.action_home_sort_asc);
        if (descItem != null) {
            descItem.setTitle(sortOrder == DateSortHelper.Order.DESC ? "✓ датум опаѓачки" : "датум опаѓачки");
        }
        if (ascItem != null) {
            ascItem.setTitle(sortOrder == DateSortHelper.Order.ASC ? "✓ датум растечки" : "датум растечки");
        }

        popup.setOnMenuItemClickListener(this::handleHomeMenuSelection);
        popup.show();
    }

    private boolean handleHomeMenuSelection(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_home_sort_asc) {
            applySortOrder(DateSortHelper.Order.ASC);
            return true;
        } else if (id == R.id.action_home_sort_desc) {
            applySortOrder(DateSortHelper.Order.DESC);
            return true;
        } else if (id == R.id.action_home_show_resolved) {
            Intent intent = new Intent(requireContext(), ResolvedActivity.class);
            startActivity(intent);
            return true;
        }
        return false;
    }

    private void updateHomeSelectionIndicator() {
        if (homeToolbar != null) {
            homeToolbar.setSubtitle(null);
        }
        if (tvHomeActiveFilters != null) {
            tvHomeActiveFilters.setText(sortOrder == DateSortHelper.Order.ASC
                    ? "датум: растечки"
                    : "датум: опаѓачки");
            tvHomeActiveFilters.setVisibility(View.VISIBLE);
        }

        Menu menu = homeToolbar != null ? homeToolbar.getMenu() : null;
        if (menu != null) {
            MenuItem descItem = menu.findItem(R.id.action_home_sort_desc);
            MenuItem ascItem = menu.findItem(R.id.action_home_sort_asc);
            if (descItem != null) {
                descItem.setTitle(sortOrder == DateSortHelper.Order.DESC ? "✓ датум: опаѓачки" : "датум: опаѓачки");
            }
            if (ascItem != null) {
                ascItem.setTitle(sortOrder == DateSortHelper.Order.ASC ? "✓ датум: растечки" : "датум: растечки");
            }
        }
    }

    public DateSortHelper.Order getSortOrder() {
        return sortOrder;
    }

    private void applySortOrder(DateSortHelper.Order order) {
        sortOrder = order;
        updateHomeSelectionIndicator();

        if (!currentQuery.isEmpty()) {
            DateSortHelper.sortByDate(searchResults, sortOrder);
            searchAdapter.notifyDataSetChanged();
        }

        Fragment currentSub = getChildFragmentManager().findFragmentById(R.id.home_sub_container);
        if (currentSub instanceof LostFragment) {
            ((LostFragment) currentSub).setSortOrder(sortOrder);
        } else if (currentSub instanceof FoundFragment) {
            ((FoundFragment) currentSub).setSortOrder(sortOrder);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (db != null) {
            loadAllItemsFromDb();
            if (!currentQuery.isEmpty()) {
                filterItems(currentQuery);
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("showing_lost", showingLost);
        outState.putString("home_sort_order", sortOrder.name());
    }

    private void updateFilterButtonColors() {
        if (btnLost == null || btnFound == null || !isAdded()) return;

        int activeColor = ContextCompat.getColor(requireContext(), R.color.deep_brown);
        int inactiveColor = ContextCompat.getColor(requireContext(), R.color.coffee);

        btnLost.setBackgroundTintList(
                ColorStateList.valueOf(showingLost ? activeColor : inactiveColor)
        );
        btnFound.setBackgroundTintList(
                ColorStateList.valueOf(!showingLost ? activeColor : inactiveColor)
        );
    }

    private void setupSearchListener() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                handleQueryChange(query);
                searchView.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                handleQueryChange(newText);
                return true;
            }
        });
    }

    private void handleQueryChange(String rawQuery) {
        currentQuery = rawQuery != null ? rawQuery.trim() : "";

        if (currentQuery.isEmpty()) {
            rvSearchResults.setVisibility(View.GONE);
            subContainer.setVisibility(View.VISIBLE);
            searchResults.clear();
            searchAdapter.notifyDataSetChanged();
            return;
        }

        subContainer.setVisibility(View.GONE);
        rvSearchResults.setVisibility(View.VISIBLE);
        filterItems(currentQuery);
    }

    private void clearSearchAndShowSubFragment() {
        currentQuery = "";
        searchView.setQuery("", false);
        searchView.clearFocus();
        rvSearchResults.setVisibility(View.GONE);
        subContainer.setVisibility(View.VISIBLE);
    }

    private void loadAllItemsFromDb() {
        allItems.clear();
        allItems.addAll(db.getAllItems());
    }

    private void filterItems(String query) {
        searchResults.clear();
        String q = query.toLowerCase(Locale.ROOT);

        for (Item item : allItems) {
            if (containsIgnoreCase(item.getTitle(), q)
                    || containsIgnoreCase(item.getLocation(), q)
                    || containsIgnoreCase(item.getDescription(), q)
                    || containsIgnoreCase(item.getCategory(), q)
                    || containsIgnoreCase(item.getDate(), q)) {
                searchResults.add(item);
            }
        }
        DateSortHelper.sortByDate(searchResults, sortOrder);
        searchAdapter.notifyDataSetChanged();
    }

    private boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private void loadSubFragment(Fragment fragment) {
        getChildFragmentManager()
                .beginTransaction()
                .replace(R.id.home_sub_container, fragment)
                .commit();
    }
}