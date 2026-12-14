package com.example.founditappvasil;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.List;

public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.ViewHolder> {

    private final Context context;
    private final List<Item> items;
    private final boolean onlyLocation;

    public ItemAdapter(Context context, List<Item> items) {
        this(context, items, false);
    }

    public ItemAdapter(Context context, List<Item> items, boolean onlyLocation) {
        this.context = context;
        this.items = items;
        this.onlyLocation = onlyLocation;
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

        if (holder.Title != null) {
            holder.Title.setText(item.getTitle());
        }
        if (holder.Category != null) {
            holder.Category.setText(item.getCategory());
        }

        if (holder.ResolvedBadge != null) {
            if (item.isResolved()) {
                holder.ResolvedBadge.setVisibility(View.VISIBLE);
                holder.ResolvedBadge.setText("Разрешено");
            } else {
                holder.ResolvedBadge.setVisibility(View.GONE);
            }
        }

        if (onlyLocation) {
            if (holder.Location != null) {
                holder.Location.setText(item.getLocation());
            }
        } else {
            if (holder.DateLocContact != null) {
                String cleanContact = item.getContact() != null
                        ? item.getContact().replace(" | ", " • ").replace("|", " • ")
                        : "";
                String info = item.getDate() + " • " + item.getLocation()
                        + (cleanContact.isEmpty() ? "" : " • " + cleanContact);
                holder.DateLocContact.setText(info);
            }
            bindThumbnail(holder.Thumb, item.getImageUri());
        }

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, DetailsActivity.class);
            intent.putExtra(DetailsActivity.ItemData, item);
            context.startActivity(intent);
        });
    }

    private void bindThumbnail(ImageView thumb, String imagePath) {
        if (thumb == null) return;

        if (imagePath != null && !imagePath.trim().isEmpty()) {
            String clean = imagePath.trim();

            if (clean.startsWith("android.resource://")) {
                try {
                    Uri uri = Uri.parse(clean);
                    String lastSegment = uri.getLastPathSegment();
                    if (lastSegment != null) {
                        int resId = context.getResources().getIdentifier(lastSegment, "drawable", context.getPackageName());
                        if (resId != 0) {
                            thumb.setVisibility(View.VISIBLE);
                            thumb.setImageResource(resId);
                            return;
                        }
                    }
                } catch (Exception ignored) {
                }
            } else {
                File file = new File(clean);
                if (file.exists()) {
                    Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
                    if (bitmap != null) {
                        thumb.setVisibility(View.VISIBLE);
                        thumb.setImageBitmap(bitmap);
                        return;
                    }
                }
            }
        }
        thumb.setVisibility(View.GONE);
        thumb.setImageDrawable(null);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView Title;
        final TextView Category;
        TextView Location;
        TextView DateLocContact;
        final TextView ResolvedBadge;
        ImageView Thumb;

        ViewHolder(@NonNull View itemView, boolean onlyLocation) {
            super(itemView);
            Title = itemView.findViewById(R.id.ItemTitle);
            Category = itemView.findViewById(R.id.ItemCat);
            ResolvedBadge = attachResolvedBadgeNextToTitle(itemView, Title);

            if (onlyLocation) {
                Location = itemView.findViewById(R.id.ItemLocation);
            } else {
                DateLocContact = itemView.findViewById(R.id.ItemDateLocContact);
                Thumb = itemView.findViewById(R.id.ItemThumb);
            }
        }

        private static TextView attachResolvedBadgeNextToTitle(View itemView, TextView titleView) {
            if (titleView == null || !(titleView.getParent() instanceof ViewGroup)) {
                return null;
            }
            View existing = itemView.findViewWithTag("resolved_badge_next_to_title");
            if (existing instanceof TextView) {
                return (TextView) existing;
            }

            Context ctx = itemView.getContext();
            float density = ctx.getResources().getDisplayMetrics().density;

            TextView badge = new TextView(ctx);
            badge.setTag("resolved_badge_next_to_title");
            badge.setText("Разрешено");
            badge.setTextColor(Color.WHITE);
            badge.setTextSize(11f);
            badge.setTypeface(titleView.getTypeface(), Typeface.BOLD);
            badge.setSingleLine(true);
            badge.setPadding((int) (8 * density), (int) (2 * density), (int) (8 * density), (int) (2 * density));

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.parseColor("#2E7D32"));
            bg.setCornerRadius(6 * density);
            badge.setBackground(bg);
            badge.setVisibility(View.GONE);

            ViewGroup parent = (ViewGroup) titleView.getParent();
            int index = parent.indexOfChild(titleView);
            ViewGroup.LayoutParams oldLp = titleView.getLayoutParams();

            if (parent instanceof LinearLayout) {
                LinearLayout titleRow = new LinearLayout(ctx);
                titleRow.setOrientation(LinearLayout.HORIZONTAL);
                titleRow.setGravity(Gravity.CENTER_VERTICAL);

                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        oldLp != null ? oldLp.width : ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                if (oldLp instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) oldLp;
                    rowLp.setMargins(mlp.leftMargin, mlp.topMargin, mlp.rightMargin, mlp.bottomMargin);
                }
                titleRow.setLayoutParams(rowLp);

                parent.removeView(titleView);

                LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                );
                titleView.setLayoutParams(titleLp);

                LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                badgeLp.setMarginStart((int) (8 * density));
                badge.setLayoutParams(badgeLp);

                titleRow.addView(titleView);
                titleRow.addView(badge);
                parent.addView(titleRow, index);
                return badge;
            } else if (parent instanceof ConstraintLayout) {
                if (titleView.getId() == View.NO_ID) {
                    titleView.setId(View.generateViewId());
                }
                if (badge.getId() == View.NO_ID) {
                    badge.setId(View.generateViewId());
                }
                ConstraintLayout.LayoutParams clp = new ConstraintLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                clp.startToEnd = titleView.getId();
                clp.topToTop = titleView.getId();
                clp.bottomToBottom = titleView.getId();
                clp.setMarginStart((int) (8 * density));
                badge.setLayoutParams(clp);
                parent.addView(badge, index + 1);
                return badge;
            }

            return null;
        }
    }
}