package com.bobis.gymlocator.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.model.UserProfile;
import com.bobis.gymlocator.data.remote.FirestoreService;
import com.bobis.gymlocator.data.repository.AuthRepository;
import com.bobis.gymlocator.ui.owner.OwnerDashboardActivity;
import com.bobis.gymlocator.ui.settings.AboutActivity;
import com.bobis.gymlocator.ui.settings.AccountSettingsActivity;
import com.bobis.gymlocator.ui.settings.HelpActivity;
import com.bobis.gymlocator.ui.settings.NotificationsActivity;
import com.bobis.gymlocator.ui.splash.SplashActivity;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ProfileFragment extends Fragment {

    private TextView roleChip;
    private MaterialButton openOwnerButton;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView initials = view.findViewById(R.id.profileInitials);
        TextView name = view.findViewById(R.id.profileName);
        TextView email = view.findViewById(R.id.profileEmail);
        roleChip = view.findViewById(R.id.profileRoleChip);
        openOwnerButton = view.findViewById(R.id.openOwnerDashboardButton);

        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        String displayName = u != null && u.getDisplayName() != null ? u.getDisplayName() : "Guest";
        String emailStr = u != null && u.getEmail() != null ? u.getEmail() : "";

        name.setText(displayName);
        email.setText(emailStr);
        initials.setText(initialsOf(displayName));

        renderRole(UserProfile.ROLE_USER);

        if (u != null) loadRole(u.getUid());

        openOwnerButton.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), OwnerDashboardActivity.class)));

        wireRow(view, R.id.rowAccount, getString(R.string.settings_account),
                () -> startActivity(new Intent(requireContext(), AccountSettingsActivity.class)));
        wireRow(view, R.id.rowNotifications, getString(R.string.settings_notifications),
                () -> startActivity(new Intent(requireContext(), NotificationsActivity.class)));
        wireRow(view, R.id.rowHelp, getString(R.string.settings_help),
                () -> startActivity(new Intent(requireContext(), HelpActivity.class)));
        wireRow(view, R.id.rowAbout, getString(R.string.settings_about),
                () -> startActivity(new Intent(requireContext(), AboutActivity.class)));
        wireRow(view, R.id.rowSignOut, getString(R.string.settings_sign_out),
                this::signOut);
    }

    @Override
    public void onResume() {
        super.onResume();
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u != null) loadRole(u.getUid());
    }

    private void loadRole(String uid) {
        FirestoreService.get().user(uid).get()
                .addOnSuccessListener(snap -> {
                    String role = snap != null && snap.exists()
                            ? snap.getString("role") : null;
                    renderRole(role == null ? UserProfile.ROLE_USER : role);
                });
    }

    private void renderRole(String role) {
        boolean isOwner = UserProfile.ROLE_OWNER.equalsIgnoreCase(role);
        roleChip.setText(isOwner ? getString(R.string.role_owner) : getString(R.string.role_user));
        openOwnerButton.setVisibility(isOwner ? View.VISIBLE : View.GONE);
    }

    private void wireRow(View root, int id, String label, Runnable onClick) {
        View row = root.findViewById(id);
        TextView text = row.findViewById(R.id.settingsLabel);
        text.setText(label);
        if (id == R.id.rowSignOut) {
            text.setTextColor(getResources().getColor(R.color.error_red, null));
        }
        row.setOnClickListener(v -> onClick.run());
    }

    private void signOut() {
        AuthRepository.get().signOut();
        Intent i = new Intent(requireContext(), SplashActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        requireActivity().finish();
    }

    private String initialsOf(String fullName) {
        if (fullName == null || fullName.isEmpty()) return "GL";
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length && i < 2; i++) {
            if (!parts[i].isEmpty()) sb.append(Character.toUpperCase(parts[i].charAt(0)));
        }
        return sb.length() == 0 ? "GL" : sb.toString();
    }
}
