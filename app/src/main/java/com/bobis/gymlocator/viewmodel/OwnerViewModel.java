package com.bobis.gymlocator.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.bobis.gymlocator.data.model.Gym;
import com.bobis.gymlocator.data.repository.GymRepository;
import com.bobis.gymlocator.data.repository.UserRepository;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;

import java.util.HashMap;
import java.util.Map;

public class OwnerViewModel extends ViewModel {

    private final GymRepository gymRepo = GymRepository.get();
    private final UserRepository userRepo = UserRepository.get();
    private final MutableLiveData<String> ownerId = new MutableLiveData<>();
    private LiveData<Gym> myGym;

    public void setOwnerId(@NonNull String uid) {
        ownerId.setValue(uid);
        myGym = gymRepo.observeMyGym(uid);
    }

    public LiveData<Gym> getMyGym() { return myGym; }

    public Task<DocumentReference> addGym(@NonNull Gym g) {
        return gymRepo.addGym(g);
    }

    public void linkGymToOwner(@NonNull String uid, @NonNull String gymId) {
        userRepo.setMyGymId(uid, gymId);
    }

    public Task<Void> updateFees(@NonNull String gymId, double daily, double monthly, double annual) {
        return gymRepo.updateFees(gymId, daily, monthly, annual);
    }

    public Task<Void> togglePromo(@NonNull String gymId, boolean active, String text) {
        Map<String, Object> u = new HashMap<>();
        u.put("promoActive", active);
        u.put("promoText", text == null ? "" : text);
        return gymRepo.updateGym(gymId, u);
    }
}
