package com.bobis.gymlocator.ui.auth;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;

public final class GoogleSignInHelper {

    private final Activity activity;
    private final String webClientId;

    public GoogleSignInHelper(@NonNull Activity activity) {
        this.activity = activity;
        this.webClientId = resolveWebClientId(activity);
    }

    public boolean isConfigured() {
        return webClientId != null && !webClientId.isEmpty();
    }

    @Nullable
    public Intent buildSignInIntent() {
        if (!isConfigured()) return null;
        GoogleSignInOptions opts = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId)
                .requestEmail()
                .build();
        GoogleSignInClient client = GoogleSignIn.getClient(activity, opts);
        client.signOut();
        return client.getSignInIntent();
    }

    @Nullable
    public String extractIdTokenFromResult(@NonNull Intent data) throws ApiException {
        Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
        GoogleSignInAccount acct = task.getResult(ApiException.class);
        return acct == null ? null : acct.getIdToken();
    }

    @Nullable
    private static String resolveWebClientId(@NonNull Context ctx) {
        int id = ctx.getResources().getIdentifier(
                "default_web_client_id", "string", ctx.getPackageName());
        if (id == 0) return null;
        String s = ctx.getString(id);
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }
}
