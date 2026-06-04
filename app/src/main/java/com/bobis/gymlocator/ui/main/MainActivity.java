package com.bobis.gymlocator.ui.main;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.model.Gym;
import com.bobis.gymlocator.data.remote.FirestoreService;
import com.bobis.gymlocator.notification.NotificationPrefs;
import com.bobis.gymlocator.notification.NotificationScheduler;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final String TAG_MAP = "map";
    private static final String TAG_LIST = "list";
    private static final String TAG_FAV = "fav";
    private static final String TAG_PROFILE = "profile";

    private BottomNavigationView bottomNav;

    private final androidx.activity.result.ActivityResultLauncher<String> notifPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                NotificationScheduler.schedule(this);
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_map) {
                show(TAG_MAP);
                return true;
            } else if (id == R.id.nav_list) {
                show(TAG_LIST);
                return true;
            } else if (id == R.id.nav_favorites) {
                show(TAG_FAV);
                return true;
            } else if (id == R.id.nav_profile) {
                show(TAG_PROFILE);
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_map);
        }

        String uid = FirebaseAuth.getInstance().getUid();
        if (uid != null) {
            checkForUpdatesAndBumpVisit(uid);
        }

        ensureNotificationPermissionThenSchedule();
    }

    private void ensureNotificationPermissionThenSchedule() {
        if (!NotificationPrefs.anyEnabled(this)) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                return;
            }
        }
        NotificationScheduler.schedule(this);
    }

    private void checkForUpdatesAndBumpVisit(@NonNull String uid) {
        FirestoreService fs = FirestoreService.get();
        fs.user(uid).get().addOnSuccessListener(userSnap -> {
            if (userSnap == null || !userSnap.exists()) return;
            Date lastVisited = userSnap.getDate("lastVisitedAt");
            List<String> favorites = stringListOf(userSnap.get("favorites"));
            long since = lastVisited == null ? 0L : lastVisited.getTime();

            fs.gyms().get().addOnSuccessListener(snap -> {
                if (snap == null) return;
                int newGyms = 0;
                int feesChanged = 0;
                List<String> favoritePromos = new ArrayList<>();

                for (DocumentSnapshot d : snap.getDocuments()) {
                    Gym g = d.toObject(Gym.class);
                    if (g == null || g.isSample()) continue;
                    String id = d.getId();
                    g.setId(id);

                    if (g.getCreatedAt() != null && g.getCreatedAt().getTime() > since) {
                        newGyms++;
                    }
                    if (g.getFeesLastUpdated() != null
                            && g.getFeesLastUpdated().getTime() > since) {
                        feesChanged++;
                    }
                    if (g.isPromoActive() && favorites.contains(id)) {
                        favoritePromos.add(g.getName() == null ? "Your gym" : g.getName());
                    }
                }

                List<String> bits = new ArrayList<>();
                if (NotificationPrefs.newGymsEnabled(this) && newGyms > 0) {
                    bits.add(newGyms + (newGyms == 1 ? " new gym" : " new gyms"));
                }
                if (NotificationPrefs.feesEnabled(this) && feesChanged > 0) {
                    bits.add("fees updated at " + feesChanged
                            + (feesChanged == 1 ? " gym" : " gyms"));
                }
                if (NotificationPrefs.promosEnabled(this) && !favoritePromos.isEmpty()) {
                    bits.add(favoritePromos.size() == 1
                            ? "promo at " + favoritePromos.get(0)
                            : favoritePromos.size() + " favorites have promos");
                }

                if (!bits.isEmpty() && lastVisited != null) {
                    String msg = "Since your last visit: " + String.join(" · ", bits);
                    showBanner(msg);
                }

                Map<String, Object> upd = new HashMap<>();
                upd.put("lastVisitedAt", new Date());
                fs.user(uid).update(upd);
            });
        });
    }

    private void showBanner(@NonNull String msg) {
        Snackbar bar = Snackbar.make(findViewById(R.id.main), msg, Snackbar.LENGTH_INDEFINITE);
        bar.setAction("Got it", v -> bar.dismiss());
        bar.setBackgroundTint(getColor(R.color.navy_primary));
        bar.setTextColor(getColor(R.color.surface_white));
        bar.setActionTextColor(getColor(R.color.light_blue_secondary));
        bar.setAnchorView(R.id.bottomNav);
        bar.show();
    }

    @SuppressWarnings("unchecked")
    private static List<String> stringListOf(Object raw) {
        if (raw instanceof List) {
            List<?> l = (List<?>) raw;
            List<String> out = new ArrayList<>();
            for (Object o : l) if (o instanceof String) out.add((String) o);
            return out;
        }
        return new ArrayList<>();
    }

    private static final String[] ALL_TAGS = {TAG_MAP, TAG_LIST, TAG_FAV, TAG_PROFILE};

    private void show(@NonNull String tag) {
        FragmentManager fm = getSupportFragmentManager();
        androidx.fragment.app.FragmentTransaction tx = fm.beginTransaction();

        for (String t : ALL_TAGS) {
            if (t.equals(tag)) continue;
            Fragment other = fm.findFragmentByTag(t);
            if (other != null && !other.isHidden()) tx.hide(other);
        }

        Fragment target = fm.findFragmentByTag(tag);
        if (target == null) {
            target = create(tag);
            tx.add(R.id.fragmentHost, target, tag);
        } else {
            tx.show(target);
        }

        tx.commitNowAllowingStateLoss();
    }

    @NonNull
    private Fragment create(@NonNull String tag) {
        switch (tag) {
            case TAG_LIST: return new ListFragment();
            case TAG_FAV: return new FavoritesFragment();
            case TAG_PROFILE: return new ProfileFragment();
            case TAG_MAP:
            default: return new MapFragment();
        }
    }
}
