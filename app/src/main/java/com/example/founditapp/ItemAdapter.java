package com.example.founditapp;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.ViewHolder> {

    public interface OnSavedChangedListener {
        void onSavedChanged();
    }
    private final Context context;
    private final List<Item> items;
    private final boolean onlyLocation;
    private final DatabaseHelper dbHelper;
    private final SessionManager sessionManager;
    private final OnSavedChangedListener savedChangedListener;

    public ItemAdapter(Context context, List<Item> items) {
        this(context, items, false, null);
    }

    public ItemAdapter(Context context, List<Item> items, OnSavedChangedListener savedChangedListener) {
        this(context, items, false, savedChangedListener);
    }

    public ItemAdapter(Context context, List<Item> items, boolean onlyLocation,
                       OnSavedChangedListener savedChangedListener) {
        this.context = context;
        this.items = items;
        this.onlyLocation = onlyLocation;
        this.dbHelper = new DatabaseHelper(context);
        this.sessionManager = new SessionManager(context);
        this.savedChangedListener = savedChangedListener;
    }

    public void updateItems(List<Item> newItems) {
        this.items.clear();
        if (newItems != null) {
            this.items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layoutId = onlyLocation ? R.layout.location_row : R.layout.item_row;
        View view = LayoutInflater.from(context).inflate(layoutId, parent, false);
        return new ViewHolder(view, onlyLocation);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Item item = items.get(position);
        if (onlyLocation) {
            holder.Location.setText(item.getLocation());
            holder.Details.setText(item.getType());
            holder.Title.setText(item.getTitle());
        } else {
            holder.Title.setText(item.getTitle());
            String resolvedTag = item.isResolved() ? " [РЕШЕНО]" : "";
            holder.Details.setText(item.getType() + resolvedTag + " • " + item.getCategory());
            holder.LocDate.setText(item.getLocation() + " | " + item.getDate());

            if (holder.ItemImage != null) {
                bindItemImage(holder.ItemImage, item.getImageUri());
            }

            if (holder.btnSaveHeart != null) {
                String userEmail = sessionManager.getUserEmail();
                boolean isSaved = !userEmail.isEmpty() && dbHelper.isItemSaved(userEmail, item.getId());
                bindHeartIcon(holder.btnSaveHeart, isSaved);

                holder.btnSaveHeart.setOnClickListener(v -> {
                    if (userEmail.isEmpty()) {
                        Toast.makeText(context, "Најави се за да зачувуваш предмети.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    boolean nowSaved = dbHelper.toggleSavedItem(userEmail, item.getId());
                    bindHeartIcon(holder.btnSaveHeart, nowSaved);
                    Toast.makeText(
                            context,
                            nowSaved ? "Предметот е додаден во зачувани." : "Предметот е отстранет од зачувани.",
                            Toast.LENGTH_SHORT
                    ).show();
                    if (savedChangedListener != null) {
                        savedChangedListener.onSavedChanged();
                    }
                });
            }
        }

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, DetailsActivity.class);
            intent.putExtra(DetailsActivity.EXTRA_ITEM, item);
            context.startActivity(intent);
        });
    }

    private void bindItemImage(ImageView imageView, String imageUri) {
        if (imageUri != null && imageUri.trim().startsWith("drawable:")) {
            String resName = imageUri.trim().substring("drawable:".length()).trim();
            int resId = context.getResources().getIdentifier(resName, "drawable", context.getPackageName());
            if (resId != 0) {
                imageView.setImageResource(resId);
                return;
            }
        }
        Bitmap bmp = ImageUtils.loadBitmapFromFileWithExif(imageUri);
        if (bmp != null) {
            imageView.setImageBitmap(bmp);
        } else {
            imageView.setImageResource(android.R.drawable.ic_menu_gallery);
        }
    }

    private void bindHeartIcon(ImageButton btn, boolean saved) {
        btn.setImageResource(saved ? R.drawable.baseline_favorite_24 : R.drawable.baseline_favorite_border_24);
        btn.setColorFilter(ContextCompat.getColor(context, R.color.redText));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView Title;
        final TextView Details;
        TextView LocDate;
        TextView Location;
        ImageView ItemImage;
        ImageButton btnSaveHeart;

        ViewHolder(@NonNull View itemView, boolean onlyLocation) {
            super(itemView);
            if (onlyLocation) {
                Location = itemView.findViewById(R.id.LocationRow);
                Title = itemView.findViewById(R.id.Item);
                Details = itemView.findViewById(R.id.ItemDetails);
            } else {
                Title = itemView.findViewById(R.id.ItemTitle);
                Details = itemView.findViewById(R.id.ItemDetails);
                LocDate = itemView.findViewById(R.id.ItemLocDate);
                ItemImage = itemView.findViewById(R.id.ItemImage);
                btnSaveHeart = itemView.findViewById(R.id.btnSaveHeart);
            }
        }
    }
}