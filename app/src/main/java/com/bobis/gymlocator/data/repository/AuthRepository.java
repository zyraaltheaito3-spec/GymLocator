package com.bobis.gymlocator.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bobis.gymlocator.data.model.UserProfile;
import com.bobis.gymlocator.data.remote.FirestoreService;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class AuthRepository {

    private static volatile AuthRepository instance;

    private final FirebaseAuth auth;
    private final FirestoreService fs;

    private AuthRepository() {
        this.auth = FirebaseAuth.getInstance();
        this.fs = FirestoreService.get();
    }

    public static AuthRepository get() {
        if (instance == null) {
            synchronized (AuthRepository.class) {
                if (instance == null) instance = new AuthRepository();
            }
        }
        return instance;
    }

    @Nullable
    public FirebaseUser currentUser() {
        return auth.getCurrentUser();
    }

    public boolean isSignedIn() {
        return auth.getCurrentUser() != null;
    }

    public Task<AuthResult> signIn(@NonNull String email, @NonNull String password) {
        return auth.signInWithEmailAndPassword(email, password);
    }

    public Task<AuthResult> register(@NonNull String email,
                                     @NonNull String password,
                                     @NonNull String displayName,
                                     @NonNull String role) {
        return auth.createUserWithEmailAndPassword(email, password)
                .continueWithTask(t -> {
                    if (!t.isSuccessful() || t.getResult() == null || t.getResult().getUser() == null) {
                        return Tasks.forException(t.getException() != null
                                ? t.getException()
                                : new IllegalStateException("Registration failed"));
                    }
                    FirebaseUser u = t.getResult().getUser();
                    return writeProfile(u.getUid(), displayName, email, role)
                            .continueWith(x -> t.getResult());
                });
    }

    public Task<Void> signInWithGoogle(@NonNull String idToken,
                                       @NonNull String fallbackRole) {
        AuthCredential cred = GoogleAuthProvider.getCredential(idToken, null);
        return auth.signInWithCredential(cred).continueWithTask(t -> {
            if (!t.isSuccessful() || t.getResult() == null || t.getResult().getUser() == null) {
                return Tasks.forException(t.getException() != null
                        ? t.getException()
                        : new IllegalStateException("Google sign-in failed"));
            }
            FirebaseUser u = t.getResult().getUser();
            return ensureProfile(u.getUid(),
                    u.getDisplayName() != null ? u.getDisplayName() : "User",
                    u.getEmail() != null ? u.getEmail() : "",
                    fallbackRole);
        });
    }

    public Task<Void> writeProfile(String uid, String displayName, String email, String role) {
        UserProfile p = new UserProfile(uid, displayName, email, role);
        return fs.user(uid).set(p);
    }

    private Task<Void> ensureProfile(String uid, String displayName, String email, String role) {
        return fs.user(uid).get().continueWithTask(t -> {
            if (t.isSuccessful() && t.getResult() != null && t.getResult().exists()) {
                return Tasks.forResult(null);
            }
            Map<String, Object> data = new HashMap<>();
            data.put("displayName", displayName);
            data.put("email", email);
            data.put("role", role);
            return fs.user(uid).set(data, SetOptions.merge());
        });
    }

    public void signOut() {
        auth.signOut();
        UserRepository.get().clearAll();
    }
}
