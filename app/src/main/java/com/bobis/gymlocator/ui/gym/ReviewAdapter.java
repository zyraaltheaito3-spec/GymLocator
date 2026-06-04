package com.bobis.gymlocator.ui.gym;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.model.Review;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.VH> {

    private final List<Review> items = new ArrayList<>();

    public void submit(List<Review> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_review, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Review r = items.get(position);
        h.name.setText(r.getUserName() == null ? "Anonymous" : r.getUserName());
        h.rating.setText(String.format(Locale.US, "%.1f", r.getRating()));
        h.comment.setText(r.getComment() == null ? "" : r.getComment());
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView name, rating, comment;
        VH(@NonNull View v) {
            super(v);
            name = v.findViewById(R.id.reviewerName);
            rating = v.findViewById(R.id.reviewRating);
            comment = v.findViewById(R.id.reviewComment);
        }
    }
}
