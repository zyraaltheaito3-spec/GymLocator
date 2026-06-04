package com.bobis.gymlocator.ui.main;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.model.Gym;
import com.bobis.gymlocator.util.DistanceCalculator;
import com.bobis.gymlocator.util.PriceFormatter;
import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

public class GymCardAdapter extends RecyclerView.Adapter<GymCardAdapter.VH> {

    public interface OnGymClick { void onClick(Gym gym, int position); }

    public enum Mode { HORIZONTAL, VERTICAL }

    private final Mode mode;
    private final OnGymClick onClick;
    private final List<Gym> items = new ArrayList<>();
    @Nullable private double[] userLatLng;

    public GymCardAdapter(Mode mode, OnGymClick onClick) {
        this.mode = mode;
        this.onClick = onClick;
        setHasStableIds(true);
    }

    public void submit(List<Gym> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    public void setUserLatLng(@Nullable double[] latLng) {
        this.userLatLng = latLng;
        notifyDataSetChanged();
    }

    @Nullable
    public Gym getItemAt(int pos) {
        if (pos < 0 || pos >= items.size()) return null;
        return items.get(pos);
    }

    public int indexOf(@Nullable String gymId) {
        if (gymId == null) return -1;
        for (int i = 0; i < items.size(); i++) {
            if (gymId.equals(items.get(i).getId())) return i;
        }
        return -1;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = mode == Mode.HORIZONTAL
                ? R.layout.item_gym_card_horizontal
                : R.layout.item_gym_card_vertical;
        View v = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Gym g = items.get(position);
        h.bind(g, userLatLng);
        h.itemView.setOnClickListener(v -> onClick.onClick(g, position));
    }

    @Override public int getItemCount() { return items.size(); }

    @Override
    public long getItemId(int position) {
        String id = items.get(position).getId();
        return id == null ? RecyclerView.NO_ID : id.hashCode();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView thumb;
        final TextView name;
        final TextView daily;
        @Nullable final TextView distance;
        @Nullable final TextView address;
        @Nullable final TextView distanceChip;
        @Nullable final TextView promoPill;
        @Nullable final TextView ratingText;
        @Nullable final TextView reviewCountText;

        VH(@NonNull View v) {
            super(v);
            thumb = v.findViewById(R.id.thumbnail);
            name = v.findViewById(R.id.name);
            daily = v.findViewById(R.id.dailyChip);
            distance = v.findViewById(R.id.distance);
            address = v.findViewById(R.id.address);
            distanceChip = v.findViewById(R.id.distanceChip);
            promoPill = v.findViewById(R.id.promoPill);
            ratingText = v.findViewById(R.id.ratingText);
            reviewCountText = v.findViewById(R.id.reviewCountText);
        }

        void bind(@NonNull Gym g, @Nullable double[] userLatLng) {
            name.setText(g.getName() == null ? "" : g.getName());
            daily.setText(PriceFormatter.peso(g.getDailyFee()) + " / day");

            String distLabel = "";
            if (userLatLng != null && g.getGeo() != null) {
                double km = DistanceCalculator.haversineKm(
                        userLatLng[0], userLatLng[1],
                        g.getLatitude(), g.getLongitude());
                distLabel = DistanceCalculator.format(km);
            }

            if (distance != null) {
                distance.setText(distLabel.isEmpty() ? "" : distLabel + " away");
            }
            if (address != null) {
                address.setText(g.getAddress() == null ? "" : g.getAddress());
            }
            if (distanceChip != null) {
                if (distLabel.isEmpty()) {
                    distanceChip.setVisibility(View.GONE);
                } else {
                    distanceChip.setVisibility(View.VISIBLE);
                    distanceChip.setText(distLabel);
                }
            }

            String url = g.getFirstPhoto();
            if (url != null && !url.isEmpty()) {
                Glide.with(thumb).load(url).centerCrop().into(thumb);
            } else {
                thumb.setImageResource(R.drawable.bg_photo_placeholder);
            }

            if (promoPill != null) {
                promoPill.setVisibility(g.isPromoActive() ? View.VISIBLE : View.GONE);
            }

            if (ratingText != null) {
                ratingText.setText(String.format(java.util.Locale.US, "%.1f", g.getRating()));
            }
            if (reviewCountText != null) {
                reviewCountText.setText("(" + g.getReviewCount() + ")");
            }
        }
    }
}
