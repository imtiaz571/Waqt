package com.namazwaqt.live.ui.quran;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.namazwaqt.live.R;
import com.namazwaqt.live.model.quran.Surah;

import java.util.ArrayList;
import java.util.List;

public class SurahAdapter extends RecyclerView.Adapter<SurahAdapter.SurahViewHolder> {

    private List<Surah> surahList = new ArrayList<>();
    private List<Surah> surahListFull = new ArrayList<>();
    private OnSurahClickListener listener;

    public interface OnSurahClickListener {
        void onSurahClick(Surah surah);
    }

    public SurahAdapter(OnSurahClickListener listener) {
        this.listener = listener;
    }

    public void setSurahList(List<Surah> surahs) {
        this.surahListFull = new ArrayList<>(surahs);
        this.surahList = new ArrayList<>(surahs);
        notifyDataSetChanged();
    }

    public void filter(String query) {
        surahList.clear();
        if (query == null || query.isEmpty()) {
            surahList.addAll(surahListFull);
        } else {
            String lowerQuery = query.toLowerCase().trim();
            for (Surah s : surahListFull) {
                if (s.getEnglishName().toLowerCase().contains(lowerQuery)
                        || s.getEnglishNameTranslation().toLowerCase().contains(lowerQuery)
                        || s.getName().contains(lowerQuery)
                        || String.valueOf(s.getNumber()).equals(lowerQuery)) {
                    surahList.add(s);
                }
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SurahViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_surah, parent, false);
        return new SurahViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SurahViewHolder holder, int position) {
        Surah surah = surahList.get(position);
        holder.bind(surah);
    }

    @Override
    public int getItemCount() {
        return surahList.size();
    }

    class SurahViewHolder extends RecyclerView.ViewHolder {
        private final TextView surahNumber;
        private final TextView surahEnglishName;
        private final TextView surahInfo;
        private final TextView surahArabicName;

        SurahViewHolder(@NonNull View itemView) {
            super(itemView);
            surahNumber = itemView.findViewById(R.id.surah_number);
            surahEnglishName = itemView.findViewById(R.id.surah_english_name);
            surahInfo = itemView.findViewById(R.id.surah_info);
            surahArabicName = itemView.findViewById(R.id.surah_arabic_name);
        }

        void bind(Surah surah) {
            surahNumber.setText(String.valueOf(surah.getNumber()));
            surahEnglishName.setText(surah.getEnglishName());

            String revelationType = surah.getRevelationType();
            String info = surah.getEnglishNameTranslation() + " • " + surah.getNumberOfAyahs() + " Ayahs • " + revelationType;
            surahInfo.setText(info);
            surahArabicName.setText(surah.getName());

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onSurahClick(surah);
                }
            });
        }
    }
}
