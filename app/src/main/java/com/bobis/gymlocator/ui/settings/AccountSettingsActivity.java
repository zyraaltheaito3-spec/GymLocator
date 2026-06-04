package com.bobis.gymlocator.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.model.UserProfile;
import com.bobis.gymlocator.data.remote.FirestoreService;
import com.bobis.gymlocator.ui.main.MainActivity;
import com.bobis.gymlocator.ui.owner.OwnerDashboardActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

public class AccountSettingsActivity extends AppCompatActivity {

    private TextInputEditText nameInput;
    private MaterialButton saveBtn, switchRoleBtn;
    private TextView roleChip;

    private String currentRole = UserProfile.ROLE_USER;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account_settings);

        Toolbar tb = findViewById(R.id.accountToolbar);
        tb.setNavigationOnClickListener(v -> finish());

        nameInput = findViewById(R.id.nameInput);
        saveBtn = findViewById(R.id.saveNameButton);
        switchRoleBtn = findViewById(R.id.switchRoleButton);
        roleChip = findViewById(R.id.currentRoleChip);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { finish(); return; }

        nameInput.setText(user.getDisplayName());
        loadProfile(user.getUid());

        saveBtn.setOnClickListener(v -> saveName(user));
        switchRoleBtn.setOnClickListener(v -> switchRole(user.getUid()));

        findViewById(R.id.deleteAllGymsButton).setOnClickListener(v ->
                confirmDeleteAllGyms(user.getUid()));
    }

    private void confirmDeleteAllGyms(String uid) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete all your gyms?")
                .setMessage("This permanently removes every gym tied to your account, including the seeded demos. There is no undo.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete all", (d, w) -> deleteAllGyms(uid))
                .show();
    }

    private void deleteAllGyms(String uid) {
        FirestoreService.get().gyms()
                .whereEqualTo("ownerId", uid)
                .get()
                .addOnSuccessListener(snap -> {
                    if (snap == null || snap.isEmpty()) {
                        Toast.makeText(this, "No gyms to delete.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    WriteBatch batch = FirestoreService.get().db().batch();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        batch.delete(d.getReference());
                    }
                    batch.commit()
                            .addOnSuccessListener(x ->
                                    Toast.makeText(this,
                                            "Deleted " + snap.size()
                                                    + (snap.size() == 1 ? " gym." : " gyms."),
                                            Toast.LENGTH_LONG).show())
                            .addOnFailureListener(e ->
                                    Toast.makeText(this,
                                            "Delete failed: " + e.getMessage(),
                                            Toast.LENGTH_LONG).show());
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Lookup failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    private void loadProfile(String uid) {
        FirestoreService.get().user(uid).get()
                .addOnSuccessListener(snap -> {
                    if (snap == null || !snap.exists()) {
                        renderRole(UserProfile.ROLE_USER);
                        return;
                    }
                    String role = snap.getString("role");
                    renderRole(role == null ? UserProfile.ROLE_USER : role);
                    String n = snap.getString("displayName");
                    if (n != null && !n.isEmpty() && TextUtils.isEmpty(nameInput.getText())) {
                        nameInput.setText(n);
                    }
                });
    }

    private void renderRole(String role) {
        currentRole = role;
        boolean isOwner = UserProfile.ROLE_OWNER.equalsIgnoreCase(role);
        roleChip.setText(isOwner ? getString(R.string.role_owner) : getString(R.string.role_user));
        switchRoleBtn.setText(isOwner
                ? R.string.switch_to_user
                : R.string.switch_to_owner);
    }

    private void saveName(FirebaseUser user) {
        String newName = String.valueOf(nameInput.getText()).trim();
        if (newName.isEmpty()) {
            Toast.makeText(this, "Enter a name", Toast.LENGTH_SHORT).show();
            return;
        }
        saveBtn.setEnabled(false);
        saveBtn.setText("Saving…");

        user.updateProfile(new UserProfileChangeRequest.Builder()
                        .setDisplayName(newName).build())
                .addOnCompleteListener(t -> {
                    FirestoreService.get().user(user.getUid())
                            .update("displayName", newName)
                            .addOnSuccessListener(x -> {
                                Toast.makeText(this, "Name updated", Toast.LENGTH_SHORT).show();
                                saveBtn.setEnabled(true);
                                saveBtn.setText(R.string.save);
                            })
                            .addOnFailureListener(e -> {
                                saveBtn.setEnabled(true);
                                saveBtn.setText(R.string.save);
                                Toast.makeText(this, "Save failed: " + e.getMessage(),
                                        Toast.LENGTH_LONG).show();
                            });
                });
    }

    private void switchRole(String uid) {
        String next = UserProfile.ROLE_OWNER.equalsIgnoreCase(currentRole)
                ? UserProfile.ROLE_USER
                : UserProfile.ROLE_OWNER;
        switchRoleBtn.setEnabled(false);
        switchRoleBtn.setText("Switching…");
        FirestoreService.get().user(uid).update("role", next)
                .addOnSuccessListener(x -> {
                    renderRole(next);
                    switchRoleBtn.setEnabled(true);
                    Intent i = UserProfile.ROLE_OWNER.equals(next)
                            ? new Intent(this, OwnerDashboardActivity.class)
                            : new Intent(this, MainActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                    finish();
                })
                .addOnFailureListener(e -> {
                    switchRoleBtn.setEnabled(true);
                    renderRole(currentRole);
                    Toast.makeText(this, "Switch failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
}
