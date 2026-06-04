package com.bobis.gymlocator.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.bobis.gymlocator.data.model.Gym;
import com.bobis.gymlocator.data.model.Review;
import com.bobis.gymlocator.data.repository.GymRepository;
import com.bobis.gymlocator.data.repository.UserRepository;

import java.util.List;

public class GymDetailViewModel extends ViewModel {

    private final GymRepository gymRepo = GymRepository.get();
    private final UserRepository userRepo = UserRepository.get();

    private final MutableLiveData<String> currentGymId = new MutableLiveData<>(null);
    private LiveData<Gym> gym;
    private LiveData<List<Review>> reviews;

    public void setGymId(String gymId) {
        currentGymId.setValue(gymId);
        gym = gymRepo.observeGym(gymId);
        reviews = gymRepo.observeReviews(gymId, 3);
        gymRepo.incrementCounter(gymId, "profileViews");
    }

    public LiveData<Gym> getGym() { return gym; }
    public LiveData<List<Review>> getReviews() { return reviews; }

    public void onDirectionClick() {
        String id = currentGymId.getValue();
        if (id != null) gymRepo.incrementCounter(id, "directionClicks");
    }

    public void toggleFavorite(String uid, boolean currentlyFavorite) {
        String id = currentGymId.getValue();
        if (id == null) return;
        if (currentlyFavorite) {
            userRepo.removeFavorite(uid, id);
            gymRepo.incrementCounter(id, "saves");
        } else {
            userRepo.addFavorite(uid, id);
            gymRepo.incrementCounter(id, "saves");
        }
    }
}
