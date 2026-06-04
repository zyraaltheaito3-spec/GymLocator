package com.bobis.gymlocator.ui.owner;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.remote.CloudinaryUploader;
import com.bobis.gymlocator.data.repository.GymRepository;
import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;

import java.util.HashMap;
import java.util.Map;

public class VerificationActivity extends AppCompatActivity {

    public static final String EXTRA_GYM_ID = "gymId";
    public static final String EXTRA_VERIFIED = "verified";
    public static final String EXTRA_EXISTING_PERMIT = "permitUrl";

    public static Intent intent(@NonNull Context ctx,
                                @NonNull String gymId,
                                boolean verified,
                                @Nullable String existingPermitUrl) {
        Intent i = new Intent(ctx, VerificationActivity.class);
        i.putExtra(EXTRA_GYM_ID, gymId);
        i.putExtra(EXTRA_VERIFIED, verified);
        if (existingPermitUrl != null) i.putExtra(EXTRA_EXISTING_PERMIT, existingPermitUrl);
        return i;
    }

    private String gymId;
    @Nullable private String pendingPermitUrl;
    @Nullable private String existingPermitUrl;

    private TextView statusPill;
    private TextView helpText;
    private ImageView permitThumb;
    private MaterialButton uploadButton;
    private MaterialButton submitButton;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPermit =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) uploadAndShow(uri);
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_verification);

        Toolbar tb = findViewById(R.id.verToolbar);
        tb.setNavigationOnClickListener(v -> finish());

        gymId = getIntent().getStringExtra(EXTRA_GYM_ID);
        boolean verified = getIntent().getBooleanExtra(EXTRA_VERIFIED, false);
        existingPermitUrl = getIntent().getStringExtra(EXTRA_EXISTING_PERMIT);
        if (gymId == null) { finish(); return; }

        statusPill = findViewById(R.id.statusPill);
        helpText = findViewById(R.id.helpText);
        permitThumb = findViewById(R.id.permitThumb);
        uploadButton = findViewById(R.id.permitButton);
        submitButton = findViewById(R.id.submitVerification);

        if (verified) {
            renderStatus("VERIFIED");
        } else {
            renderStatus("PENDING");
        }

        if (!TextUtils.isEmpty(existingPermitUrl)) {
            permitThumb.setVisibility(View.VISIBLE);
            Glide.with(permitThumb).load(existingPermitUrl).centerCrop().into(permitThumb);
            uploadButton.setText("Replace business permit");
        } else {
            uploadButton.setText("Upload business permit");
        }
        updateSubmitState();

        uploadButton.setOnClickListener(v ->
                pickPermit.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));

        submitButton.setOnClickListener(v -> submit());
    }

    private void uploadAndShow(Uri uri) {
        permitThumb.setVisibility(View.VISIBLE);
        Glide.with(permitThumb).load(uri).centerCrop().into(permitThumb);
        uploadButton.setEnabled(false);
        uploadButton.setText("Uploading…");
        submitButton.setEnabled(false);

        CloudinaryUploader.uploadImage(this, uri, new CloudinaryUploader.Callback() {
            @Override public void onSuccess(@NonNull String secureUrl) {
                pendingPermitUrl = secureUrl;
                uploadButton.setEnabled(true);
                uploadButton.setText("Replace business permit");
                updateSubmitState();
            }
            @Override public void onError(@NonNull Throwable t) {
                pendingPermitUrl = null;
                uploadButton.setEnabled(true);
                uploadButton.setText(TextUtils.isEmpty(existingPermitUrl)
                        ? "Upload business permit"
                        : "Replace business permit");
                updateSubmitState();
                Toast.makeText(VerificationActivity.this,
                        "Upload failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void updateSubmitState() {
        boolean hasPermit = !TextUtils.isEmpty(pendingPermitUrl)
                || !TextUtils.isEmpty(existingPermitUrl);
        submitButton.setEnabled(hasPermit);
    }

    private void submit() {
        String permitToSave = !TextUtils.isEmpty(pendingPermitUrl)
                ? pendingPermitUrl
                : existingPermitUrl;
        if (TextUtils.isEmpty(permitToSave)) {
            Toast.makeText(this, "Upload a business permit first.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        submitButton.setEnabled(false);
        submitButton.setText("Submitting…");

        Map<String, Object> updates = new HashMap<>();
        updates.put("businessPermitUrl", permitToSave);
        updates.put("verified", true);

        GymRepository.get().updateGym(gymId, updates)
                .addOnSuccessListener(x -> {
                    Toast.makeText(this,
                            "Verified! Your gym is now visible on the map.",
                            Toast.LENGTH_LONG).show();
                    renderStatus("VERIFIED");
                    existingPermitUrl = permitToSave;
                    pendingPermitUrl = null;
                    submitButton.setEnabled(false);
                    submitButton.setText("Verified");
                })
                .addOnFailureListener(e -> {
                    submitButton.setEnabled(true);
                    submitButton.setText("Submit for verification");
                    Toast.makeText(this,
                            "Verification failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void renderStatus(@NonNull String status) {
        switch (status) {
            case "VERIFIED":
                statusPill.setBackgroundResource(R.drawable.bg_pill_verified);
                statusPill.setText(R.string.status_verified);
                statusPill.setTextColor(getColor(R.color.success_green));
                helpText.setText("Your gym is verified and visible on the map. "
                        + "Users can tap on your business permit to confirm legitimacy.");
                submitButton.setText("Verified");
                break;
            case "REJECTED":
                statusPill.setBackgroundResource(R.drawable.bg_pill_rejected);
                statusPill.setText(R.string.status_rejected);
                statusPill.setTextColor(getColor(R.color.error_red));
                helpText.setText("Your previous business permit was rejected. "
                        + "Upload a clearer photo of a valid permit and resubmit.");
                submitButton.setText("Resubmit");
                break;
            case "PENDING":
            default:
                statusPill.setBackgroundResource(R.drawable.bg_pill_pending);
                statusPill.setText(R.string.status_pending);
                statusPill.setTextColor(getColor(R.color.warning_yellow));
                helpText.setText("Your gym is hidden from users until you upload a business permit. "
                        + "Upload a clear photo of your permit below, then tap Submit.");
                submitButton.setText("Submit for verification");
                break;
        }
    }
}
