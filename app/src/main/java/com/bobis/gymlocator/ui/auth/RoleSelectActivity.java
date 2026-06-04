package com.bobis.gymlocator.ui.auth;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.model.UserProfile;

public class RoleSelectActivity extends AppCompatActivity {

    public static final String EXTRA_ROLE = "role";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_role_select);

        findViewById(R.id.cardUser).setOnClickListener(v -> launchLogin(UserProfile.ROLE_USER));
        findViewById(R.id.cardOwner).setOnClickListener(v -> launchLogin(UserProfile.ROLE_OWNER));
    }

    private void launchLogin(String role) {
        Intent i = new Intent(this, LoginActivity.class);
        i.putExtra(EXTRA_ROLE, role);
        startActivity(i);
    }
}
