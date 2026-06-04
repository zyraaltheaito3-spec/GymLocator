package com.bobis.gymlocator.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.bobis.gymlocator.data.model.Gym;
import com.bobis.gymlocator.data.repository.GymRepository;
import com.bobis.gymlocator.util.DistanceCalculator;

import java.util.ArrayList;
import java.util.List;

public class MapViewModel extends ViewModel {

    public static class Filter {
        public double dailyMin = 50;
        public double dailyMax = 500;
        public double radiusKm = 100;
        public List<String> amenities = new ArrayList<>();
        public String query = "";
    }

    public static final double RADIUS_UNLIMITED = 100.0;

    private final GymRepository repo = GymRepository.get();
    private final MutableLiveData<Filter> filter = new MutableLiveData<>(new Filter());
    private final MutableLiveData<double[]> userLatLng = new MutableLiveData<>(null);
    private final MediatorLiveData<List<Gym>> visibleGyms = new MediatorLiveData<>();
    private final MutableLiveData<Gym> selectedGym = new MutableLiveData<>(null);

    private List<Gym> allGyms = new ArrayList<>();

    public MapViewModel() {
        LiveData<List<Gym>> source = repo.observeAll();
        visibleGyms.addSource(source, list -> {
            allGyms = list != null ? list : new ArrayList<>();
            recompute();
        });
        visibleGyms.addSource(filter, f -> recompute());
        visibleGyms.addSource(userLatLng, u -> recompute());
    }

    public LiveData<List<Gym>> getVisibleGyms() { return visibleGyms; }
    public LiveData<Filter> getFilter() { return filter; }
    public LiveData<double[]> getUserLatLng() { return userLatLng; }
    public LiveData<Gym> getSelectedGym() { return selectedGym; }

    public void setUserLocation(double lat, double lng) {
        userLatLng.postValue(new double[]{lat, lng});
    }

    public void setQuery(String q) {
        Filter f = filter.getValue() == null ? new Filter() : filter.getValue();
        f.query = q == null ? "" : q.trim().toLowerCase();
        filter.postValue(f);
    }

    public void setFilter(Filter f) {
        filter.postValue(f != null ? f : new Filter());
    }

    public void selectGym(Gym g) {
        selectedGym.postValue(g);
    }

    private void recompute() {
        Filter f = filter.getValue();
        double[] u = userLatLng.getValue();
        if (f == null) f = new Filter();
        List<Gym> out = new ArrayList<>();
        for (Gym g : allGyms) {
            if (g == null || g.getGeo() == null) continue;
            if (g.getDailyFee() > 0 && (g.getDailyFee() < f.dailyMin || g.getDailyFee() > f.dailyMax)) continue;
            if (!f.amenities.isEmpty()
                    && (g.getAmenities() == null || !g.getAmenities().containsAll(f.amenities))) continue;
            if (!f.query.isEmpty()) {
                String hay = ((g.getName() != null ? g.getName() : "") + " "
                        + (g.getAddress() != null ? g.getAddress() : "")).toLowerCase();
                if (!hay.contains(f.query)) continue;
            }
            if (u != null && f.radiusKm < RADIUS_UNLIMITED) {
                double km = DistanceCalculator.haversineKm(u[0], u[1], g.getLatitude(), g.getLongitude());
                if (km > f.radiusKm) continue;
            }
            out.add(g);
        }
        visibleGyms.postValue(out);
    }
}
