package com.bobis.gymlocator.ui.owner;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ViewFlipper;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.model.Gym;
import com.bobis.gymlocator.data.remote.CloudinaryUploader;
import com.bobis.gymlocator.data.repository.GymRepository;
import com.bobis.gymlocator.util.BitmapHelper;
import com.bobis.gymlocator.util.Constants;
import com.bobis.gymlocator.viewmodel.OwnerViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AddGymActivity extends AppCompatActivity {

    public static final String EXTRA_GYM_ID = "gymId";

    private static final int STEP_BASIC = 0;
    private static final int STEP_LOCATION = 1;
    private static final int STEP_PHOTOS = 2;
    private static final int STEP_FEES = 3;
    private static final int STEP_AMENITIES = 4;
    private static final int STEP_SUBMIT = 5;
    private static final int STEP_COUNT = 6;

    private ViewFlipper flipper;
    private LinearProgressIndicator progress;
    private TextView stepLabel;
    private MaterialButton backButton, nextButton;

    private TextInputEditText nameInput, addressInput;
    private TextInputLayout nameLayout, addressLayout;
    private LinearLayout hoursContainer;
    private final Map<String, TextInputEditText> hourInputs = new HashMap<>();

    private org.osmdroid.views.MapView pickerMap;
    @Nullable private org.osmdroid.views.overlay.Marker pickerMarker;
    @Nullable private GeoPoint pickedPoint;

    private PhotoThumbAdapter photoAdapter;
    private TextView photoCountLabel;

    private TextInputEditText dailyFeeInput, monthlyFeeInput, annualFeeInput;

    private ChipGroup amenityChips;

    private TextView summaryText;

    private OwnerViewModel vm;

    @Nullable private String editGymId;
    private boolean editMode;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotos =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(8), uris -> {
                if (uris == null || uris.isEmpty()) return;
                for (Uri u : uris) uploadOne(u);
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_gym);

        editGymId = getIntent().getStringExtra(EXTRA_GYM_ID);
        editMode = editGymId != null;

        Toolbar tb = findViewById(R.id.addToolbar);
        tb.setTitle(editMode ? "Edit Gym" : getString(R.string.add_gym));
        tb.setNavigationOnClickListener(v -> finish());

        flipper = findViewById(R.id.stepFlipper);
        progress = findViewById(R.id.progress);
        stepLabel = findViewById(R.id.stepLabel);
        backButton = findViewById(R.id.backButton);
        nextButton = findViewById(R.id.nextButton);

        vm = new ViewModelProvider(this).get(OwnerViewModel.class);

        setupBasic();
        setupLocation();
        setupPhotos();
        setupFees();
        setupAmenities();
        setupSubmit();

        backButton.setOnClickListener(v -> goBack());
        nextButton.setOnClickListener(v -> goNext());

        updateStepUi();

        if (editMode) {
            loadGymForEdit(editGymId);
        }
    }

    private void loadGymForEdit(@NonNull String gymId) {
        nextButton.setEnabled(false);
        GymRepository.get().fetchGymOnce(gymId)
                .addOnSuccessListener(snap -> {
                    if (snap == null || !snap.exists()) {
                        Toast.makeText(this, "Gym not found", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }
                    Gym g = snap.toObject(Gym.class);
                    if (g == null) { finish(); return; }
                    g.setId(snap.getId());
                    prefillFromGym(g);
                    nextButton.setEnabled(true);
                })
                .addOnFailureListener(e -> {
                    nextButton.setEnabled(true);
                    Toast.makeText(this, "Couldn't load gym: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void prefillFromGym(@NonNull Gym g) {
        nameInput.setText(g.getName());
        addressInput.setText(g.getAddress());

        if (g.getHours() != null) {
            for (Map.Entry<String, String> e : g.getHours().entrySet()) {
                TextInputEditText input = hourInputs.get(e.getKey());
                if (input != null) input.setText(e.getValue());
            }
        }

        if (g.getGeo() != null) {
            GeoPoint p = new GeoPoint(g.getLatitude(), g.getLongitude());
            placePin(p);
            pickerMap.getController().animateTo(p);
        }

        if (g.getPhotos() != null) {
            for (String url : g.getPhotos()) photoAdapter.addUploaded(url);
            updatePhotoLabel();
        }

        if (g.getDailyFee() > 0) dailyFeeInput.setText(String.valueOf((long) g.getDailyFee()));
        if (g.getMonthlyFee() > 0) monthlyFeeInput.setText(String.valueOf((long) g.getMonthlyFee()));
        if (g.getAnnualFee() > 0) annualFeeInput.setText(String.valueOf((long) g.getAnnualFee()));

        if (g.getAmenities() != null) {
            for (int i = 0; i < amenityChips.getChildCount(); i++) {
                Chip c = (Chip) amenityChips.getChildAt(i);
                if (g.getAmenities().contains(c.getText().toString())) c.setChecked(true);
            }
        }
    }


    private void setupBasic() {
        nameInput = findViewById(R.id.nameInput);
        addressInput = findViewById(R.id.addressInput);
        nameLayout = findViewById(R.id.nameLayout);
        addressLayout = findViewById(R.id.addressLayout);
        hoursContainer = findViewById(R.id.hoursContainer);

        String[] keys = {"mon", "tue", "wed", "thu", "fri", "sat", "sun"};
        for (int i = 0; i < keys.length; i++) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_hours_row, hoursContainer, false);
            TextView dayLabel = row.findViewById(R.id.dayLabel);
            TextInputEditText input = row.findViewById(R.id.hoursInput);
            dayLabel.setText(Constants.DAYS[i]);
            hourInputs.put(keys[i], input);
            hoursContainer.addView(row);
        }
    }

    private void setupLocation() {
        pickerMap = findViewById(R.id.pickerMap);
        pickerMap.setTileSource(TileSourceFactory.MAPNIK);
        pickerMap.setMultiTouchControls(true);
        pickerMap.getController().setZoom(14.0);
        pickerMap.getController().setCenter(new GeoPoint(
                Constants.CALACA_CENTER_LAT, Constants.CALACA_CENTER_LNG));

        org.osmdroid.views.overlay.MapEventsOverlay events =
                new org.osmdroid.views.overlay.MapEventsOverlay(new MapEventsReceiver() {
                    @Override public boolean singleTapConfirmedHelper(GeoPoint p) {
                        placePin(p);
                        return true;
                    }
                    @Override public boolean longPressHelper(GeoPoint p) { return false; }
                });
        pickerMap.getOverlays().add(events);
    }

    private void placePin(GeoPoint p) {
        pickedPoint = p;
        if (pickerMarker == null) {
            pickerMarker = new org.osmdroid.views.overlay.Marker(pickerMap);
            pickerMarker.setAnchor(
                    org.osmdroid.views.overlay.Marker.ANCHOR_CENTER,
                    org.osmdroid.views.overlay.Marker.ANCHOR_BOTTOM);
            pickerMarker.setIcon(BitmapHelper.sizedDrawable(this, R.drawable.marker_gym, 44));
            pickerMap.getOverlays().add(pickerMarker);
        }
        pickerMarker.setPosition(p);
        pickerMap.invalidate();
    }

    private void setupPhotos() {
        MaterialButton pickBtn = findViewById(R.id.pickPhotosButton);
        photoCountLabel = findViewById(R.id.photoCountLabel);
        RecyclerView rv = findViewById(R.id.photosRecycler);

        photoAdapter = new PhotoThumbAdapter();
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(photoAdapter);
        rv.setNestedScrollingEnabled(false);

        pickBtn.setOnClickListener(v -> pickPhotos.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        updatePhotoLabel();
    }

    private void uploadOne(Uri uri) {
        photoAdapter.addLocal(uri);
        updatePhotoLabel();
        CloudinaryUploader.uploadImage(this, uri, new CloudinaryUploader.Callback() {
            @Override public void onSuccess(@NonNull String secureUrl) {
                photoAdapter.markUploaded(uri, secureUrl);
                updatePhotoLabel();
            }
            @Override public void onError(@NonNull Throwable t) {
                photoAdapter.markFailed(uri);
                updatePhotoLabel();
                Toast.makeText(AddGymActivity.this,
                        "Upload failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void updatePhotoLabel() {
        int total = photoAdapter.totalCount();
        int uploaded = photoAdapter.uploadedUrls().size();
        photoCountLabel.setText(uploaded + " of " + total + " uploaded");
    }

    private void setupFees() {
        dailyFeeInput = findViewById(R.id.dailyFeeInput);
        monthlyFeeInput = findViewById(R.id.monthlyFeeInput);
        annualFeeInput = findViewById(R.id.annualFeeInput);
    }

    private void setupAmenities() {
        amenityChips = findViewById(R.id.amenityChips);
        ColorStateList bg = ContextCompat.getColorStateList(this, R.color.chip_bg_filter);
        ColorStateList text = ContextCompat.getColorStateList(this, R.color.chip_text_filter);
        for (String a : Constants.AMENITIES) {
            Chip c = new Chip(this);
            c.setText(a);
            c.setCheckable(true);
            c.setClickable(true);
            c.setFocusable(true);
            c.setChipStrokeColorResource(R.color.navy_primary);
            c.setChipStrokeWidth(2f);
            if (bg != null) c.setChipBackgroundColor(bg);
            if (text != null) c.setTextColor(text);
            c.setCheckedIconVisible(false);
            amenityChips.addView(c);
        }
    }

    private void setupSubmit() {
        summaryText = findViewById(R.id.summaryText);
    }

    private void goBack() {
        int idx = flipper.getDisplayedChild();
        if (idx == 0) { finish(); return; }
        flipper.setDisplayedChild(idx - 1);
        updateStepUi();
    }

    private void goNext() {
        int idx = flipper.getDisplayedChild();
        if (!validateStep(idx)) return;
        if (idx == STEP_SUBMIT) {
            submit();
            return;
        }
        if (idx + 1 == STEP_SUBMIT) renderSummary();
        flipper.setDisplayedChild(idx + 1);
        updateStepUi();
    }

    private boolean validateStep(int idx) {
        switch (idx) {
            case STEP_BASIC:
                nameLayout.setError(null);
                addressLayout.setError(null);
                if (TextUtils.isEmpty(nameInput.getText())) {
                    nameLayout.setError("Required");
                    return false;
                }
                if (TextUtils.isEmpty(addressInput.getText())) {
                    addressLayout.setError("Required");
                    return false;
                }
                return true;
            case STEP_LOCATION:
                if (pickedPoint == null) {
                    Toast.makeText(this, "Tap the map to set location", Toast.LENGTH_SHORT).show();
                    return false;
                }
                return true;
            case STEP_PHOTOS:
                if (photoAdapter.isUploading()) {
                    Toast.makeText(this, "Wait for uploads to finish", Toast.LENGTH_SHORT).show();
                    return false;
                }
                return true;
            default:
                return true;
        }
    }

    private void updateStepUi() {
        int idx = flipper.getDisplayedChild();
        progress.setProgress(idx + 1);
        int[] labels = {
                R.string.step_basic_info, R.string.step_location, R.string.step_photos,
                R.string.step_fees, R.string.step_amenities, R.string.step_submit};
        stepLabel.setText(labels[idx]);
        backButton.setText(R.string.back);
        if (idx == STEP_SUBMIT) {
            nextButton.setText(editMode ? R.string.save : R.string.submit);
        } else {
            nextButton.setText(R.string.next);
        }
    }

    private void renderSummary() {
        Gym g = collect();
        StringBuilder sb = new StringBuilder();
        sb.append(g.getName()).append("\n").append(g.getAddress()).append("\n\n");
        sb.append(String.format(Locale.US,
                "Daily ₱%d · Monthly ₱%d · Annual ₱%d\n\n",
                (long) g.getDailyFee(), (long) g.getMonthlyFee(), (long) g.getAnnualFee()));
        sb.append("Amenities: ");
        if (g.getAmenities() != null && !g.getAmenities().isEmpty()) {
            sb.append(String.join(", ", g.getAmenities()));
        } else sb.append("—");
        sb.append("\nPhotos: ").append(g.getPhotos() == null ? 0 : g.getPhotos().size());
        summaryText.setText(sb.toString());
    }

    private Gym collect() {
        Gym g = new Gym();
        g.setName(String.valueOf(nameInput.getText()).trim());
        g.setAddress(String.valueOf(addressInput.getText()).trim());
        if (pickedPoint != null) {
            g.setGeo(new com.google.firebase.firestore.GeoPoint(
                    pickedPoint.getLatitude(), pickedPoint.getLongitude()));
        }
        g.setDailyFee(parse(dailyFeeInput));
        g.setMonthlyFee(parse(monthlyFeeInput));
        g.setAnnualFee(parse(annualFeeInput));
        g.setPhotos(photoAdapter.uploadedUrls());

        List<String> picked = new ArrayList<>();
        for (int i = 0; i < amenityChips.getChildCount(); i++) {
            Chip c = (Chip) amenityChips.getChildAt(i);
            if (c.isChecked()) picked.add(c.getText().toString());
        }
        g.setAmenities(picked);

        Map<String, String> hours = new HashMap<>();
        for (Map.Entry<String, TextInputEditText> e : hourInputs.entrySet()) {
            String v = String.valueOf(e.getValue().getText()).trim();
            if (!v.isEmpty()) hours.put(e.getKey(), v);
        }
        g.setHours(hours);
        g.setVerified(false);

        String uid = FirebaseAuth.getInstance().getUid();
        if (uid != null) g.setOwnerId(uid);
        return g;
    }

    private double parse(TextInputEditText t) {
        String s = String.valueOf(t.getText()).trim();
        if (s.isEmpty()) return 0;
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { return 0; }
    }

    private void submit() {
        nextButton.setEnabled(false);
        nextButton.setText(editMode ? "Saving…" : "Submitting…");
        Gym g = collect();

        if (editMode && editGymId != null) {
            Map<String, Object> updates = new HashMap<>();
            updates.put("name", g.getName());
            updates.put("address", g.getAddress());
            if (g.getGeo() != null) updates.put("geo", g.getGeo());
            updates.put("dailyFee", g.getDailyFee());
            updates.put("monthlyFee", g.getMonthlyFee());
            updates.put("annualFee", g.getAnnualFee());
            updates.put("photos", g.getPhotos());
            updates.put("amenities", g.getAmenities());
            updates.put("hours", g.getHours());

            GymRepository.get().updateGym(editGymId, updates)
                    .addOnSuccessListener(x -> {
                        Toast.makeText(this, "Gym updated", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        nextButton.setEnabled(true);
                        nextButton.setText(R.string.save);
                        Toast.makeText(this, "Save failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    });
            return;
        }

        vm.addGym(g).addOnSuccessListener(ref -> {
            String gymId = ref.getId();
            String uid = FirebaseAuth.getInstance().getUid();
            if (uid != null) vm.linkGymToOwner(uid, gymId);
            Toast.makeText(this, "Gym submitted!", Toast.LENGTH_SHORT).show();
            Intent i = new Intent(this, OwnerDashboardActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        }).addOnFailureListener(e -> {
            nextButton.setEnabled(true);
            nextButton.setText(R.string.submit);
            Toast.makeText(this, "Submit failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        });
    }

    @Override protected void onResume() { super.onResume(); pickerMap.onResume(); }
    @Override protected void onPause() { pickerMap.onPause(); super.onPause(); }
    @Override protected void onDestroy() { pickerMap.onDetach(); super.onDestroy(); }
}
