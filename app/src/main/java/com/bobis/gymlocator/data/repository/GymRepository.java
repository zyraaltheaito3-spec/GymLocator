package com.bobis.gymlocator.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.bobis.gymlocator.data.model.Gym;
import com.bobis.gymlocator.data.model.Review;
import com.bobis.gymlocator.data.remote.FirestoreService;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class GymRepository {

    private static volatile GymRepository instance;
    private final FirestoreService fs;

    private ListenerRegistration allReg;
    private ListenerRegistration detailReg;

    private GymRepository() {
        this.fs = FirestoreService.get();
    }

    public static GymRepository get() {
        if (instance == null) {
            synchronized (GymRepository.class) {
                if (instance == null) instance = new GymRepository();
            }
        }
        return instance;
    }

    public LiveData<List<Gym>> observeAll() {
        MutableLiveData<List<Gym>> live = new MutableLiveData<>(new ArrayList<>());
        if (allReg != null) allReg.remove();
        allReg = fs.gyms()
                .orderBy("name", Query.Direction.ASCENDING)
                .addSnapshotListener((snap, err) -> {
                    if (err != null || snap == null) {
                        live.postValue(new ArrayList<>());
                        return;
                    }
                    List<Gym> list = new ArrayList<>();
                    snap.forEach(d -> {
                        Gym g = d.toObject(Gym.class);
                        if (g == null) return;
                        if (!g.isVerified()) return;
                        g.setId(d.getId());
                        list.add(g);
                    });
                    live.postValue(list);
                });
        return live;
    }

    public LiveData<Gym> observeGym(@NonNull String gymId) {
        MutableLiveData<Gym> live = new MutableLiveData<>();
        if (detailReg != null) detailReg.remove();
        detailReg = fs.gym(gymId).addSnapshotListener((snap, err) -> {
            if (err != null || snap == null || !snap.exists()) {
                live.postValue(null);
                return;
            }
            Gym g = snap.toObject(Gym.class);
            if (g != null) g.setId(snap.getId());
            live.postValue(g);
        });
        return live;
    }

    public LiveData<Gym> observeMyGym(@NonNull String ownerId) {
        MutableLiveData<Gym> live = new MutableLiveData<>();
        fs.gyms().whereEqualTo("ownerId", ownerId).limit(10)
                .addSnapshotListener((snap, err) -> {
                    if (err != null || snap == null || snap.isEmpty()) {
                        live.postValue(null);
                        return;
                    }
                    Gym chosen = null;
                    for (com.google.firebase.firestore.DocumentSnapshot d : snap.getDocuments()) {
                        Gym g = d.toObject(Gym.class);
                        if (g == null) continue;
                        if (g.isSample()) continue;
                        g.setId(d.getId());
                        chosen = g;
                        break;
                    }
                    live.postValue(chosen);
                });
        return live;
    }

    public Task<com.google.firebase.firestore.DocumentSnapshot> fetchGymOnce(@NonNull String gymId) {
        return fs.gym(gymId).get();
    }

    public Task<DocumentReference> addGym(@NonNull Gym g) {
        return fs.gyms().add(g);
    }

    public Task<Void> updateGym(@NonNull String gymId, @NonNull java.util.Map<String, Object> updates) {
        return fs.gym(gymId).update(updates);
    }

    public Task<Void> updateFees(@NonNull String gymId,
                                 double daily, double monthly, double annual) {
        java.util.Map<String, Object> u = new java.util.HashMap<>();
        u.put("dailyFee", daily);
        u.put("monthlyFee", monthly);
        u.put("annualFee", annual);
        u.put("feesLastUpdated", FieldValue.serverTimestamp());
        return fs.gym(gymId).update(u);
    }

    public Task<Void> incrementCounter(@NonNull String gymId, @NonNull String field) {
        return fs.gym(gymId).update(field, FieldValue.increment(1));
    }

    public LiveData<List<Review>> observeReviews(@NonNull String gymId, int limit) {
        MutableLiveData<List<Review>> live = new MutableLiveData<>(new ArrayList<>());
        fs.reviews()
                .whereEqualTo("gymId", gymId)
                .addSnapshotListener((snap, err) -> {
                    if (err != null || snap == null) {
                        android.util.Log.w("GymRepository",
                                "observeReviews failed", err);
                        live.postValue(new ArrayList<>());
                        return;
                    }
                    final List<Review> collected = new ArrayList<>();
                    snap.forEach(d -> {
                        Review r = d.toObject(Review.class);
                        if (r != null) {
                            r.setId(d.getId());
                            collected.add(r);
                        }
                    });
                    collected.sort((a, b) -> {
                        java.util.Date ad = a.getCreatedAt();
                        java.util.Date bd = b.getCreatedAt();
                        long at = ad == null ? 0L : ad.getTime();
                        long bt = bd == null ? 0L : bd.getTime();
                        return Long.compare(bt, at);
                    });
                    List<Review> out = (limit > 0 && collected.size() > limit)
                            ? new ArrayList<>(collected.subList(0, limit))
                            : collected;
                    live.postValue(out);
                });
        return live;
    }

    public Task<DocumentReference> addReview(@NonNull Review r) {
        return fs.reviews().add(r);
    }
    public Task<Void> submitReview(@NonNull String gymId,
                                   @NonNull String userId,
                                   @NonNull String userName,
                                   double rating,
                                   @NonNull String comment) {
        com.google.firebase.firestore.DocumentReference gymRef = fs.gym(gymId);
        com.google.firebase.firestore.DocumentReference reviewRef = fs.reviews().document();

        java.util.Map<String, Object> reviewData = new java.util.HashMap<>();
        reviewData.put("gymId", gymId);
        reviewData.put("userId", userId);
        reviewData.put("userName", userName);
        reviewData.put("rating", rating);
        reviewData.put("comment", comment);
        reviewData.put("createdAt", FieldValue.serverTimestamp());

        return fs.db().runTransaction(txn -> {
            com.google.firebase.firestore.DocumentSnapshot gymSnap = txn.get(gymRef);
            double currentAvg = 0.0;
            long currentCount = 0L;
            Double r = gymSnap.getDouble("rating");
            Long c = gymSnap.getLong("reviewCount");
            if (r != null) currentAvg = r;
            if (c != null) currentCount = c;
            double newAverage =
                    (currentAvg * currentCount + rating) / (currentCount + 1);
            long newCount = currentCount + 1;

            txn.set(reviewRef, reviewData);
            txn.update(gymRef,
                    "rating", newAverage,
                    "reviewCount", newCount);
            return null;
        });
    }
}
