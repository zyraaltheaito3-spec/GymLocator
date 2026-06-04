package com.bobis.gymlocator.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.model.UserProfile;
import com.bobis.gymlocator.ui.NavGate;
import com.bobis.gymlocator.viewmodel.AuthViewModel;
import com.google.android.gms.common.api.ApiException;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class RegisterActivity extends AppCompatActivity {

    private AuthViewModel vm;
    private GoogleSignInHelper google;

    private TextInputLayout nameLayout, emailLayout, passwordLayout;
    private TextInputEditText nameInput, emailInput, passwordInput;
    private MaterialButton registerButton, googleButton;
    private TextView roleBadge;
    private String role = UserProfile.ROLE_USER;

    private final ActivityResultLauncher<Intent> googleLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getData() == null) return;
                try {
                    String idToken = google.extractIdTokenFromResult(result.getData());
                    if (idToken == null) {
                        toast("Could not get Google credentials.");
                        return;
                    }
                    vm.signInWithGoogle(idToken);
                } catch (ApiException e) {
                    toast("Google sign-in failed: " + e.getStatusCode());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        vm = new ViewModelProvider(this).get(AuthViewModel.class);
        google = new GoogleSignInHelper(this);

        role = getIntent().getStringExtra(RoleSelectActivity.EXTRA_ROLE);
        if (role == null) role = UserProfile.ROLE_USER;
        vm.setPendingRole(role);

        nameLayout = findViewById(R.id.nameLayout);
        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        nameInput = findViewById(R.id.nameInput);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        registerButton = findViewById(R.id.registerButton);
        googleButton = findViewById(R.id.googleButton);
        roleBadge = findViewById(R.id.roleBadge);
        roleBadge.setText(role);

        registerButton.setOnClickListener(v -> attemptRegister());
        googleButton.setOnClickListener(v -> attemptGoogle());
        findViewById(R.id.switchToLogin).setOnClickListener(v -> {
            Intent i = new Intent(this, LoginActivity.class);
            i.putExtra(RoleSelectActivity.EXTRA_ROLE, role);
            startActivity(i);
            finish();
        });

        vm.getResult().observe(this, r -> {
            boolean loading = r.state == AuthViewModel.State.LOADING;
            registerButton.setEnabled(!loading);
            googleButton.setEnabled(!loading);
            registerButton.setText(loading ? "Creating account…" : getString(R.string.register));
            if (r.state == AuthViewModel.State.ERROR) toast(r.message);
            if (r.state == AuthViewModel.State.SUCCESS) gotoNext();
        });
    }

    private void attemptRegister() {
        String name = String.valueOf(nameInput.getText()).trim();
        String email = String.valueOf(emailInput.getText()).trim();
        String pw = String.valueOf(passwordInput.getText());
        nameLayout.setError(null);
        emailLayout.setError(null);
        passwordLayout.setError(null);
        if (TextUtils.isEmpty(name)) {
            nameLayout.setError("Enter your name");
            return;
        }
        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError("Enter a valid email");
            return;
        }
        if (TextUtils.isEmpty(pw) || pw.length() < 6) {
            passwordLayout.setError("Min 6 characters");
            return;
        }
        vm.register(name, email, pw, role);
    }

    private void attemptGoogle() {
        if (!google.isConfigured()) {
            toast("Google sign-in not configured yet. Add SHA-1 in Firebase Console, then re-download google-services.json.");
            return;
        }
        Intent i = google.buildSignInIntent();
        if (i != null) googleLauncher.launch(i);
    }

    private void gotoNext() {
        NavGate.resolveNext(this, intent -> {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void toast(String msg) {
        if (msg == null) return;
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
