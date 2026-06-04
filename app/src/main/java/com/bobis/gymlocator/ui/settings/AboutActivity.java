package com.bobis.gymlocator.ui.settings;

import android.content.pm.PackageInfo;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.bobis.gymlocator.R;

public class AboutActivity extends AppCompatActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        Toolbar tb = findViewById(R.id.aboutToolbar);
        tb.setNavigationOnClickListener(v -> finish());

        TextView version = findViewById(R.id.aboutVersion);
        String label = "v?";
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            label = "v" + info.versionName;
        } catch (Throwable ignored) {}
        version.setText(getString(R.string.version_label) + " " + label);
    }
}
