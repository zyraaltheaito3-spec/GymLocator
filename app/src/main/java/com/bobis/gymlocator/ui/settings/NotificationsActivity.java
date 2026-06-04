package com.bobis.gymlocator.ui.settings;

import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.bobis.gymlocator.R;
import com.google.android.material.materialswitch.MaterialSwitch;

public class NotificationsActivity extends AppCompatActivity {

    private static final String PREFS = "gymlocator_notifications";
    private static final String K_NEW_GYMS = "new_gyms";
    private static final String K_PROMOS = "promos";
    private static final String K_FEES = "fees";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        Toolbar tb = findViewById(R.id.notifToolbar);
        tb.setNavigationOnClickListener(v -> finish());

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        bind(prefs, K_NEW_GYMS, R.id.switchNewGyms, true);
        bind(prefs, K_PROMOS, R.id.switchPromos, true);
        bind(prefs, K_FEES, R.id.switchFees, false);
    }

    private void bind(SharedPreferences prefs, String key, int viewId, boolean def) {
        MaterialSwitch sw = findViewById(viewId);
        sw.setChecked(prefs.getBoolean(key, def));
        sw.setOnCheckedChangeListener((b, checked) ->
                prefs.edit().putBoolean(key, checked).apply());
    }
}
