package com.bobis.gymlocator.ui.gym;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.repository.GymRepository;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class WriteReviewBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_GYM_ID = "gymId";

    public static WriteReviewBottomSheet newInstance(@NonNull String gymId) {
        WriteReviewBottomSheet f = new WriteReviewBottomSheet();
        Bundle b = new Bundle();
        b.putString(ARG_GYM_ID, gymId);
        f.setArguments(b);
        return f;
    }

    private String gymId;
    private int rating = 0;
    private final ImageView[] stars = new ImageView[5];
    private TextView ratingHint;
    private TextInputEditText commentInput;
    private MaterialButton postButton;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_write_review, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        gymId = getArguments() != null ? getArguments().getString(ARG_GYM_ID) : null;
        if (gymId == null) { dismiss(); return; }

        stars[0] = view.findViewById(R.id.star1);
        stars[1] = view.findViewById(R.id.star2);
        stars[2] = view.findViewById(R.id.star3);
        stars[3] = view.findViewById(R.id.star4);
        stars[4] = view.findViewById(R.id.star5);
        ratingHint = view.findViewById(R.id.ratingHint);
        commentInput = view.findViewById(R.id.commentInput);
        postButton = view.findViewById(R.id.postReviewButton);

        for (int i = 0; i < stars.length; i++) {
            final int value = i + 1;
            stars[i].setOnClickListener(v -> setRating(value));
        }

        postButton.setOnClickListener(v -> submit());
    }

    private void setRating(int value) {
        rating = value;
        for (int i = 0; i < stars.length; i++) {
            boolean filled = i < value;
            stars[i].setImageResource(
                    filled ? R.drawable.ic_star_filled : R.drawable.ic_star_empty);
            stars[i].setImageTintList(null);
        }
        ratingHint.setText(labelFor(value));
    }

    private String labelFor(int value) {
        switch (value) {
            case 1: return "Poor";
            case 2: return "Below average";
            case 3: return "Decent";
            case 4: return "Great";
            case 5: return "Excellent";
            default: return "Tap a star to rate";
        }
    }

    private void submit() {
        if (rating < 1) {
            Toast.makeText(requireContext(), "Tap a star to rate first", Toast.LENGTH_SHORT).show();
            return;
        }
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(requireContext(), "Sign in to leave a review", Toast.LENGTH_SHORT).show();
            return;
        }
        String comment = String.valueOf(commentInput.getText()).trim();
        if (TextUtils.isEmpty(comment)) comment = "";

        postButton.setEnabled(false);
        postButton.setText("Posting…");

        String displayName = user.getDisplayName();
        if (displayName == null || displayName.isEmpty()) displayName = "Anonymous";

        GymRepository.get().submitReview(gymId, user.getUid(), displayName, rating, comment)
                .addOnSuccessListener(x -> {
                    Toast.makeText(requireContext(), "Review posted", Toast.LENGTH_SHORT).show();
                    dismiss();
                })
                .addOnFailureListener(e -> {
                    postButton.setEnabled(true);
                    postButton.setText("Post review");
                    Toast.makeText(requireContext(),
                            "Couldn't post review: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
}
