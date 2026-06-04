package com.bobis.gymlocator.ui.main;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.ui.gym.GymDetailActivity;
import com.bobis.gymlocator.viewmodel.MapViewModel;

public class ListFragment extends Fragment {

    private MapViewModel vm;
    private GymCardAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private TextView emptyView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_list, container, false);
        RecyclerView rv = v.findViewById(R.id.listRecycler);
        swipeRefresh = v.findViewById(R.id.swipeRefresh);
        emptyView = v.findViewById(R.id.listEmpty);

        adapter = new GymCardAdapter(GymCardAdapter.Mode.VERTICAL,
                (gym, pos) -> {
                    if (gym.getId() != null) {
                        startActivity(GymDetailActivity.intent(requireContext(), gym.getId()));
                    }
                });
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        swipeRefresh.setColorSchemeResources(R.color.navy_primary, R.color.light_blue_secondary);
        swipeRefresh.setOnRefreshListener(() -> swipeRefresh.postDelayed(
                () -> swipeRefresh.setRefreshing(false), 600));

        return v;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        vm = new ViewModelProvider(requireActivity()).get(MapViewModel.class);
        vm.getVisibleGyms().observe(getViewLifecycleOwner(), gyms -> {
            adapter.submit(gyms);
            emptyView.setVisibility(gyms == null || gyms.isEmpty() ? View.VISIBLE : View.GONE);
        });
        vm.getUserLatLng().observe(getViewLifecycleOwner(), u -> {
            if (u != null) adapter.setUserLatLng(u);
        });
    }
}
