package com.namazwaqt.live.ui.map;

import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.namazwaqt.live.R;
import com.namazwaqt.live.model.Mosque;

import java.util.ArrayList;
import java.util.List;

public class MosqueListAdapter extends ListAdapter<Mosque, MosqueListAdapter.MosqueViewHolder> {

    private OnMosqueClickListener listener;

    public interface OnMosqueClickListener {
        void onMosqueClick(Mosque mosque);
        void onJamaatTimeClick(Mosque mosque);
    }

    public MosqueListAdapter() {
        super(new MosqueDiffCallback());
    }

    public void setOnMosqueClickListener(OnMosqueClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public MosqueViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_mosque, parent, false);
        return new MosqueViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MosqueViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    static class MosqueDiffCallback extends DiffUtil.ItemCallback<Mosque> {
        @Override
        public boolean areItemsTheSame(@NonNull Mosque oldItem, @NonNull Mosque newItem) {
            return oldItem.getId().equals(newItem.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Mosque oldItem, @NonNull Mosque newItem) {
            return Double.compare(oldItem.getRoadDistance(), newItem.getRoadDistance()) == 0 &&
                   oldItem.getDuration() == newItem.getDuration() &&
                   oldItem.isLive() == newItem.isLive() &&
                   java.util.Objects.equals(oldItem.getName(), newItem.getName());
        }
    }

    class MosqueViewHolder extends RecyclerView.ViewHolder {
        private final TextView mosqueName;
        private final TextView mosqueAddress;
        private final TextView mosqueDistance;
        private final TextView liveBadge;
        private final MaterialButton btnDirections;
        private final MaterialButton btnJamaatTimes;

        MosqueViewHolder(@NonNull View itemView) {
            super(itemView);
            mosqueName = itemView.findViewById(R.id.mosque_name);
            mosqueAddress = itemView.findViewById(R.id.mosque_address);
            mosqueDistance = itemView.findViewById(R.id.mosque_distance);
            liveBadge = itemView.findViewById(R.id.live_badge);
            btnDirections = itemView.findViewById(R.id.btn_directions);
            btnJamaatTimes = itemView.findViewById(R.id.btn_jamaat_times);
        }

        void bind(Mosque mosque) {
            mosqueName.setText(mosque.getName());
            mosqueAddress.setText(mosque.getAddress() != null && !mosque.getAddress().isEmpty() ?
                    mosque.getAddress() : "Address not available");
            
            String distanceTxt = mosque.getFormattedDistance();
            if (mosque.getDuration() > 0) {
                distanceTxt += " • " + mosque.getFormattedDuration();
            }
            mosqueDistance.setText(distanceTxt);

            liveBadge.setVisibility(mosque.isLive() ? View.VISIBLE : View.GONE);

            btnDirections.setOnClickListener(v -> {
                Uri gmmIntentUri = Uri.parse(String.format(
                        "google.navigation:q=%f,%f",
                        mosque.getLatitude(), mosque.getLongitude()));
                Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
                mapIntent.setPackage("com.google.android.apps.maps");

                if (mapIntent.resolveActivity(v.getContext().getPackageManager()) != null) {
                    v.getContext().startActivity(mapIntent);
                } else {
                    Uri webUri = Uri.parse(String.format(
                            "https://www.google.com/maps/dir/?api=1&destination=%f,%f",
                            mosque.getLatitude(), mosque.getLongitude()));
                    v.getContext().startActivity(new Intent(Intent.ACTION_VIEW, webUri));
                }
            });

            btnJamaatTimes.setOnClickListener(v -> {
                if (listener != null) listener.onJamaatTimeClick(mosque);
            });

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onMosqueClick(mosque);
            });
        }
    }
}
