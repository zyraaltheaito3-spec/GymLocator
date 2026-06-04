package com.bobis.gymlocator.ui.gym;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.model.Review;
import com.bobis.gymlocator.data.remote.FirestoreService;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AllReviewsActivity extends AppCompatActivity {

    public static final String EXTRA_GYM_ID = "gymId";

    public static Intent intent(@NonNull Context ctx, @NonNull String gymId) {
        Intent i = new Intent(ctx, AllReviewsActivity.class);
        i.putExtra(EXTRA_GYM_ID, gymId);
        return i;
    }

    private String gymId;
    private ReviewAdapter adapter;
    private TextView averageRating, totalCount, emptyState;
    @Nullable private ListenerRegistration reg;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_all_reviews);

        gymId = getIntent().getStringExtra(EXTRA_GYM_ID);
        if (gymId == null) { finish(); return; }

        Toolbar tb = findViewById(R.id.reviewsToolbar);
        tb.setNavigationOnClickListener(v -> finish());

        averageRating = findViewById(R.id.averageRating);
        totalCount = findViewById(R.id.totalCount);
        emptyState = findViewById(R.id.emptyReviews);

        RecyclerView rv = findViewById(R.id.allReviewsRecycler);
        adapter = new ReviewAdapter();
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        ExtendedFloatingActionButton fab = findViewById(R.id.writeReviewFab);
        fab.setOnClickListener(v -> WriteReviewBottomSheet.newInstance(gymId)
                .show(getSupportFragmentManager(), "write_review"));

        observe();
    }

    private void observe() {
        reg = FirestoreService.get().reviews()
                .whereEqualTo("gymId", gymId)
                .addSnapshotListener((snap, err) -> {
                    if (err != null || snap == null) {
                        android.util.Log.w("AllReviews",
                                "review listener failed", err);
                        adapter.submit(new ArrayList<>());
                        emptyState.setVisibility(View.VISIBLE);
                        averageRating.setText("—");
                        totalCount.setText("No reviews");
                        return;
                    }
                    List<Review> list = new ArrayList<>();
                    double total = 0;
                    snap.forEach(d -> {
                        Review r = d.toObject(Review.class);
                        if (r != null) {
                            r.setId(d.getId());
                            list.add(r);
                        }
                    });
                    list.sort((a, b) -> {
                        java.util.Date ad = a.getCreatedAt();
                        java.util.Date bd = b.getCreatedAt();
                        long at = ad == null ? 0L : ad.getTime();
                        long bt = bd == null ? 0L : bd.getTime();
                        return Long.compare(bt, at);
                    });
                    for (Review r : list) total += r.getRating();
                    adapter.submit(list);

                    boolean empty = list.isEmpty();
                    emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);

                    if (empty) {
                        averageRating.setText("—");
                        totalCount.setText("No reviews");
                    } else {
                        double avg = total / list.size();
                        averageRating.setText(String.format(Locale.US, "%.1f", avg));
                        totalCount.setText(list.size() + (list.size() == 1
                                ? " review" : " reviews"));
                    }
                });
    }

    @Override
    protected void onDestroy() {
        if (reg != null) reg.remove();
        super.onDestroy();
    }
}
