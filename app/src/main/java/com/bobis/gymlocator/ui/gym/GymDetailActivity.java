package com.bobis.gymlocator.ui.gym;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.model.Gym;
import com.bobis.gymlocator.data.repository.UserRepository;
import com.bobis.gymlocator.util.BitmapHelper;
import com.bobis.gymlocator.util.Constants;
import com.bobis.gymlocator.util.PriceFormatter;
import com.bobis.gymlocator.viewmodel.GymDetailViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class GymDetailActivity extends AppCompatActivity {

    public static final String EXTRA_GYM_ID = "gymId";

    public static Intent intent(@NonNull Context ctx, @NonNull String gymId) {
        Intent i = new Intent(ctx, GymDetailActivity.class);
        i.putExtra(EXTRA_GYM_ID, gymId);
        return i;
    }

    private GymDetailViewModel vm;
    private PhotoCarouselAdapter photoAdapter;
    private ReviewAdapter reviewAdapter;

    private ViewPager2 photoPager;
    private TextView gymName, gymAddress, gymRating, gymReviewCount;
    private TextView dailyFee, monthlyFee, annualFee;
    private ImageView verifiedBadge;
    private ChipGroup amenityChips;
    private TableLayout hoursTable;
    private MapView miniMap;
    private RecyclerView reviewsRecycler;
    private TextView noReviews;
    private MaterialButton favoriteButton, directionsButton;
    private View promoBanner;
    private TextView promoBannerText;
    private TextView feesUpdatedLabel;
    private TextView photoCounter;
    private View permitSection;
    private ImageView permitImage;

    @Nullable private Gym currentGym;
    private boolean isFavorite;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gym_detail);

        String gymId = getIntent().getStringExtra(EXTRA_GYM_ID);
        if (gymId == null) { finish(); return; }

        Toolbar toolbar = findViewById(R.id.detailToolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        photoPager = findViewById(R.id.photoPager);
        gymName = findViewById(R.id.gymName);
        gymAddress = findViewById(R.id.gymAddress);
        gymRating = findViewById(R.id.gymRating);
        gymReviewCount = findViewById(R.id.gymReviewCount);
        dailyFee = findViewById(R.id.dailyFee);
        monthlyFee = findViewById(R.id.monthlyFee);
        annualFee = findViewById(R.id.annualFee);
        verifiedBadge = findViewById(R.id.verifiedBadge);
        amenityChips = findViewById(R.id.amenityChips);
        hoursTable = findViewById(R.id.hoursTable);
        miniMap = findViewById(R.id.miniMap);
        reviewsRecycler = findViewById(R.id.reviewsRecycler);
        noReviews = findViewById(R.id.noReviews);
        favoriteButton = findViewById(R.id.favoriteButton);
        directionsButton = findViewById(R.id.directionsButton);
        promoBanner = findViewById(R.id.promoBanner);
        promoBannerText = findViewById(R.id.promoBannerText);
        feesUpdatedLabel = findViewById(R.id.feesUpdatedLabel);
        photoCounter = findViewById(R.id.photoCounter);
        permitSection = findViewById(R.id.permitSection);
        permitImage = findViewById(R.id.permitImage);

        photoAdapter = new PhotoCarouselAdapter();
        photoPager.setAdapter(photoAdapter);
        photoPager.setUserInputEnabled(true);
        photoPager.registerOnPageChangeCallback(
                new androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
                    @Override public void onPageSelected(int position) {
                        updatePhotoCounter(position);
                    }
                });

        reviewAdapter = new ReviewAdapter();
        reviewsRecycler.setLayoutManager(new LinearLayoutManager(this));
        reviewsRecycler.setAdapter(reviewAdapter);

        setupMiniMap();

        vm = new ViewModelProvider(this).get(GymDetailViewModel.class);
        vm.setGymId(gymId);
        vm.getGym().observe(this, this::renderGym);
        vm.getReviews().observe(this, reviews -> {
            reviewAdapter.submit(reviews);
            boolean empty = reviews == null || reviews.isEmpty();
            noReviews.setVisibility(empty ? View.VISIBLE : View.GONE);
            reviewsRecycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        });

        directionsButton.setOnClickListener(v -> launchDirections());
        favoriteButton.setOnClickListener(v -> toggleFavorite());

        observeFavoriteState(gymId);

        findViewById(R.id.seeAllReviews).setOnClickListener(v -> openAllReviews());
        findViewById(R.id.writeReviewButton).setOnClickListener(v -> openWriteReview());
    }

    private void openWriteReview() {
        String id = getIntent().getStringExtra(EXTRA_GYM_ID);
        if (id == null) return;
        WriteReviewBottomSheet.newInstance(id)
                .show(getSupportFragmentManager(), "write_review");
    }

    private void openAllReviews() {
        String id = getIntent().getStringExtra(EXTRA_GYM_ID);
        if (id == null) return;
        startActivity(AllReviewsActivity.intent(this, id));
    }

    private void setupMiniMap() {
        miniMap.setTileSource(TileSourceFactory.MAPNIK);
        miniMap.setMultiTouchControls(false);
        miniMap.setBuiltInZoomControls(false);
        miniMap.setClickable(false);
        miniMap.getController().setZoom(15.0);
        miniMap.getController().setCenter(
                new GeoPoint(Constants.CALACA_CENTER_LAT, Constants.CALACA_CENTER_LNG));
    }

    private void renderGym(@Nullable Gym g) {
        if (g == null) return;
        currentGym = g;

        gymName.setText(g.getName() == null ? "" : g.getName());
        gymAddress.setText(g.getAddress() == null ? "" : g.getAddress());
        verifiedBadge.setVisibility(g.isVerified() ? View.VISIBLE : View.GONE);

        gymRating.setText(String.format(Locale.US, "%.1f", g.getRating()));
        gymReviewCount.setText("(" + g.getReviewCount() + " reviews)");

        dailyFee.setText(PriceFormatter.peso(g.getDailyFee()));
        monthlyFee.setText(PriceFormatter.peso(g.getMonthlyFee()));
        annualFee.setText(PriceFormatter.peso(g.getAnnualFee()));

        renderPromo(g);
        renderFeesUpdated(g);
        renderPhotos(g.getPhotos());
        renderAmenities(g.getAmenities());
        renderHours(g.getHours());
        renderMiniMap(g);
        renderPermit(g);
    }

    private void renderPermit(@NonNull Gym g) {
        String url = g.getBusinessPermitUrl();
        if (g.isVerified() && url != null && !url.isEmpty()) {
            permitSection.setVisibility(View.VISIBLE);
            com.bumptech.glide.Glide.with(permitImage)
                    .load(url)
                    .centerCrop()
                    .into(permitImage);
            permitImage.setOnClickListener(v -> {
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    startActivity(i);
                } catch (Throwable t) {
                    toast("Couldn't open the permit image.");
                }
            });
        } else {
            permitSection.setVisibility(View.GONE);
        }
    }

    private void renderPromo(@NonNull Gym g) {
        if (g.isPromoActive() && g.getPromoText() != null && !g.getPromoText().isEmpty()) {
            promoBanner.setVisibility(View.VISIBLE);
            promoBannerText.setText(g.getPromoText());
        } else {
            promoBanner.setVisibility(View.GONE);
        }
    }

    private void renderFeesUpdated(@NonNull Gym g) {
        java.util.Date d = g.getFeesLastUpdated();
        if (d == null) {
            feesUpdatedLabel.setVisibility(View.GONE);
            return;
        }
        CharSequence rel = android.text.format.DateUtils.getRelativeTimeSpanString(
                d.getTime(), System.currentTimeMillis(),
                android.text.format.DateUtils.MINUTE_IN_MILLIS);
        feesUpdatedLabel.setText("Fees updated " + rel);
        feesUpdatedLabel.setVisibility(View.VISIBLE);
    }

    private void renderPhotos(@Nullable List<String> photos) {
        photoAdapter.submit(photos == null ? new ArrayList<>() : photos);
        updatePhotoCounter(photoPager.getCurrentItem());
    }

    private void updatePhotoCounter(int position) {
        int total = photoAdapter == null ? 0 : photoAdapter.realCount();
        if (total > 1) {
            photoCounter.setText((position + 1) + " / " + total);
            photoCounter.setVisibility(View.VISIBLE);
        } else {
            photoCounter.setVisibility(View.GONE);
        }
    }

    private void renderAmenities(@Nullable List<String> amenities) {
        amenityChips.removeAllViews();
        if (amenities == null || amenities.isEmpty()) {
            Chip empty = new Chip(this);
            empty.setText("No amenities listed");
            empty.setChipBackgroundColorResource(R.color.surface_white);
            empty.setTextColor(getColor(R.color.text_secondary));
            amenityChips.addView(empty);
            return;
        }
        for (String a : amenities) {
            Chip c = new Chip(this);
            c.setText(a);
            c.setChipStrokeWidth(2f);
            c.setChipStrokeColorResource(R.color.navy_primary);
            c.setChipBackgroundColorResource(R.color.surface_white);
            c.setTextColor(getColor(R.color.navy_primary));
            c.setCheckable(false);
            amenityChips.addView(c);
        }
    }

    private void renderHours(@Nullable Map<String, String> hours) {
        hoursTable.removeAllViews();
        String[] keys = {"mon", "tue", "wed", "thu", "fri", "sat", "sun"};
        String[] labels = Constants.DAYS;
        for (int i = 0; i < keys.length; i++) {
            String value = hours == null ? null : hours.get(keys[i]);
            TableRow row = new TableRow(this);
            row.setPadding(0, BitmapHelper.dp(this, 4), 0, BitmapHelper.dp(this, 4));

            TextView day = new TextView(this);
            day.setText(labels[i]);
            day.setTextColor(getColor(R.color.text_secondary));
            day.setTextSize(14f);

            TextView range = new TextView(this);
            range.setText(value == null || value.isEmpty() ? "Closed" : value);
            range.setTextColor(getColor(R.color.text_primary));
            range.setTextSize(14f);

            row.addView(day);
            row.addView(range);
            hoursTable.addView(row);
        }
    }

    private void renderMiniMap(@NonNull Gym g) {
        miniMap.getOverlays().clear();
        if (g.getGeo() == null) return;
        GeoPoint gp = new GeoPoint(g.getLatitude(), g.getLongitude());
        miniMap.getController().setCenter(gp);
        miniMap.getController().setZoom(15.5);

        Marker m = new Marker(miniMap);
        m.setPosition(gp);
        m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        m.setIcon(BitmapHelper.sizedDrawable(this, R.drawable.marker_gym, 40));
        miniMap.getOverlays().add(m);
        miniMap.invalidate();
    }

    private void observeFavoriteState(String gymId) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        UserRepository.get().observeProfile(user.getUid()).observe(this, p -> {
            isFavorite = p != null && p.getFavorites() != null && p.getFavorites().contains(gymId);
            favoriteButton.setIconResource(
                    isFavorite ? R.drawable.ic_favorite : R.drawable.ic_favorite_border);
            favoriteButton.setIconTintResource(
                    isFavorite ? R.color.error_red : R.color.navy_primary);
        });
    }

    private void toggleFavorite() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            toast("Sign in to save favorites");
            return;
        }
        vm.toggleFavorite(user.getUid(), isFavorite);
    }

    private void launchDirections() {
        if (currentGym == null || currentGym.getGeo() == null) return;
        vm.onDirectionClick();
        Uri gmm = Uri.parse(String.format(Locale.US,
                "geo:%f,%f?q=%f,%f(%s)",
                currentGym.getLatitude(), currentGym.getLongitude(),
                currentGym.getLatitude(), currentGym.getLongitude(),
                Uri.encode(currentGym.getName() == null ? "Gym" : currentGym.getName())));
        Intent i = new Intent(Intent.ACTION_VIEW, gmm);
        i.setPackage("com.google.android.apps.maps");
        if (i.resolveActivity(getPackageManager()) == null) {
            i = new Intent(Intent.ACTION_VIEW, gmm);
        }
        try { startActivity(i); }
        catch (Throwable t) { toast("No maps app installed."); }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    @Override protected void onResume() { super.onResume(); miniMap.onResume(); }
    @Override protected void onPause() { miniMap.onPause(); super.onPause(); }
    @Override protected void onDestroy() { miniMap.onDetach(); super.onDestroy(); }
}
