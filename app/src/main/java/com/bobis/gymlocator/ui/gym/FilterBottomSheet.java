package com.bobis.gymlocator.ui.gym;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.util.Constants;
import com.bobis.gymlocator.viewmodel.MapViewModel;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.slider.RangeSlider;
import com.google.android.material.slider.Slider;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FilterBottomSheet extends BottomSheetDialogFragment {

    public static FilterBottomSheet newInstance() {
        return new FilterBottomSheet();
    }

    private RangeSlider daily;
    private Slider distance;
    private ChipGroup chips;
    private TextView dailyLabel, distLabel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_filter, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        MapViewModel vm = new ViewModelProvider(requireActivity()).get(MapViewModel.class);
        MapViewModel.Filter current = vm.getFilter().getValue();
        if (current == null) current = new MapViewModel.Filter();

        daily = view.findViewById(R.id.dailyRange);
        distance = view.findViewById(R.id.distanceSlider);
        chips = view.findViewById(R.id.amenityChips);
        dailyLabel = view.findViewById(R.id.dailyValueLabel);
        distLabel = view.findViewById(R.id.distanceValueLabel);

        applyToUi(current);

        daily.addOnChangeListener((s, val, fromUser) -> {
            List<Float> vals = s.getValues();
            updateDailyLabel(vals.get(0), vals.get(1));
        });
        distance.addOnChangeListener((s, val, fromUser) -> updateDistLabel(val));

        buildChips(current.amenities);

        MaterialButton apply = view.findViewById(R.id.applyButton);
        apply.setOnClickListener(v -> {
            MapViewModel.Filter f = new MapViewModel.Filter();
            List<Float> vals = daily.getValues();
            f.dailyMin = vals.get(0);
            f.dailyMax = vals.get(1);
            f.radiusKm = distance.getValue();
            f.amenities = new ArrayList<>();
            for (int i = 0; i < chips.getChildCount(); i++) {
                Chip c = (Chip) chips.getChildAt(i);
                if (c.isChecked()) f.amenities.add(c.getText().toString());
            }
            f.query = vm.getFilter().getValue() == null ? "" : vm.getFilter().getValue().query;
            vm.setFilter(f);
            dismiss();
        });

        MaterialButton reset = view.findViewById(R.id.resetButton);
        reset.setOnClickListener(v -> {
            MapViewModel.Filter def = new MapViewModel.Filter();
            applyToUi(def);
            buildChips(def.amenities);
        });
    }

    private void applyToUi(MapViewModel.Filter f) {
        daily.setValues((float) f.dailyMin, (float) f.dailyMax);
        distance.setValue((float) f.radiusKm);
        updateDailyLabel(f.dailyMin, f.dailyMax);
        updateDistLabel(f.radiusKm);
    }

    private void buildChips(@Nullable List<String> selected) {
        chips.removeAllViews();
        ColorStateList bg = ContextCompat.getColorStateList(requireContext(), R.color.chip_bg_filter);
        ColorStateList text = ContextCompat.getColorStateList(requireContext(), R.color.chip_text_filter);
        for (String a : Constants.AMENITIES) {
            Chip c = new Chip(requireContext());
            c.setText(a);
            c.setCheckable(true);
            c.setClickable(true);
            c.setFocusable(true);
            c.setChipStrokeColorResource(R.color.navy_primary);
            c.setChipStrokeWidth(2f);
            if (bg != null) c.setChipBackgroundColor(bg);
            if (text != null) c.setTextColor(text);
            c.setCheckedIconVisible(false);
            c.setChecked(selected != null && selected.contains(a));
            chips.addView(c);
        }
    }

    private void updateDailyLabel(double min, double max) {
        dailyLabel.setText(String.format(Locale.US, "₱%d - ₱%d / day",
                Math.round(min), Math.round(max)));
    }

    private void updateDistLabel(double km) {
        if (km >= MapViewModel.RADIUS_UNLIMITED) {
            distLabel.setText("Any distance");
        } else {
            distLabel.setText(String.format(Locale.US, "Within %d km", Math.round(km)));
        }
    }
}
