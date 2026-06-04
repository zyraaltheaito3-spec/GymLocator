package com.bobis.gymlocator.notification;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.bobis.gymlocator.data.model.Gym;
import com.bobis.gymlocator.data.remote.FirestoreService;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
public class GymCheckWorker extends Worker {

    public GymCheckWorker(@NonNull Context ctx, @NonNull WorkerParameters params) {
        super(ctx, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        if (!NotificationPrefs.anyEnabled(ctx)) return Result.success();

        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return Result.success();

        try {
            FirestoreService fs = FirestoreService.get();

            DocumentSnapshot userSnap = Tasks.await(fs.user(uid).get());
            if (userSnap == null || !userSnap.exists()) return Result.success();

            Date lastNotified = userSnap.getDate("lastNotifiedAt");
            long sinceMs = lastNotified == null
                    ? System.currentTimeMillis() - 24L * 60 * 60 * 1000
                    : lastNotified.getTime();
            List<String> favorites = stringListOf(userSnap.get("favorites"));

            QuerySnapshot allGyms = Tasks.await(fs.gyms().get());
            if (allGyms == null) return Result.success();

            int newGymCount = 0;
            int feesChangedCount = 0;
            List<String> activeFavoritePromos = new ArrayList<>();

            for (DocumentSnapshot d : allGyms.getDocuments()) {
                Gym g = d.toObject(Gym.class);
                if (g == null) continue;
                String id = d.getId();
                g.setId(id);
                if (g.isSample()) continue;

                Date created = g.getCreatedAt();
                if (created != null && created.getTime() > sinceMs
                        && NotificationPrefs.newGymsEnabled(ctx)) {
                    newGymCount++;
                }

                Date feesAt = g.getFeesLastUpdated();
                if (feesAt != null && feesAt.getTime() > sinceMs
                        && NotificationPrefs.feesEnabled(ctx)) {
                    feesChangedCount++;
                }

                if (NotificationPrefs.promosEnabled(ctx)
                        && g.isPromoActive()
                        && favorites != null && favorites.contains(id)) {
                    String name = g.getName() != null ? g.getName() : "A favorite gym";
                    String text = g.getPromoText() != null && !g.getPromoText().isEmpty()
                            ? g.getPromoText() : "Has an active promo";
                    activeFavoritePromos.add(name + ": " + text);
                }
            }

            if (newGymCount > 0) {
                NotificationHelper.show(ctx, 1001,
                        newGymCount + (newGymCount == 1 ? " new gym" : " new gyms") + " near you",
                        "Open Gym Locator to see what's new in Calaca.");
            }
            if (feesChangedCount > 0) {
                NotificationHelper.show(ctx, 1002,
                        "Fees updated at " + feesChangedCount
                                + (feesChangedCount == 1 ? " gym" : " gyms"),
                        "Open Gym Locator to check the new prices.");
            }
            if (!activeFavoritePromos.isEmpty()) {
                String body = String.join("\n", activeFavoritePromos);
                NotificationHelper.show(ctx, 1003,
                        "Promos from your favorites",
                        body);
            }

            Map<String, Object> updates = new HashMap<>();
            updates.put("lastNotifiedAt", new Date());
            Tasks.await(fs.user(uid).update(updates));
            return Result.success();
        } catch (ExecutionException | InterruptedException e) {
            return Result.retry();
        } catch (Throwable t) {
            return Result.success();
        }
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
}
