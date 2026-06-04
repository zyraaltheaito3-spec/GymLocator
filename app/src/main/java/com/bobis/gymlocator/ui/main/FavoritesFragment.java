package com.bobis.gymlocator.ui.main;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.model.Gym;
import com.bobis.gymlocator.data.model.UserProfile;
import com.bobis.gymlocator.data.repository.UserRepository;
import com.bobis.gymlocator.ui.gym.GymDetailActivity;
import com.bobis.gymlocator.viewmodel.MapViewModel;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

public class FavoritesFragment extends Fragment {

    private MapViewModel vm;
    private GymCardAdapter adapter;
    private View emptyState;
    private RecyclerView recycler;
    private List<String> favoriteIds = new ArrayList<>();
    private List<Gym> allGyms = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_favorites, container, false);
        recycler = v.findViewById(R.id.favRecycler);
        emptyState = v.findViewById(R.id.favEmptyState);

        adapter = new GymCardAdapter(GymCardAdapter.Mode.VERTICAL,
                (gym, pos) -> {
                    if (gym.getId() != null) {
                        startActivity(GymDetailActivity.intent(requireContext(), gym.getId()));
                    }
                });
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        v.findViewById(R.id.browseButton).setOnClickListener(b -> {
            BottomNavigationView nav = requireActivity().findViewById(R.id.bottomNav);
            if (nav != null) nav.setSelectedItemId(R.id.nav_map);
        });

        return v;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        vm = new ViewModelProvider(requireActivity()).get(MapViewModel.class);

        vm.getVisibleGyms().observe(getViewLifecycleOwner(), gyms -> {
            allGyms = gyms != null ? gyms : new ArrayList<>();
            refresh();
        });

        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u != null) {
            UserRepository.get().observeProfile(u.getUid())
                    .observe(getViewLifecycleOwner(), p -> {
                        favoriteIds = p == null || p.getFavorites() == null
                                ? new ArrayList<>()
                                : new ArrayList<>(p.getFavorites());
                        refresh();
                    });
        }
    }

    private void refresh() {
        List<Gym> out = new ArrayList<>();
        for (Gym g : allGyms) {
            if (g.getId() != null && favoriteIds.contains(g.getId())) out.add(g);
        }
        adapter.submit(out);
        boolean empty = out.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
    }
}
