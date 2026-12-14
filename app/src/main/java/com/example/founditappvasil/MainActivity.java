package com.example.founditappvasil;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = new SessionManager(this);
        if (!session.isLoggedIn()) {
            Intent loginIntent = new Intent(this, LoginActivity.class);
            loginIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(loginIntent);
            finish();
            return;
        }

        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);

        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(true);
        insetsController.setAppearanceLightNavigationBars(false);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        FloatingActionButton newItem = findViewById(R.id.newItem);
        if (newItem != null) {
            newItem.show();
            newItem.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, NewItemActivity.class);
                startActivity(intent);
            });
        }

        bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setOnItemSelectedListener(navListener);

        if (!handleMapIntent(getIntent()) && savedInstanceState == null) {
            Fragment homeFragment = new HomeFragment();
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.for_fragments, homeFragment)
                    .commit();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleMapIntent(intent);
    }

    private boolean handleMapIntent(Intent intent) {
        if (intent == null) return false;
        boolean openMap = intent.getBooleanExtra(DetailsActivity.EXTRA_OPEN_MAP, false);
        String focusLocation = intent.getStringExtra(DetailsActivity.EXTRA_FOCUS_LOCATION);

        if (!openMap && (focusLocation == null || focusLocation.trim().isEmpty())) {
            return false;
        }

        intent.removeExtra(DetailsActivity.EXTRA_OPEN_MAP);
        intent.removeExtra(DetailsActivity.EXTRA_FOCUS_LOCATION);

        if (bottomNav != null && bottomNav.getSelectedItemId() != R.id.nav_map) {
            bottomNav.setSelectedItemId(R.id.nav_map);
        }

        Fragment current = getSupportFragmentManager().findFragmentById(R.id.for_fragments);
        if (current instanceof MapFragment) {
            ((MapFragment) current).focusOnLocation(focusLocation);
        } else {
            MapFragment mapFragment = MapFragment.newInstance(focusLocation);
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.for_fragments, mapFragment)
                    .commit();
        }
        return true;
    }

    private final BottomNavigationView.OnNavigationItemSelectedListener navListener =
            item -> {
                Fragment selectedFragment = null;

                int itemId = item.getItemId();
                if (itemId == R.id.nav_home) {
                    selectedFragment = new HomeFragment();
                } else if (itemId == R.id.nav_map) {
                    selectedFragment = new MapFragment();
                } else if (itemId == R.id.nav_account) {
                    selectedFragment = new AccountFragment();
                }

                if (selectedFragment != null) {
                    getSupportFragmentManager().beginTransaction()
                            .replace(R.id.for_fragments, selectedFragment)
                            .commit();
                }
                return true;
            };
}