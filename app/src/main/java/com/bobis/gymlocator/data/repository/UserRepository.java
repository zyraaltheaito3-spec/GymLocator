package com.bobis.gymlocator.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.bobis.gymlocator.data.model.UserProfile;
import com.bobis.gymlocator.data.remote.FirestoreService;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashMap;
import java.util.Map;

public class UserRepository {

    private static volatile UserRepository instance;
    private final FirestoreService fs;

    private final Map<String, MutableLiveData<UserProfile>> profiles = new HashMap<>();
    private final Map<String, ListenerRegistration> regs = new HashMap<>();

    private UserRepository() {
        this.fs = FirestoreService.get();
    }

    public static UserRepository get() {
        if (instance == null) {
            synchronized (UserRepository.class) {
                if (instance == null) instance = new UserRepository();
            }
        }
        return instance;
    }

    public LiveData<UserProfile> observeProfile(@NonNull String uid) {
        MutableLiveData<UserProfile> existing = profiles.get(uid);
        if (existing != null) return existing;

        MutableLiveData<UserProfile> live = new MutableLiveData<>();
        ListenerRegistration reg = fs.user(uid).addSnapshotListener((snap, err) -> {
            if (err != null || snap == null || !snap.exists()) {
                live.postValue(null);
                return;
            }
            UserProfile p = snap.toObject(UserProfile.class);
            if (p != null) p.setUid(snap.getId());
            live.postValue(p);
        });
        profiles.put(uid, live);
        regs.put(uid, reg);
        return live;
    }

    public Task<Void> addFavorite(@NonNull String uid, @NonNull String gymId) {
        return fs.user(uid).update("favorites", FieldValue.arrayUnion(gymId));
    }

    public Task<Void> removeFavorite(@NonNull String uid, @NonNull String gymId) {
        return fs.user(uid).update("favorites", FieldValue.arrayRemove(gymId));
    }

    public Task<Void> setMyGymId(@NonNull String uid, @NonNull String gymId) {
        return fs.user(uid).update("myGymId", gymId);
    }

    public void clearAll() {
        for (ListenerRegistration r : regs.values()) {
            try { r.remove(); } catch (Throwable ignored) {}
        }
        regs.clear();
        profiles.clear();
    }
}
