package com.example.founditappvasil;

import android.content.Intent;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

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

    public static final String EXTRA_LAT = "extra_lat";
    public static final String EXTRA_LON = "extra_lon";
    public static final String EXTRA_LOCATION_TEXT = "extra_location_text";

    private MapView mapView;
    private Marker selectedMarker;
    private TextView tvSelectedLocation;
    private SearchView searchLocationView;
    private GeoPoint currentPoint;
    private String currentLocationText = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());

        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(true);
        insetsController.setAppearanceLightNavigationBars(false);

        MapFragment.configureOsmdroid(getApplicationContext());
        setContentView(R.layout.activity_map_picker);

        View rootView = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvSelectedLocation = findViewById(R.id.tvSelectedLocation);
        searchLocationView = findViewById(R.id.searchLocation);
        Button btnConfirm = findViewById(R.id.btnConfirmLocation);
        mapView = findViewById(R.id.mapView);

        styleSearchView();

        mapView.setTileSource(MapFragment.createFreeMapTileSource());
        mapView.setMultiTouchControls(true);

        double startLat = getIntent().getDoubleExtra(EXTRA_LAT, 41.9981);
        double startLon = getIntent().getDoubleExtra(EXTRA_LON, 21.4254);
        currentPoint = new GeoPoint(startLat, startLon);

        IMapController controller = mapView.getController();
        controller.setZoom(15.0);
        controller.setCenter(currentPoint);

        selectedMarker = new Marker(mapView);
        selectedMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        selectedMarker.setPosition(currentPoint);
        selectedMarker.setOnMarkerClickListener((m, mv) -> {
            String resolved = resolveAddress(m.getPosition().getLatitude(), m.getPosition().getLongitude());
            currentLocationText = resolved;
            m.setTitle(resolved);
            m.setSnippet("Локација на предметот");
            m.showInfoWindow();
            tvSelectedLocation.setText("Избрана локација: " + resolved);
            mv.getController().animateTo(m.getPosition());
            mv.invalidate();
            return true;
        });
        mapView.getOverlays().add(selectedMarker);

        setSelectedPoint(currentPoint, null);

        MapEventsOverlay eventsOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                setSelectedPoint(p, null);
                mapView.getController().animateTo(p);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        });
        mapView.getOverlays().add(0, eventsOverlay);

        searchLocationView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchPlaceOnMap(query);
                searchLocationView.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                return false;
            }
        });

        btnConfirm.setOnClickListener(v -> {
            if (currentLocationText.isEmpty()) {
                currentLocationText = resolveAddress(currentPoint.getLatitude(), currentPoint.getLongitude());
            }
            Intent result = new Intent();
            result.putExtra(EXTRA_LAT, currentPoint.getLatitude());
            result.putExtra(EXTRA_LON, currentPoint.getLongitude());
            result.putExtra(EXTRA_LOCATION_TEXT, currentLocationText);
            setResult(RESULT_OK, result);
            finish();
        });
    }

    private void styleSearchView() {
        int editTextId = searchLocationView.getContext().getResources()
                .getIdentifier("android:id/search_src_text", null, null);
        EditText searchEditText = searchLocationView.findViewById(editTextId);
        if (searchEditText != null) {
            searchEditText.setTextColor(ContextCompat.getColor(this, R.color.deep_brown));
            searchEditText.setHintTextColor(ContextCompat.getColor(this, R.color.coffee));
        }
    }

    private void searchPlaceOnMap(String rawQuery) {
        String queryText = rawQuery != null ? rawQuery.trim() : "";
        if (queryText.isEmpty()) {
            Toast.makeText(this, "Внеси име на локација.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Geocoder geocoder = new Geocoder(this, new Locale("mk", "MK"));
            String lower = queryText.toLowerCase(Locale.ROOT);
            String fullQuery = (lower.contains("скопје") || lower.contains("skopje"))
                    ? queryText
                    : queryText + ", Скопје";
            List<Address> addresses = geocoder.getFromLocationName(fullQuery, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address addr = addresses.get(0);
                GeoPoint foundPoint = new GeoPoint(addr.getLatitude(), addr.getLongitude());
                String label = queryText + (addr.getLocality() != null ? ", " + addr.getLocality() : "");
                setSelectedPoint(foundPoint, label);
                mapView.getController().animateTo(foundPoint);
                mapView.getController().setZoom(16.0);
            } else {
                Toast.makeText(this, "Локацијата не е пронајдена на мапа.", Toast.LENGTH_SHORT).show();
            }
        } catch (IOException e) {
            Toast.makeText(this, "Нема пристап до геокодирање во моментов.", Toast.LENGTH_SHORT).show();
        }
    }

    private void setSelectedPoint(GeoPoint point, String preferredLabel) {
        currentPoint = point;
        selectedMarker.setPosition(point);
        if (preferredLabel != null && !preferredLabel.trim().isEmpty()) {
            currentLocationText = preferredLabel.trim();
        } else {
            currentLocationText = resolveAddress(point.getLatitude(), point.getLongitude());
        }
        selectedMarker.setTitle(currentLocationText);
        selectedMarker.setSnippet("Локација на предметот");
        tvSelectedLocation.setText("Избрана локација: " + currentLocationText);
        mapView.invalidate();
    }

    private String resolveAddress(double lat, double lon) {
        try {
            Geocoder geocoder = new Geocoder(this, new Locale("mk", "MK"));
            List<Address> addresses = geocoder.getFromLocation(lat, lon, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address addr = addresses.get(0);
                String feature = addr.getFeatureName();
                String street = addr.getThoroughfare();
                String subLocality = addr.getSubLocality();
                String locality = addr.getLocality();

                StringBuilder sb = new StringBuilder();
                if (feature != null && !feature.isEmpty() && !feature.matches("\\d+")) {
                    sb.append(feature);
                }
                if (street != null && !street.isEmpty() && !street.equals(feature)) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(street);
                }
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
        return String.format(Locale.US, "%.5f, %.5f", lat, lon);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) mapView.onPause();
    }
}