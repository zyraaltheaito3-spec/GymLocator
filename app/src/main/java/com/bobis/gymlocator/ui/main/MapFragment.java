package com.bobis.gymlocator.ui.main;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SnapHelper;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.model.Gym;
import com.bobis.gymlocator.ui.gym.GymDetailActivity;
import com.bobis.gymlocator.util.BitmapHelper;
import com.bobis.gymlocator.util.Constants;
import com.bobis.gymlocator.util.LocationHelper;
import com.bobis.gymlocator.viewmodel.MapViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MapFragment extends Fragment {

    private MapViewModel vm;
    private LocationHelper locationHelper;

    private MapView mapView;
    private EditText searchInput;
    private MaterialButton filterButton;
    private FloatingActionButton myLocationFab;
    private RecyclerView gymsRecycler;
    private TextView sheetEmpty;
    private GymCardAdapter adapter;

    private final Map<String, Marker> markers = new HashMap<>();
    @Nullable private String selectedGymId;
    @Nullable private GymMarkerInfoWindow infoWindow;

    private final ActivityResultLauncher<String> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) centerOnUser(true);
                else toast("Location permission denied.");
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_map, container, false);

        mapView = v.findViewById(R.id.mapView);
        searchInput = v.findViewById(R.id.searchInput);
        filterButton = v.findViewById(R.id.filterButton);
        myLocationFab = v.findViewById(R.id.myLocationFab);
        gymsRecycler = v.findViewById(R.id.gymsRecycler);
        sheetEmpty = v.findViewById(R.id.sheetEmpty);

        setupMap();
        setupSheet();
        setupSearchAndFilter();
        setupFab();

        return v;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        vm = new ViewModelProvider(requireActivity()).get(MapViewModel.class);
        locationHelper = new LocationHelper(requireContext());

        vm.getVisibleGyms().observe(getViewLifecycleOwner(), this::renderGyms);
        vm.getSelectedGym().observe(getViewLifecycleOwner(), this::onGymSelected);
        vm.getUserLatLng().observe(getViewLifecycleOwner(), u -> {
            if (u != null && adapter != null) adapter.setUserLatLng(u);
        });

        if (locationHelper.hasPermission()) centerOnUser(false);
    }

    private void setupMap() {
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.setHorizontalMapRepetitionEnabled(false);
        mapView.setVerticalMapRepetitionEnabled(false);
        mapView.setBuiltInZoomControls(false);
        mapView.getController().setZoom(14.0);
        mapView.getController().setCenter(
                new GeoPoint(Constants.CALACA_CENTER_LAT, Constants.CALACA_CENTER_LNG));

        infoWindow = new GymMarkerInfoWindow(mapView, new GymMarkerInfoWindow.Listener() {
            @Override public void onDirections(@NonNull Gym g) { launchDirectionsFor(g); }
            @Override public void onDetails(@NonNull Gym g) { openDetail(g); }
        });
    }

    private void launchDirectionsFor(@NonNull Gym g) {
        if (g.getGeo() == null) return;
        android.net.Uri gmm = android.net.Uri.parse(String.format(java.util.Locale.US,
                "geo:%f,%f?q=%f,%f(%s)",
                g.getLatitude(), g.getLongitude(),
                g.getLatitude(), g.getLongitude(),
                android.net.Uri.encode(g.getName() == null ? "Gym" : g.getName())));
        Intent i = new Intent(Intent.ACTION_VIEW, gmm);
        i.setPackage("com.google.android.apps.maps");
        if (i.resolveActivity(requireActivity().getPackageManager()) == null) {
            i = new Intent(Intent.ACTION_VIEW, gmm);
        }
        try { startActivity(i); }
        catch (Throwable t) { toast("No maps app installed."); }
    }

    private void setupSheet() {
        adapter = new GymCardAdapter(GymCardAdapter.Mode.HORIZONTAL, (gym, pos) -> openDetail(gym));
        LinearLayoutManager lm = new LinearLayoutManager(requireContext(),
                LinearLayoutManager.HORIZONTAL, false);
        gymsRecycler.setLayoutManager(lm);
        gymsRecycler.setAdapter(adapter);
        SnapHelper snap = new PagerSnapHelper();
        snap.attachToRecyclerView(gymsRecycler);
        gymsRecycler.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView rv, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    int p = lm.findFirstCompletelyVisibleItemPosition();
                    Gym g = adapter.getItemAt(p);
                    if (g != null && g.getGeo() != null) {
                        mapView.getController().animateTo(
                                new GeoPoint(g.getLatitude(), g.getLongitude()));
                        highlightMarker(g.getId());
                    }
                }
            }
        });
    }

    private void setupSearchAndFilter() {
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {
                if (vm != null) vm.setQuery(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        filterButton.setOnClickListener(v ->
                com.bobis.gymlocator.ui.gym.FilterBottomSheet.newInstance()
                        .show(getParentFragmentManager(), "filter"));
    }

    private void setupFab() {
        myLocationFab.setOnClickListener(v -> {
            if (locationHelper.hasPermission()) {
                centerOnUser(true);
            } else {
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
            }
        });
    }

    @SuppressLint("MissingPermission")
    private void centerOnUser(boolean animate) {
        if (ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        locationHelper.getLastLocation().addOnSuccessListener(loc -> {
            if (loc == null) return;
            vm.setUserLocation(loc.getLatitude(), loc.getLongitude());
            GeoPoint gp = new GeoPoint(loc.getLatitude(), loc.getLongitude());
            if (animate) mapView.getController().animateTo(gp);
            else mapView.getController().setCenter(gp);
            mapView.getController().setZoom(15.0);
        });
    }

    private void renderGyms(@Nullable List<Gym> gyms) {
        mapView.getOverlays().clear();
        markers.clear();
        if (gyms == null || gyms.isEmpty()) {
            adapter.submit(new java.util.ArrayList<>());
            sheetEmpty.setVisibility(View.VISIBLE);
            gymsRecycler.setVisibility(View.GONE);
            mapView.invalidate();
            return;
        }
        sheetEmpty.setVisibility(View.GONE);
        gymsRecycler.setVisibility(View.VISIBLE);
        adapter.submit(gyms);

        for (Gym g : gyms) {
            if (g == null || g.getGeo() == null) continue;
            Marker m = new Marker(mapView);
            m.setPosition(new GeoPoint(g.getLatitude(), g.getLongitude()));
            m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            m.setIcon(pinDrawable(false));
            if (infoWindow != null) m.setInfoWindow(infoWindow);
            m.setOnMarkerClickListener((marker, mv) -> {
                org.osmdroid.views.overlay.infowindow.InfoWindow.closeAllInfoWindowsOn(mv);
                if (infoWindow != null) {
                    infoWindow.setGym(g);
                    marker.showInfoWindow();
                }
                vm.selectGym(g);
                return true;
            });
            mapView.getOverlays().add(m);
            markers.put(g.getId(), m);
        }
        mapView.invalidate();
    }

    private void onGymSelected(@Nullable Gym g) {
        if (g == null) return;
        int idx = adapter.indexOf(g.getId());
        if (idx >= 0) gymsRecycler.smoothScrollToPosition(idx);
        if (g.getGeo() != null) {
            mapView.getController().animateTo(new GeoPoint(g.getLatitude(), g.getLongitude()));
        }
        highlightMarker(g.getId());
    }

    private void highlightMarker(@Nullable String gymId) {
        if (selectedGymId != null) {
            Marker prev = markers.get(selectedGymId);
            if (prev != null) prev.setIcon(pinDrawable(false));
        }
        if (gymId != null) {
            Marker cur = markers.get(gymId);
            if (cur != null) cur.setIcon(pinDrawable(true));
        }
        selectedGymId = gymId;
        mapView.invalidate();
    }

    @Nullable
    private Drawable pinDrawable(boolean selected) {
        int res = selected ? R.drawable.marker_gym_selected : R.drawable.marker_gym;
        int size = selected ? 52 : 40;
        return BitmapHelper.sizedDrawable(requireContext(), res, size);
    }

    private void openDetail(@NonNull Gym g) {
        if (g.getId() == null) return;
        startActivity(GymDetailActivity.intent(requireContext(), g.getId()));
    }

    private void toast(String s) {
        Toast.makeText(requireContext(), s, Toast.LENGTH_SHORT).show();
    }

    @Override public void onResume() { super.onResume(); mapView.onResume(); }
    @Override public void onPause() { mapView.onPause(); super.onPause(); }
    @Override public void onDestroyView() {
        mapView.onDetach();
        super.onDestroyView();
    }
}
