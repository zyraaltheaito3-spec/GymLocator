package com.bobis.gymlocator.ui.gym;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bobis.gymlocator.R;
import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

public class PhotoCarouselAdapter extends RecyclerView.Adapter<PhotoCarouselAdapter.VH> {

    private final List<String> urls = new ArrayList<>();

    public void submit(List<String> photos) {
        urls.clear();
        if (photos != null) urls.addAll(photos);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_photo, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        if (urls.isEmpty()) {
            h.iv.setImageResource(R.drawable.bg_photo_placeholder);
            return;
        }
        String url = urls.get(position);
        if (url == null || url.isEmpty()) {
            h.iv.setImageResource(R.drawable.bg_photo_placeholder);
        } else {
            Glide.with(h.iv).load(url).centerCrop().into(h.iv);
        }
    }

    @Override public int getItemCount() { return urls.isEmpty() ? 1 : urls.size(); }

    public int realCount() { return urls.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView iv;
        VH(@NonNull View v) {
            super(v);
            iv = v.findViewById(R.id.photo);
        }
    }
}
