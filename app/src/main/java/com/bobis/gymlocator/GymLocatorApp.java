package com.bobis.gymlocator;

import android.app.Application;
import android.preference.PreferenceManager;

import org.osmdroid.config.Configuration;

public class GymLocatorApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        Configuration.getInstance()
                .load(this, PreferenceManager.getDefaultSharedPreferences(this));
        Configuration.getInstance().setUserAgentValue(getPackageName());
    }
}
