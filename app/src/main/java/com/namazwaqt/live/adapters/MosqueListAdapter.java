package com.namazwaqt.live.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.namazwaqt.live.R;
import com.namazwaqt.live.models.Mosque;
import com.namazwaqt.live.utils.TimeFormatter;

import java.util.ArrayList;
import java.util.List;

/**
 * MosqueListAdapter — RecyclerView adapter for horizontal mosque cards.
 * 
 * Each card shows:
 * - Mosque name
 * - Distance from user (e.g., "850m away")
 * - Next prayer name and time
 * - Live broadcasting indicator
 */
public class MosqueListAdapter extends RecyclerView.Adapter<MosqueListAdapter.MosqueViewHolder> {

    private List<Mosque> mosques;
    private OnMosqueClickListener clickListener;

    // ==================== Listener Interface ====================

    public interface OnMosqueClickListener {
        void onMosqueClick(Mosque mosque);
    }

    // ==================== Constructor ====================

    public MosqueListAdapter() {
        this.mosques = new ArrayList<>();
    }

    public MosqueListAdapter(OnMosqueClickListener clickListener) {
        this.mosques = new ArrayList<>();
        this.clickListener = clickListener;
    }

    // ==================== Data Updates ====================

    /**
     * Updates the mosque list and refreshes the RecyclerView.
     * 
     * @param newMosques Updated list of mosques
     */
    public void setMosques(List<Mosque> newMosques) {
        this.mosques = newMosques != null ? newMosques : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setOnMosqueClickListener(OnMosqueClickListener listener) {
        this.clickListener = listener;
    }

    // ==================== RecyclerView Methods ====================

    @NonNull
    @Override
    public MosqueViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_mosque_card, parent, false);
        return new MosqueViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MosqueViewHolder holder, int position) {
        Mosque mosque = mosques.get(position);
        holder.bind(mosque);
    }

    @Override
    public int getItemCount() {
        return mosques.size();
    }

    // ==================== ViewHolder ====================

    class MosqueViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvMosqueName;
        private final TextView tvDistance;
        private final TextView tvNextPrayer;
        private final ImageView ivLiveIndicator;
        private final View cardView;

        MosqueViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMosqueName = itemView.findViewById(R.id.tv_mosque_name);
            tvDistance = itemView.findViewById(R.id.tv_distance);
            tvNextPrayer = itemView.findViewById(R.id.tv_next_prayer);
            ivLiveIndicator = itemView.findViewById(R.id.iv_live_indicator);
            cardView = itemView.findViewById(R.id.card_mosque);
        }

        void bind(Mosque mosque) {
            // Mosque name
            tvMosqueName.setText(mosque.getName());

            // Distance
            String distanceText = TimeFormatter.formatDistance(mosque.getDistanceFromUser());
            tvDistance.setText(distanceText + " away");

            // Next prayer (from mosque's stored times)
            if (mosque.getPrayerTimes() != null && !mosque.getPrayerTimes().isEmpty()) {
                // Show first available prayer time
                String nextInfo = getNextPrayerInfo(mosque);
                tvNextPrayer.setText(nextInfo);
            } else {
                tvNextPrayer.setText("--");
            }

            // Live indicator
            if (ivLiveIndicator != null) {
                ivLiveIndicator.setVisibility(
                        mosque.isLiveBroadcasting() ? View.VISIBLE : View.GONE);
            }

            // Click listener
            if (cardView != null) {
                cardView.setOnClickListener(v -> {
                    if (clickListener != null) {
                        clickListener.onMosqueClick(mosque);
                    }
                });
            } else {
                itemView.setOnClickListener(v -> {
                    if (clickListener != null) {
                        clickListener.onMosqueClick(mosque);
                    }
                });
            }
        }

        /**
         * Gets a formatted string for the next prayer from the mosque's stored times.
         */
        private String getNextPrayerInfo(Mosque mosque) {
            // Simple display of a prayer time
            String[] prayers = { "fajr", "dhuhr", "asr", "maghrib", "isha" };
            String[] labels = { "Fajr", "Dhuhr", "Asr", "Maghrib", "Isha" };

            for (int i = 0; i < prayers.length; i++) {
                String time = mosque.getPrayerTimeByName(prayers[i]);
                if (time != null && !time.isEmpty()) {
                    return labels[i] + " • " + TimeFormatter.to12Hour(time);
                }
            }
            return "--";
        }
    }
}
