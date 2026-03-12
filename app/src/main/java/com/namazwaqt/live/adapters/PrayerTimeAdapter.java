package com.namazwaqt.live.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.namazwaqt.live.R;
import com.namazwaqt.live.models.PrayerTime;
import com.namazwaqt.live.utils.TimeFormatter;

import java.util.ArrayList;
import java.util.List;

/**
 * PrayerTimeAdapter — RecyclerView adapter for prayer time rows.
 * 
 * Displays each prayer's:
 * - Arabic name
 * - English name
 * - Time
 * - Status (highlighted if next, muted if passed)
 */
public class PrayerTimeAdapter extends RecyclerView.Adapter<PrayerTimeAdapter.PrayerViewHolder> {

    // Data
    private final List<PrayerItem> prayerItems;
    private int nextPrayerIndex = -1;
    private boolean isDarkTheme = false;

    // ==================== Prayer Item Model ====================

    public static class PrayerItem {
        public String nameEnglish;
        public String nameArabic;
        public String time;
        public boolean isPassed;
        public boolean isNext;

        public PrayerItem(String nameEnglish, String nameArabic, String time,
                boolean isPassed, boolean isNext) {
            this.nameEnglish = nameEnglish;
            this.nameArabic = nameArabic;
            this.time = time;
            this.isPassed = isPassed;
            this.isNext = isNext;
        }
    }

    // ==================== Constructor ====================

    public PrayerTimeAdapter() {
        this.prayerItems = new ArrayList<>();
    }

    public PrayerTimeAdapter(boolean isDarkTheme) {
        this.prayerItems = new ArrayList<>();
        this.isDarkTheme = isDarkTheme;
    }

    // ==================== Data Updates ====================

    /**
     * Sets prayer times from a PrayerTime model object.
     * Determines which prayer is next and which have passed.
     * 
     * @param prayerTime     PrayerTime model
     * @param nextPrayerName Name of the next prayer (e.g., "Asr")
     */
    public void setPrayerTimes(PrayerTime prayerTime, String nextPrayerName) {
        prayerItems.clear();
        nextPrayerIndex = -1;

        if (prayerTime == null) {
            notifyDataSetChanged();
            return;
        }

        String[] names = PrayerTime.getDisplayNames();
        String[] arabicNames = PrayerTime.getArabicNames();
        String[] keys = PrayerTime.getPrayerNames();

        boolean foundNext = false;

        for (int i = 0; i < names.length; i++) {
            String time = prayerTime.getTimeByName(keys[i]);
            boolean isNext = nextPrayerName != null &&
                    nextPrayerName.equalsIgnoreCase(names[i]);
            boolean isPassed = !isNext && !foundNext;

            if (isNext) {
                nextPrayerIndex = i;
                foundNext = true;
                isPassed = false;
            }

            // If we haven't found next yet, mark as passed
            if (!foundNext && !isNext) {
                isPassed = true;
            } else if (foundNext && !isNext) {
                isPassed = false; // Future prayers
            }

            prayerItems.add(new PrayerItem(
                    names[i],
                    arabicNames[i],
                    time != null ? TimeFormatter.to12Hour(time) : "--:--",
                    isPassed,
                    isNext));
        }

        notifyDataSetChanged();
    }

    /**
     * Sets prayer times from a map (as stored in Firestore).
     */
    public void setPrayerTimesFromMap(java.util.Map<String, String> timesMap, String nextPrayerName) {
        PrayerTime pt = PrayerTime.fromMap(timesMap);
        setPrayerTimes(pt, nextPrayerName);
    }

    public void setDarkTheme(boolean darkTheme) {
        this.isDarkTheme = darkTheme;
        notifyDataSetChanged();
    }

    // ==================== RecyclerView Methods ====================

    @NonNull
    @Override
    public PrayerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_prayer_time, parent, false);
        return new PrayerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PrayerViewHolder holder, int position) {
        PrayerItem item = prayerItems.get(position);
        holder.bind(item);
    }

    @Override
    public int getItemCount() {
        return prayerItems.size();
    }

    // ==================== ViewHolder ====================

    class PrayerViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvPrayerNameEnglish;
        private final TextView tvPrayerNameArabic;
        private final TextView tvPrayerTime;
        private final View rowContainer;
        private final View nextIndicator;

        PrayerViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPrayerNameEnglish = itemView.findViewById(R.id.tv_prayer_name_english);
            tvPrayerNameArabic = itemView.findViewById(R.id.tv_prayer_name_arabic);
            tvPrayerTime = itemView.findViewById(R.id.tv_prayer_time);
            rowContainer = itemView.findViewById(R.id.row_container);
            nextIndicator = itemView.findViewById(R.id.next_indicator);
        }

        void bind(PrayerItem item) {
            // Set names
            tvPrayerNameEnglish.setText(item.nameEnglish);
            tvPrayerNameArabic.setText(item.nameArabic);
            tvPrayerTime.setText(item.time);

            // Style based on state
            if (item.isNext) {
                // NEXT PRAYER — highlighted
                int highlightColor = isDarkTheme ? Color.parseColor("#FFD700") : // Gold for dark theme
                        ContextCompat.getColor(itemView.getContext(), R.color.primary);

                tvPrayerNameEnglish.setTextColor(highlightColor);
                tvPrayerNameArabic.setTextColor(highlightColor);
                tvPrayerTime.setTextColor(highlightColor);

                if (nextIndicator != null) {
                    nextIndicator.setVisibility(View.VISIBLE);
                }

                if (rowContainer != null) {
                    rowContainer.setAlpha(1.0f);
                }
            } else if (item.isPassed) {
                // PASSED — muted/grey
                int mutedColor = isDarkTheme ? Color.parseColor("#555555") : Color.parseColor("#BDBDBD");

                tvPrayerNameEnglish.setTextColor(mutedColor);
                tvPrayerNameArabic.setTextColor(mutedColor);
                tvPrayerTime.setTextColor(mutedColor);

                if (nextIndicator != null) {
                    nextIndicator.setVisibility(View.GONE);
                }

                if (rowContainer != null) {
                    rowContainer.setAlpha(0.6f);
                }
            } else {
                // FUTURE — normal
                int normalColor = isDarkTheme ? Color.WHITE : Color.parseColor("#212121");

                tvPrayerNameEnglish.setTextColor(normalColor);
                tvPrayerNameArabic.setTextColor(normalColor);
                tvPrayerTime.setTextColor(normalColor);

                if (nextIndicator != null) {
                    nextIndicator.setVisibility(View.GONE);
                }

                if (rowContainer != null) {
                    rowContainer.setAlpha(1.0f);
                }
            }
        }
    }
}
