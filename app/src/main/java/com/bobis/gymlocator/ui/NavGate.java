package com.bobis.gymlocator.ui;

import android.content.Context;
import android.content.Intent;

import com.bobis.gymlocator.data.model.UserProfile;
import com.bobis.gymlocator.data.remote.FirestoreService;
import com.bobis.gymlocator.ui.auth.RoleSelectActivity;
import com.bobis.gymlocator.ui.main.MainActivity;
import com.bobis.gymlocator.ui.owner.OwnerDashboardActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public final class NavGate {

    public interface Callback {
        void onResolved(Intent intent);
    }

    public static void resolveNext(Context context, Callback cb) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            cb.onResolved(new Intent(context, RoleSelectActivity.class));
            return;
        }
        FirestoreService.get().user(user.getUid()).get()
                .addOnSuccessListener(snap -> {
                    String role = UserProfile.ROLE_USER;
                    if (snap != null && snap.exists()) {
                        String r = snap.getString("role");
                        if (r != null) role = r;
                    }
                    Intent next;
                    if (UserProfile.ROLE_OWNER.equalsIgnoreCase(role)) {
                        next = new Intent(context, OwnerDashboardActivity.class);
                    } else {
                        next = new Intent(context, MainActivity.class);
                    }
                    cb.onResolved(next);
                })
                .addOnFailureListener(e ->
                        cb.onResolved(new Intent(context, MainActivity.class)));
    }

    private NavGate() {}
}
