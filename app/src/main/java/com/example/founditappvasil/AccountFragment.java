package com.example.founditappvasil;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class AccountFragment extends Fragment {

    private enum ActiveTab {
        MY_POSTS,
        SAVED_ITEMS
    }

    private Database db;
    private SessionManager session;
    private Toolbar accountToolbar;
    private TextView tvAccountActiveFilters;
    private TextView userName;
    private RecyclerView rvMyPosts;
    private ItemAdapter postsAdapter;
    private final List<Item> displayedList = new ArrayList<>();
    private String currentEmail = "";
    private Button btnMyPosts;
    private Button btnSavedItems;
    private Button btnAddNewItem;
    private ActiveTab activeTab = ActiveTab.MY_POSTS;
    private DateSortHelper.Order sortOrder = DateSortHelper.Order.DESC;
    private boolean onlyResolved = false;

    public AccountFragment(){

    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_account, container, false);

        db = new Database(requireContext());
        session = new SessionManager(requireContext());

        accountToolbar = view.findViewById(R.id.accountToolbar);
        tvAccountActiveFilters = view.findViewById(R.id.tvAccountActiveFilters);
        userName = view.findViewById(R.id.Username);
        TextView userEmail = view.findViewById(R.id.UserEmail);
        btnMyPosts = view.findViewById(R.id.btnMyPosts);
        btnSavedItems = view.findViewById(R.id.btnSavedItems);
        rvMyPosts = view.findViewById(R.id.rvMyPosts);

        rvMyPosts.setLayoutManager(new LinearLayoutManager(requireContext()));
        postsAdapter = new ItemAdapter(requireContext(), displayedList);
        rvMyPosts.setAdapter(postsAdapter);

        String email = session.getUserEmail();
        if (email == null || email.trim().isEmpty()) {
            email = requireActivity().getIntent().getStringExtra("usr_email");
            if (email == null) email = "";
        }
        if (email.trim().isEmpty()) {
            email = requireContext().getSharedPreferences("FoundItPrefs", Context.MODE_PRIVATE)
                    .getString("usr_email", "");
        }

        String fname;
        String lname;

        Database.User dbUser = !email.trim().isEmpty() ? db.getUserByEmail(email) : null;
        if (dbUser != null) {
            fname = dbUser.fname != null ? dbUser.fname : "";
            lname = dbUser.lname != null ? dbUser.lname : "";
            email = dbUser.email != null ? dbUser.email : email;
        } else {
            fname = session.getUserFirstName();
            lname = session.getUserLastName();
        }

        currentEmail = email.trim();
        String fullName = (fname + " " + lname).trim();
        userName.setText(fullName.isEmpty() ? "Корисник" : fullName);
        userEmail.setText(currentEmail.isEmpty() ? "korisnik@example.com" : currentEmail);

        if (savedInstanceState != null) {
            String savedTab = savedInstanceState.getString("account_active_tab", ActiveTab.MY_POSTS.name());
            try {
                activeTab = ActiveTab.valueOf(savedTab);
            } catch (IllegalArgumentException ignored) {
                activeTab = ActiveTab.MY_POSTS;
            }

            String savedOrder = savedInstanceState.getString("account_sort_order", DateSortHelper.Order.DESC.name());
            try {
                sortOrder = DateSortHelper.Order.valueOf(savedOrder);
            } catch (IllegalArgumentException ignored) {
                sortOrder = DateSortHelper.Order.DESC;
            }

            onlyResolved = savedInstanceState.getBoolean("account_only_resolved", false);
        }

        setupToolbarMenu();

        btnMyPosts.setOnClickListener(v -> selectTab(ActiveTab.MY_POSTS, true));
        btnSavedItems.setOnClickListener(v -> selectTab(ActiveTab.SAVED_ITEMS, true));

        if (btnAddNewItem != null) {
            btnAddNewItem.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), NewItemActivity.class);
                startActivity(intent);
            });
        }

        selectTab(activeTab, false);
        return view;
    }

    private void setupToolbarMenu() {
        if (accountToolbar == null || !isAdded()) return;
        accountToolbar.getMenu().clear();
        accountToolbar.inflateMenu(R.menu.menu_account_options);
        updateAccountSelectionIndicator();

        MenuItem optionsItem = accountToolbar.getMenu().findItem(R.id.action_account_options);
        if (optionsItem != null && optionsItem.getActionView() != null) {
            optionsItem.getActionView().setOnClickListener(this::showAccountOptionsPopup);
        }

        accountToolbar.setOnMenuItemClickListener(this::handleAccountMenuSelection);
    }

    private void showAccountOptionsPopup(View anchor) {
        if (!isAdded()) return;
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.getMenuInflater().inflate(R.menu.menu_account_options, popup.getMenu());
        popup.getMenu().removeItem(R.id.action_account_options);
        for (int i = 0; i < popup.getMenu().size(); i++) {
            MenuItem mi = popup.getMenu().getItem(i);
            if (mi.getItemId() != R.id.action_account_options) {
                mi.setVisible(true);
            }
        }
        MenuItem descItem = popup.getMenu().findItem(R.id.action_account_sort_desc);
        MenuItem ascItem = popup.getMenu().findItem(R.id.action_account_sort_asc);
        MenuItem resolvedItem = popup.getMenu().findItem(R.id.action_account_only_resolved);

        if (descItem != null) {
            descItem.setTitle(sortOrder == DateSortHelper.Order.DESC ? "✓ датум: опаѓачки" : "датум: опаѓачки");
        }
        if (ascItem != null) {
            ascItem.setTitle(sortOrder == DateSortHelper.Order.ASC ? "✓ датум: растечки" : "датум: растечки");
        }
        if (resolvedItem != null) {
            resolvedItem.setTitle(onlyResolved ? "✓ само разрешени" : "само разрешени");
        }

        popup.setOnMenuItemClickListener(this::handleAccountMenuSelection);
        popup.show();
    }

    private boolean handleAccountMenuSelection(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_account_sort_asc) {
            sortOrder = DateSortHelper.Order.ASC;
            updateAccountSelectionIndicator();
            DateSortHelper.sortByDate(displayedList, sortOrder);
            postsAdapter.notifyDataSetChanged();
            return true;
        } else if (id == R.id.action_account_sort_desc) {
            sortOrder = DateSortHelper.Order.DESC;
            updateAccountSelectionIndicator();
            DateSortHelper.sortByDate(displayedList, sortOrder);
            postsAdapter.notifyDataSetChanged();
            return true;
        } else if (id == R.id.action_account_only_resolved) {
            onlyResolved = !onlyResolved;
            updateAccountSelectionIndicator();
            refreshCurrentTabList(true);
            return true;
        } else if (id == R.id.action_account_edit_name) {
            showEditNamePopup();
            return true;
        } else if (id == R.id.action_account_logout) {
            navigateToLoginAfterLogout();
            return true;
        } else if (id == R.id.action_account_delete) {
            confirmAndDeleteAccount();
            return true;
        }
        return false;
    }

    private void showEditNamePopup() {
        if (!isAdded()) return;

        if (currentEmail.isEmpty()) {
            Toast.makeText(requireContext(), "Не може да се пронајде активната сметка.", Toast.LENGTH_SHORT).show();
            return;
        }

        Database.User dbUser = db.getUserByEmail(currentEmail);
        String currentFname = (dbUser != null && dbUser.fname != null) ? dbUser.fname : session.getUserFirstName();
        String currentLname = (dbUser != null && dbUser.lname != null) ? dbUser.lname : session.getUserLastName();

        int padH = (int) (20 * getResources().getDisplayMetrics().density);
        int padTop = (int) (14 * getResources().getDisplayMetrics().density);
        int gap = (int) (10 * getResources().getDisplayMetrics().density);

        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(padH, padTop, padH, 0);

        final EditText etFname = new EditText(requireContext());
        etFname.setHint("Име");
        etFname.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        etFname.setText(currentFname != null ? currentFname : "");

        final EditText etLname = new EditText(requireContext());
        etLname.setHint("Презиме");
        etLname.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        etLname.setText(currentLname != null ? currentLname : "");

        LinearLayout.LayoutParams lnameParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lnameParams.topMargin = gap;
        etLname.setLayoutParams(lnameParams);

        container.addView(etFname);
        container.addView(etLname);

        new AlertDialog.Builder(requireContext())
                .setTitle("промени име и презиме")
                .setView(container)
                .setPositiveButton("зачувај", (dialog, which) -> {
                    String newFname = etFname.getText().toString().trim();
                    String newLname = etLname.getText().toString().trim();

                    if (newFname.isEmpty() || newLname.isEmpty()) {
                        Toast.makeText(requireContext(), "Внесете име и презиме.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (db.updateUserName(currentEmail, newFname, newLname)) {
                        if (userName != null) {
                            userName.setText((newFname + " " + newLname).trim());
                        }
                        Toast.makeText(requireContext(), "Промените се зачувани!", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(requireContext(), "Не успеаа промените!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("откажи", null)
                .show();
    }

    private void updateAccountSelectionIndicator() {
        if (accountToolbar != null) {
            accountToolbar.setSubtitle(null);
        }
        String sortLabel = sortOrder == DateSortHelper.Order.ASC
                ? "датум: растечки"
                : "датум: опаѓачки";
        if (tvAccountActiveFilters != null) {
            tvAccountActiveFilters.setText(onlyResolved ? sortLabel + " · само разрешени" : sortLabel);
            tvAccountActiveFilters.setVisibility(View.VISIBLE);
        }

        Menu menu = accountToolbar != null ? accountToolbar.getMenu() : null;
        if (menu != null) {
            MenuItem descItem = menu.findItem(R.id.action_account_sort_desc);
            MenuItem ascItem = menu.findItem(R.id.action_account_sort_asc);
            MenuItem resolvedItem = menu.findItem(R.id.action_account_only_resolved);

            if (descItem != null) {
                descItem.setTitle(sortOrder == DateSortHelper.Order.DESC ? "✓ датум: опаѓачки" : "датум: опаѓачки");
            }
            if (ascItem != null) {
                ascItem.setTitle(sortOrder == DateSortHelper.Order.ASC ? "✓ датум: растечки" : "датум: растечки");
            }
            if (resolvedItem != null) {
                resolvedItem.setTitle(onlyResolved ? "✓ само разрешени" : "само разрешени");
            }
        }
    }

    private void confirmAndDeleteAccount() {
        if (!isAdded()) return;

        if (currentEmail.isEmpty()) {
            Toast.makeText(requireContext(), "Не може да се пронајде активната сметка.", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("избриши сметка")
                .setMessage("Дали сте сигурни дека сакате да ја избришете Вашата сметка? Сите Ваши објави ќе бидат избришани.")
                .setPositiveButton("избриши сè", (dialog, which) -> {
                    db.deleteUserAccount(currentEmail);
                    Toast.makeText(requireContext(), "Сметката и сите Ваши објави се избришани.", Toast.LENGTH_SHORT).show();
                    navigateToLoginAfterLogout();
                })
                .setNegativeButton("откажи", null)
                .show();
    }

    private void navigateToLoginAfterLogout() {
        if (!isAdded()) return;
        session.logout();
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("account_active_tab", activeTab.name());
        outState.putString("account_sort_order", sortOrder.name());
        outState.putBoolean("account_only_resolved", onlyResolved);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (rvMyPosts != null && db != null) {
            updateAccountSelectionIndicator();
            updateTabButtonColors();
            refreshCurrentTabList(false);
        }
    }

    private void selectTab(ActiveTab tab, boolean showEmptyToast) {
        activeTab = tab;
        updateTabButtonColors();
        refreshCurrentTabList(showEmptyToast);
    }

    private void updateTabButtonColors() {
        if (btnMyPosts == null || btnSavedItems == null || !isAdded()) return;

        int activeColor = ContextCompat.getColor(requireContext(), R.color.deep_brown);
        int inactiveColor = ContextCompat.getColor(requireContext(), R.color.coffee);

        btnMyPosts.setBackgroundTintList(
                ColorStateList.valueOf(activeTab == ActiveTab.MY_POSTS ? activeColor : inactiveColor)
        );
        btnSavedItems.setBackgroundTintList(
                ColorStateList.valueOf(activeTab == ActiveTab.SAVED_ITEMS ? activeColor : inactiveColor)
        );
    }

    private void refreshCurrentTabList(boolean showEmptyToast) {
        displayedList.clear();
        List<Item> sourceList = (activeTab == ActiveTab.MY_POSTS)
                ? db.getItemsByOwnerEmail(currentEmail)
                : db.getSavedItemsByUserEmail(currentEmail);

        for (Item item : sourceList) {
            if (!onlyResolved || item.isResolved()) {
                displayedList.add(item);
            }
        }

        DateSortHelper.sortByDate(displayedList, sortOrder);
        postsAdapter.notifyDataSetChanged();

        if (showEmptyToast && displayedList.isEmpty()) {
            if (onlyResolved) {
                Toast.makeText(requireContext(), "Нема разрешени објави во оваа листа!", Toast.LENGTH_SHORT).show();
            } else if (activeTab == ActiveTab.MY_POSTS) {
                Toast.makeText(requireContext(), "Немате сопствени објави!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), "Немате зачувано објави!", Toast.LENGTH_SHORT).show();
            }
        }
    }
}