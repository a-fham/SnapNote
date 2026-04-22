package com.example.myapplication;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.List;


public class FullImagePagerAdapter
        extends RecyclerView.Adapter<FullImagePagerAdapter.ImageViewHolder> {

    private final List<String> imagePaths;

    public FullImagePagerAdapter(List<String> imagePaths) {
        this.imagePaths = imagePaths;
    }

    @NonNull
    @Override
    public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_full_image, parent, false);
        return new ImageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {

        holder.imageView.resetZoom();

        String path = imagePaths.get(position);
        if (path != null) {
            File f = new File(path);
            if (f.exists()) {
                Bitmap bm = BitmapFactory.decodeFile(path);
                if (bm != null) {
                    holder.imageView.setImageBitmap(bm);
                    return;
                }
            }
        }

        holder.imageView.setImageDrawable(null);
    }

    @Override
    public int getItemCount() {
        return imagePaths.size();
    }

    static class ImageViewHolder extends RecyclerView.ViewHolder {
        final ZoomableImageView imageView;

        ImageViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.fullImageView);
        }
    }
}
