package com.bobis.gymlocator.ui.owner;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.bobis.gymlocator.R;
import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

public class PhotoThumbAdapter extends RecyclerView.Adapter<PhotoThumbAdapter.VH> {

    public static class Item {
        @Nullable public Uri localUri;
        @Nullable public String url;
        public boolean uploading;
        public Item(@Nullable Uri uri) { this.localUri = uri; this.uploading = true; }
    }

    private final List<Item> items = new ArrayList<>();

    public void addLocal(Uri uri) {
        items.add(new Item(uri));
        notifyItemInserted(items.size() - 1);
    }

    public void addUploaded(@NonNull String url) {
        Item it = new Item(null);
        it.url = url;
        it.uploading = false;
        items.add(it);
        notifyItemInserted(items.size() - 1);
    }

    public void markUploaded(Uri uri, String url) {
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            if (it.localUri != null && it.localUri.equals(uri) && it.uploading) {
                it.url = url;
                it.uploading = false;
                notifyItemChanged(i);
                return;
            }
        }
    }

    public void markFailed(Uri uri) {
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            if (it.localUri != null && it.localUri.equals(uri)) {
                items.remove(i);
                notifyItemRemoved(i);
                return;
            }
        }
    }

    public List<String> uploadedUrls() {
        List<String> out = new ArrayList<>();
        for (Item it : items) if (it.url != null) out.add(it.url);
        return out;
    }

    public int totalCount() { return items.size(); }
    public boolean isUploading() {
        for (Item it : items) if (it.uploading) return true;
        return false;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_photo_thumb, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Item it = items.get(position);
        h.progress.setVisibility(it.uploading ? View.VISIBLE : View.GONE);
        if (it.url != null) {
            Glide.with(h.thumb).load(it.url).centerCrop().into(h.thumb);
        } else if (it.localUri != null) {
            Glide.with(h.thumb).load(it.localUri).centerCrop().into(h.thumb);
        }
        if (h.deleteButton != null) {
            h.deleteButton.setVisibility(it.uploading ? View.GONE : View.VISIBLE);
            h.deleteButton.setOnClickListener(v -> {
                int idx = h.getBindingAdapterPosition();
                if (idx == RecyclerView.NO_POSITION) return;
                items.remove(idx);
                notifyItemRemoved(idx);
            });
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView thumb;
        final ProgressBar progress;
        @Nullable final View deleteButton;
        VH(@NonNull View v) {
            super(v);
            thumb = v.findViewById(R.id.thumb);
            progress = v.findViewById(R.id.progress);
            deleteButton = v.findViewById(R.id.deleteButton);
        }
    }
}
