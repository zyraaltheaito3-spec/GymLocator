package com.bobis.gymlocator.ui.owner;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.model.Gym;
import com.bobis.gymlocator.data.repository.AuthRepository;
import com.bobis.gymlocator.ui.main.MainActivity;
import com.bobis.gymlocator.ui.settings.AccountSettingsActivity;
import com.bobis.gymlocator.ui.splash.SplashActivity;
import com.bobis.gymlocator.viewmodel.OwnerViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class OwnerDashboardActivity extends AppCompatActivity {

    private OwnerViewModel vm;
    @Nullable private Gym currentGym;

    private TextView statViewsValue;
    private TextView statSavesValue;
    private TextView statDirValue;
    private TextView myGymName, myGymPhotos;
    private MaterialCardView myGymCard, promoCard, unverifiedWarningCard;
    private MaterialButton addGymButton, updateFeesButton, savePromoButton, verificationButton;
    private MaterialSwitch promoSwitch;
    private com.google.android.material.textfield.TextInputEditText promoTextInput;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_dashboard);

        Toolbar tb = findViewById(R.id.ownerToolbar);
        tb.setNavigationOnClickListener(v -> goBackToUserView());

        getOnBackPressedDispatcher().addCallback(this,
                new androidx.activity.OnBackPressedCallback(true) {
                    @Override public void handleOnBackPressed() {
                        goBackToUserView();
                    }
                });

        bindStat(R.id.statViews, R.string.profile_views, "0");
        bindStat(R.id.statSaves, R.string.saves, "0");
        bindStat(R.id.statDirections, R.string.direction_clicks, "0");

        statViewsValue = findViewById(R.id.statViews).findViewById(R.id.statValue);
        statSavesValue = findViewById(R.id.statSaves).findViewById(R.id.statValue);
        statDirValue = findViewById(R.id.statDirections).findViewById(R.id.statValue);

        myGymCard = findViewById(R.id.myGymCard);
        myGymName = findViewById(R.id.myGymName);
        myGymPhotos = findViewById(R.id.myGymPhotos);
        addGymButton = findViewById(R.id.addGymButton);
        updateFeesButton = findViewById(R.id.updateFeesButton);
        promoCard = findViewById(R.id.promoCard);
        promoSwitch = findViewById(R.id.promoSwitch);
        promoTextInput = findViewById(R.id.promoTextInput);
        savePromoButton = findViewById(R.id.savePromoButton);
        savePromoButton.setOnClickListener(v -> savePromoText());
        unverifiedWarningCard = findViewById(R.id.unverifiedWarningCard);
        verificationButton = findViewById(R.id.verificationButton);
        verificationButton.setOnClickListener(v -> openVerification());

        addGymButton.setOnClickListener(v ->
                startActivity(new Intent(this, AddGymActivity.class)));
        updateFeesButton.setOnClickListener(v -> openEditFees());
        findViewById(R.id.editGymButton).setOnClickListener(v -> openEditGym());

        promoSwitch.setOnCheckedChangeListener((b, checked) -> {
            if (currentGym != null && currentGym.getId() != null) {
                vm.togglePromo(currentGym.getId(), checked, currentGym.getPromoText());
            }
        });

        findViewById(R.id.browseGymsButton).setOnClickListener(v ->
                startActivity(new Intent(this, MainActivity.class)));

        findViewById(R.id.ownerAccountButton).setOnClickListener(v ->
                startActivity(new Intent(this, AccountSettingsActivity.class)));

        findViewById(R.id.signOutButton).setOnClickListener(v -> {
            AuthRepository.get().signOut();
            Intent i = new Intent(this, SplashActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        });

        vm = new ViewModelProvider(this).get(OwnerViewModel.class);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { finish(); return; }
        vm.setOwnerId(user.getUid());
        vm.getMyGym().observe(this, this::renderGym);
    }

    private void bindStat(int includeId, int labelRes, String initialValue) {
        View card = findViewById(includeId);
        TextView v = card.findViewById(R.id.statValue);
        TextView l = card.findViewById(R.id.statLabel);
        v.setText(initialValue);
        l.setText(labelRes);
    }

    private void renderGym(@Nullable Gym g) {
        currentGym = g;
        if (g == null) {
            myGymCard.setVisibility(View.GONE);
            updateFeesButton.setVisibility(View.GONE);
            promoCard.setVisibility(View.GONE);
            unverifiedWarningCard.setVisibility(View.GONE);
            verificationButton.setVisibility(View.GONE);
            addGymButton.setVisibility(View.VISIBLE);
            statViewsValue.setText("0");
            statSavesValue.setText("0");
            statDirValue.setText("0");
            return;
        }
        myGymCard.setVisibility(View.VISIBLE);
        updateFeesButton.setVisibility(View.VISIBLE);
        promoCard.setVisibility(View.VISIBLE);
        addGymButton.setVisibility(View.GONE);

        boolean verified = g.isVerified();
        unverifiedWarningCard.setVisibility(verified ? View.GONE : View.VISIBLE);
        verificationButton.setVisibility(View.VISIBLE);
        verificationButton.setText(verified
                ? "Verified ✓ — view permit"
                : "Upload business permit");

        myGymName.setText(g.getName() == null ? "Unnamed gym" : g.getName());
        int count = g.getPhotos() == null ? 0 : g.getPhotos().size();
        myGymPhotos.setText(count + (count == 1 ? " photo" : " photos"));

        statViewsValue.setText(String.valueOf(g.getProfileViews()));
        statSavesValue.setText(String.valueOf(g.getSaves()));
        statDirValue.setText(String.valueOf(g.getDirectionClicks()));

        promoSwitch.setOnCheckedChangeListener(null);
        promoSwitch.setChecked(g.isPromoActive());
        promoSwitch.setOnCheckedChangeListener((b, checked) -> {
            if (g.getId() != null) {
                String text = String.valueOf(promoTextInput.getText());
                vm.togglePromo(g.getId(), checked, text);
            }
        });

        if (!promoTextInput.hasFocus()) {
            String existing = g.getPromoText() == null ? "" : g.getPromoText();
            if (!existing.contentEquals(promoTextInput.getText() == null
                    ? "" : promoTextInput.getText())) {
                promoTextInput.setText(existing);
            }
        }
    }

    private void savePromoText() {
        if (currentGym == null || currentGym.getId() == null) return;
        String text = String.valueOf(promoTextInput.getText()).trim();
        savePromoButton.setEnabled(false);
        savePromoButton.setText("Saving…");
        vm.togglePromo(currentGym.getId(), currentGym.isPromoActive(), text)
                .addOnSuccessListener(x -> {
                    savePromoButton.setEnabled(true);
                    savePromoButton.setText("Save promo message");
                    android.widget.Toast.makeText(this, "Promo updated",
                            android.widget.Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    savePromoButton.setEnabled(true);
                    savePromoButton.setText("Save promo message");
                    android.widget.Toast.makeText(this,
                            "Save failed: " + e.getMessage(),
                            android.widget.Toast.LENGTH_LONG).show();
                });
    }

    private void openEditGym() {
        if (currentGym == null || currentGym.getId() == null) {
            startActivity(new Intent(this, AddGymActivity.class));
            return;
        }
        Intent i = new Intent(this, AddGymActivity.class);
        i.putExtra(AddGymActivity.EXTRA_GYM_ID, currentGym.getId());
        startActivity(i);
    }

    private void openVerification() {
        if (currentGym == null || currentGym.getId() == null) return;
        startActivity(VerificationActivity.intent(
                this,
                currentGym.getId(),
                currentGym.isVerified(),
                currentGym.getBusinessPermitUrl()));
    }

    private void openEditFees() {
        if (currentGym == null || currentGym.getId() == null) return;
        Intent i = new Intent(this, EditFeesActivity.class);
        i.putExtra(EditFeesActivity.EXTRA_GYM_ID, currentGym.getId());
        i.putExtra(EditFeesActivity.EXTRA_DAILY, currentGym.getDailyFee());
        i.putExtra(EditFeesActivity.EXTRA_MONTHLY, currentGym.getMonthlyFee());
        i.putExtra(EditFeesActivity.EXTRA_ANNUAL, currentGym.getAnnualFee());
        startActivity(i);
    }

    private void goBackToUserView() {
        if (isTaskRoot()) {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        }
        finish();
    }
}
