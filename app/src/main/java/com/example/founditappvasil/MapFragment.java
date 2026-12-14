package com.example.founditappvasil;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.infowindow.InfoWindow;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MapFragment extends Fragment {

    private static final String ARG_FOCUS_LOCATION = "arg_focus_location";
    private static final String GEOCODE_PREFS = "FoundItGeocodeCache";

    private static class ResolvedPinData {
        final Item item;
        final GeoPoint point;

        ResolvedPinData(Item item, GeoPoint point) {
            this.item = item;
            this.point = point;
        }
    }

    private MapView mapView;
    private SearchView searchMapLocation;
    private Database db;
    private final Map<String, GeoPoint> geocodeCache = new HashMap<>();
    private final Map<String, Marker> locationMarkers = new HashMap<>();
    private final ExecutorService geocodeExecutor = Executors.newSingleThreadExecutor();
    private String pendingFocusLocation = "";
    private boolean initialCenterApplied = false;

    public MapFragment() {
    }

    private final ActivityResultLauncher<String[]> myLocationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fine = result.get(Manifest.permission.ACCESS_FINE_LOCATION);
                Boolean coarse = result.get(Manifest.permission.ACCESS_COARSE_LOCATION);
                if (Boolean.TRUE.equals(fine) || Boolean.TRUE.equals(coarse)) {
                    centerOnMyCurrentLocation();
                } else if (isAdded()) {
                    Toast.makeText(requireContext(), "Не е одобрена дозвола за локација.", Toast.LENGTH_SHORT).show();
                }
            });

    public static MapFragment newInstance(String focusLocation) {
        MapFragment fragment = new MapFragment();
        if (focusLocation != null && !focusLocation.trim().isEmpty()) {
            Bundle args = new Bundle();
            args.putString(ARG_FOCUS_LOCATION, focusLocation.trim());
            fragment.setArguments(args);
        }
        return fragment;
    }

    public void focusOnLocation(String locationText) {
        if (locationText == null || locationText.trim().isEmpty()) return;
        pendingFocusLocation = locationText.trim();
        if (mapView != null && isAdded()) {
            applyFocusLocation();
        }
    }

    public static OnlineTileSourceBase createFreeMapTileSource() {
        return new XYTileSource(
                "EsriWorldStreetMap",
                0,
                19,
                256,
                ".png",
                new String[]{
                        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"
                },
                "Tiles © Esri — OpenStreetMap contributors"
        ) {
            @Override
            public String getTileURLString(long pMapTileIndex) {
                int zoom = org.osmdroid.util.MapTileIndex.getZoom(pMapTileIndex);
                int y = org.osmdroid.util.MapTileIndex.getY(pMapTileIndex);
                int x = org.osmdroid.util.MapTileIndex.getX(pMapTileIndex);
                return getBaseUrl() + zoom + "/" + y + "/" + x;
            }
        };
    }

    public static void configureOsmdroid(Context context) {
        Context appCtx = context.getApplicationContext();
        Configuration.getInstance().load(appCtx, PreferenceManager.getDefaultSharedPreferences(appCtx));
        Configuration.getInstance().setUserAgentValue(appCtx.getPackageName() + "/1.0 (Android)");
        File osmBase = new File(appCtx.getCacheDir(), "osmdroid");
        Configuration.getInstance().setOsmdroidBasePath(osmBase);
        Configuration.getInstance().setOsmdroidTileCache(new File(osmBase, "tiles"));
        Configuration.getInstance().setTileDownloadThreads((short) 2);
        Configuration.getInstance().setTileDownloadMaxQueueSize((short) 20);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            String argLoc = getArguments().getString(ARG_FOCUS_LOCATION, "");
            if (argLoc != null && !argLoc.trim().isEmpty()) {
                pendingFocusLocation = argLoc.trim();
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        configureOsmdroid(requireContext());
        View view = inflater.inflate(R.layout.fragment_map, container, false);

        Toolbar mapToolbar = view.findViewById(R.id.mapToolbar);
        if (mapToolbar != null) {
            mapToolbar.setTitle("");
        }

        db = new Database(requireContext());
        mapView = view.findViewById(R.id.mapViewLocations);
        searchMapLocation = view.findViewById(R.id.searchMapLocation);
        Button btnMyLocationArea = view.findViewById(R.id.btnMyLocationArea);

        setupMapSearch();

        if (btnMyLocationArea != null) {
            btnMyLocationArea.setOnClickListener(v -> requestMyLocationArea());
        }

        mapView.setTileSource(createFreeMapTileSource());
        mapView.setMultiTouchControls(true);
        mapView.setBuiltInZoomControls(false);

        IMapController controller = mapView.getController();
        controller.setZoom(13.5);
        controller.setCenter(new GeoPoint(41.9981, 21.4254));
        initialCenterApplied = true;

        loadPinsFromDatabase();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
            loadPinsFromDatabase();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        geocodeExecutor.shutdownNow();
    }

    private void requestMyLocationArea() {
        if (!isAdded()) return;
        boolean fineOk = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarseOk = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;

        if (fineOk || coarseOk) {
            centerOnMyCurrentLocation();
        } else {
            myLocationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    @SuppressLint("MissingPermission")
    private void centerOnMyCurrentLocation() {
        if (!isAdded() || mapView == null) return;
        LocationManager lm = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            Toast.makeText(requireContext(), "Сервисот за локација не е достапен.", Toast.LENGTH_SHORT).show();
            return;
        }

        Location best = null;
        for (String provider : lm.getProviders(true)) {
            Location loc = lm.getLastKnownLocation(provider);
            if (loc != null && (best == null || loc.getAccuracy() < best.getAccuracy())) {
                best = loc;
            }
        }

        if (best != null) {
            GeoPoint myPoint = new GeoPoint(best.getLatitude(), best.getLongitude());
            IMapController controller = mapView.getController();
            controller.setZoom(15.5);
            controller.setCenter(myPoint);
            mapView.invalidate();
            Toast.makeText(requireContext(), "Прикажана околина за вашата локација.", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(requireContext(), "Не може да се определи моменталната локација.", Toast.LENGTH_SHORT).show();
        }
    }

    private void setupMapSearch() {
        if (searchMapLocation == null) return;

        int editTextId = searchMapLocation.getContext().getResources()
                .getIdentifier("android:id/search_src_text", null, null);
        EditText searchEditText = searchMapLocation.findViewById(editTextId);
        if (searchEditText != null && isAdded()) {
            searchEditText.setTextColor(ContextCompat.getColor(requireContext(), R.color.deep_brown));
            searchEditText.setHintTextColor(ContextCompat.getColor(requireContext(), R.color.coffee));
        }

        searchMapLocation.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                if (query != null && !query.trim().isEmpty()) {
                    navigateToSearchedLocation(query.trim());
                    searchMapLocation.clearFocus();
                    return true;
                }
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                return false;
            }
        });
    }

    private void navigateToSearchedLocation(String queryText) {
        if (!isAdded() || mapView == null) return;

        GeoPoint cached = findCachedPointForQuery(queryText);
        if (cached != null) {
            IMapController controller = mapView.getController();
            controller.setZoom(15.5);
            controller.setCenter(cached);
            mapView.invalidate();
            Toast.makeText(requireContext(), "Прикажана околина за: " + queryText, Toast.LENGTH_SHORT).show();
            return;
        }

        Context appCtx = requireContext().getApplicationContext();
        geocodeExecutor.execute(() -> {
            GeoPoint point = resolveGeoPointSync(appCtx, queryText);
            if (mapView != null) {
                mapView.post(() -> {
                    if (!isAdded() || mapView == null) return;
                    if (point != null) {
                        IMapController controller = mapView.getController();
                        controller.setZoom(15.5);
                        controller.setCenter(point);
                        mapView.invalidate();
                        Toast.makeText(requireContext(), "Прикажана околина за: " + queryText, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(requireContext(), "Не е пронајдена локацијата: " + queryText, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private GeoPoint findCachedPointForQuery(String queryText) {
        String lower = queryText.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, Marker> entry : locationMarkers.entrySet()) {
            if (entry.getKey().contains(lower) && entry.getValue() != null) {
                return entry.getValue().getPosition();
            }
        }
        return geocodeCache.get(queryText.trim());
    }

    private void loadPinsFromDatabase() {
        if (mapView == null || db == null || !isAdded()) return;

        List<Item> items = db.getAllItems();
        if (items.isEmpty()) {
            InfoWindow.closeAllInfoWindowsOn(mapView);
            mapView.getOverlays().clear();
            locationMarkers.clear();
            mapView.invalidate();
            return;
        }

        Drawable lostPin = createPinDrawable(Color.parseColor("#4E342E"));
        Drawable foundPin = createPinDrawable(Color.parseColor("#A1887F"));
        Drawable resolvedPin = createPinDrawable(Color.parseColor("#2E7D32"));

        Context appCtx = requireContext().getApplicationContext();

        geocodeExecutor.execute(() -> {
            List<ResolvedPinData> resolvedList = new ArrayList<>();
            for (Item item : items) {
                GeoPoint point = resolveGeoPointSync(appCtx, item.getLocation());
                if (point != null) {
                    resolvedList.add(new ResolvedPinData(item, point));
                }
            }

            if (mapView == null) return;
            mapView.post(() -> {
                if (!isAdded() || mapView == null) return;

                InfoWindow.closeAllInfoWindowsOn(mapView);
                mapView.getOverlays().clear();
                locationMarkers.clear();

                for (ResolvedPinData data : resolvedList) {
                    Item currentItem = data.item;
                    GeoPoint finalPoint = data.point;

                    boolean isLost = isLostCategory(currentItem.getCategory());
                    Drawable pinDrawable = currentItem.isResolved()
                            ? resolvedPin
                            : (isLost ? lostPin : foundPin);

                    Marker marker = new Marker(mapView);
                    marker.setPosition(finalPoint);
                    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                    marker.setIcon(pinDrawable);
                    marker.setTitle(safeText(currentItem.getTitle()));
                    marker.setInfoWindow(new ItemCardInfoWindow(mapView, currentItem));

                    marker.setOnMarkerClickListener((m, mv) -> {
                        if (m.isInfoWindowShown()) {
                            openDetailsForItem(currentItem);
                        } else {
                            m.showInfoWindow();
                        }
                        return true;
                    });

                    mapView.getOverlays().add(marker);
                    marker.showInfoWindow();
                    if (currentItem.getLocation() != null && !currentItem.getLocation().trim().isEmpty()) {
                        locationMarkers.put(currentItem.getLocation().trim().toLowerCase(Locale.ROOT), marker);
                    }
                }

                if (!initialCenterApplied) {
                    mapView.getController().setCenter(new GeoPoint(41.9981, 21.4254));
                    initialCenterApplied = true;
                }

                applyFocusLocation();
                mapView.invalidate();
            });
        });
    }

    private void openDetailsForItem(Item targetItem) {
        if (!isAdded() || targetItem == null) return;
        Intent intent = new Intent(requireContext(), DetailsActivity.class);
        intent.putExtra(DetailsActivity.ItemData, targetItem);
        startActivity(intent);
    }

    private void applyFocusLocation() {
        if (pendingFocusLocation == null || pendingFocusLocation.trim().isEmpty() || mapView == null || !isAdded()) {
            return;
        }
        String target = pendingFocusLocation.trim();
        pendingFocusLocation = "";

        Marker matched = locationMarkers.get(target.toLowerCase(Locale.ROOT));
        GeoPoint point = matched != null ? matched.getPosition() : geocodeCache.get(target);
        if (point != null) {
            IMapController controller = mapView.getController();
            controller.setZoom(16.0);
            controller.setCenter(point);
            if (matched != null) {
                matched.showInfoWindow();
            }
            mapView.invalidate();
        }
    }

    private class ItemCardInfoWindow extends InfoWindow {
        private final Item targetItem;

        ItemCardInfoWindow(MapView mapView, Item item) {
            super(buildCardView(mapView.getContext()), mapView);
            this.targetItem = item;
        }

        @Override
        public void onOpen(Object itemObj) {
            View root = getView();
            if (root == null || targetItem == null) return;

            ImageView ivThumb = root.findViewWithTag("card_thumb");
            TextView tvTitle = root.findViewWithTag("card_title");

            if (tvTitle != null) {
                String label = safeText(targetItem.getTitle());
                if (targetItem.isResolved()) {
                    label = label + " (Разрешено)";
                }
                tvTitle.setText(label);
            }

            if (ivThumb != null) {
                Bitmap thumb = loadThumbnail(targetItem.getImageUri());
                if (thumb != null) {
                    ivThumb.setVisibility(View.VISIBLE);
                    ivThumb.setImageBitmap(thumb);
                } else {
                    ivThumb.setVisibility(View.GONE);
                }
            }

            root.setOnClickListener(v -> openDetailsForItem(targetItem));
        }

        @Override
        public void onClose() {
        }
    }

    private View buildCardView(Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        int padH = (int) (8 * density);
        int padV = (int) (6 * density);
        int thumbSize = (int) (34 * density);

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(padH, padV, padH, padV);
        card.setClickable(true);
        card.setFocusable(true);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#E0E0E0"));
        bg.setCornerRadius(10 * density);
        bg.setStroke((int) (1 * density), Color.parseColor("#8D6E63"));
        card.setBackground(bg);

        ImageView thumb = new ImageView(context);
        thumb.setTag("card_thumb");
        LinearLayout.LayoutParams thumbParams = new LinearLayout.LayoutParams(thumbSize, thumbSize);
        thumbParams.setMarginEnd((int) (8 * density));
        thumb.setLayoutParams(thumbParams);
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        thumb.setVisibility(View.GONE);
        card.addView(thumb);

        TextView title = new TextView(context);
        title.setTag("card_title");
        title.setTextColor(Color.parseColor("#2B1B12"));
        title.setTextSize(12f);
        title.setMaxLines(1);
        card.addView(title);

        return card;
    }

    private Bitmap loadThumbnail(String imagePath) {
        if (!isAdded() || imagePath == null || imagePath.trim().isEmpty()) return null;
        String clean = imagePath.trim();

        if (clean.startsWith("android.resource://")) {
            try {
                Uri uri = Uri.parse(clean);
                String lastSegment = uri.getLastPathSegment();
                if (lastSegment != null) {
                    int resId = requireContext().getResources()
                            .getIdentifier(lastSegment, "drawable", requireContext().getPackageName());
                    if (resId != 0) {
                        BitmapFactory.Options bounds = new BitmapFactory.Options();
                        bounds.inJustDecodeBounds = true;
                        BitmapFactory.decodeResource(requireContext().getResources(), resId, bounds);
                        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

                        int sample = 1;
                        while ((bounds.outWidth / sample) > 160 || (bounds.outHeight / sample) > 160) {
                            sample *= 2;
                        }
                        BitmapFactory.Options opts = new BitmapFactory.Options();
                        opts.inSampleSize = sample;
                        return BitmapFactory.decodeResource(requireContext().getResources(), resId, opts);
                    }
                }
            } catch (Exception ignored) {
            }
            return null;
        }

        File file = new File(clean);
        if (!file.exists()) return null;

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

        int sample = 1;
        while ((bounds.outWidth / sample) > 160 || (bounds.outHeight / sample) > 160) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        return BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
    }

    private boolean isLostCategory(String category) {
        if (category == null) return true;
        String lower = category.trim().toLowerCase(Locale.ROOT);
        return lower.contains("изгуб") || lower.contains("lost");
    }

    private GeoPoint resolveGeoPointSync(Context context, String locationText) {
        if (locationText == null || locationText.trim().isEmpty()) {
            return null;
        }
        String clean = locationText.trim();

        synchronized (geocodeCache) {
            if (geocodeCache.containsKey(clean)) {
                return geocodeCache.get(clean);
            }
        }

        SharedPreferences prefs = context.getSharedPreferences(GEOCODE_PREFS, Context.MODE_PRIVATE);
        String savedCoords = prefs.getString(clean.toLowerCase(Locale.ROOT), null);
        if (savedCoords != null && savedCoords.contains(",")) {
            String[] xy = savedCoords.split(",");
            try {
                double lat = Double.parseDouble(xy[0]);
                double lon = Double.parseDouble(xy[1]);
                GeoPoint p = new GeoPoint(lat, lon);
                synchronized (geocodeCache) {
                    geocodeCache.put(clean, p);
                }
                return p;
            } catch (NumberFormatException ignored) {
            }
        }

        String[] parts = clean.split(",");
        if (parts.length == 2) {
            try {
                double lat = Double.parseDouble(parts[0].trim());
                double lon = Double.parseDouble(parts[1].trim());
                if (lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180) {
                    GeoPoint p = new GeoPoint(lat, lon);
                    savePointToPrefs(prefs, clean, p);
                    return p;
                }
            } catch (NumberFormatException ignored) {
            }
        }

        try {
            Geocoder geocoder = new Geocoder(context, new Locale("mk", "MK"));
            String lower = clean.toLowerCase(Locale.ROOT);
            String query = (lower.contains("скопје") || lower.contains("skopje"))
                    ? clean
                    : clean + ", Скопје";
            List<Address> addresses = geocoder.getFromLocationName(query, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address addr = addresses.get(0);
                GeoPoint p = new GeoPoint(addr.getLatitude(), addr.getLongitude());
                savePointToPrefs(prefs, clean, p);
                return p;
            }
        } catch (IOException ignored) {
        }

        return null;
    }

    private void savePointToPrefs(SharedPreferences prefs, String locationText, GeoPoint point) {
        synchronized (geocodeCache) {
            geocodeCache.put(locationText, point);
        }
        prefs.edit()
                .putString(locationText.toLowerCase(Locale.ROOT), point.getLatitude() + "," + point.getLongitude())
                .apply();
    }

    private Drawable createPinDrawable(int fillColor) {
        int width = 88;
        int height = 112;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(fillColor);
        fillPaint.setStyle(Paint.Style.FILL);

        Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        strokePaint.setColor(Color.WHITE);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(5f);

        float cx = width / 2f;
        float radius = 32f;
        float cy = 38f;

        canvas.drawCircle(cx, cy, radius, fillPaint);
        canvas.drawCircle(cx, cy, radius, strokePaint);

        Path pointer = new Path();
        pointer.moveTo(cx - 20f, cy + 18f);
        pointer.lineTo(cx + 20f, cy + 18f);
        pointer.lineTo(cx, height - 5f);
        pointer.close();

        canvas.drawPath(pointer, fillPaint);
        canvas.drawPath(pointer, strokePaint);

        Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dotPaint.setColor(Color.WHITE);
        dotPaint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(cx, cy, 11f, dotPaint);

        return new BitmapDrawable(getResources(), bitmap);
    }

    private String safeText(String val) {
        return (val != null && !val.trim().isEmpty()) ? val.trim() : "Предмет";
    }
}