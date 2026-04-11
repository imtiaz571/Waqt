package com.namazwaqt.live.ui.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.namazwaqt.live.R;
import com.namazwaqt.live.model.PrayerTime;

import java.util.ArrayList;
import java.util.List;

public class PrayerTimeAdapter extends RecyclerView.Adapter<PrayerTimeAdapter.PrayerViewHolder> {

    private List<PrayerTime> prayerTimes = new ArrayList<>();

    public void setPrayerTimes(List<PrayerTime> prayerTimes) {
        this.prayerTimes = prayerTimes;
        notifyDataSetChanged();
    }

    public interface OnItemClickListener {
        void onItemClick(PrayerTime prayerTime);
    }

    private OnItemClickListener listener;

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public PrayerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_prayer_time, parent, false);
        return new PrayerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PrayerViewHolder holder, int position) {
        PrayerTime prayerTime = prayerTimes.get(position);
        holder.bind(prayerTime);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(prayerTime);
            }
        });
    }

    @Override
    public int getItemCount() {
        return prayerTimes.size();
    }

    static class PrayerViewHolder extends RecyclerView.ViewHolder {
        private final TextView prayerName;
        private final TextView prayerTimeText;
        private final TextView jamaatTimeText;
        private final View activeIndicator;
        private final View container;

        PrayerViewHolder(@NonNull View itemView) {
            super(itemView);
            prayerName = itemView.findViewById(R.id.prayer_name);
            prayerTimeText = itemView.findViewById(R.id.prayer_time);
            jamaatTimeText = itemView.findViewById(R.id.jamaat_time);
            activeIndicator = itemView.findViewById(R.id.active_indicator);
            container = itemView.findViewById(R.id.prayer_item_container);
        }

        void bind(PrayerTime prayerTime) {
            if (prayerTime.getJamaatTime() != null && !prayerTime.getJamaatTime().isEmpty()) {
                String label = prayerTime.isManual() ? " (Manual)" : " (Jamaat)";
                prayerName.setText(prayerTime.getName() + label);
                prayerTimeText.setText(prayerTime.getJamaatTime());
                jamaatTimeText.setVisibility(View.GONE);
            } else {
                prayerName.setText(prayerTime.getName());
                prayerTimeText.setText(prayerTime.getTime());
                jamaatTimeText.setVisibility(View.GONE);
            }

            if (prayerTime.isNext()) {
                container.setBackgroundResource(R.drawable.bg_next_prayer);
                activeIndicator.setVisibility(View.VISIBLE);
                prayerName.setTextColor(itemView.getContext().getResources().getColor(R.color.gold, null));
                prayerTimeText.setTextColor(itemView.getContext().getResources().getColor(R.color.gold, null));
            } else {
                container.setBackgroundResource(R.drawable.bg_card_rounded);
                activeIndicator.setVisibility(View.GONE);
                prayerName.setTextColor(itemView.getContext().getResources().getColor(R.color.text_primary, null));
                prayerTimeText.setTextColor(itemView.getContext().getResources().getColor(R.color.text_secondary, null));
            }
        }
    }
}
