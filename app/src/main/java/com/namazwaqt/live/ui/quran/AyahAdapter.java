package com.namazwaqt.live.ui.quran;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.namazwaqt.live.R;
import com.namazwaqt.live.model.quran.Ayah;

import java.util.ArrayList;
import java.util.List;

public class AyahAdapter extends RecyclerView.Adapter<AyahAdapter.AyahViewHolder> {

    private List<Ayah> ayahList = new ArrayList<>();

    public void setAyahList(List<Ayah> ayahs) {
        this.ayahList = ayahs;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AyahViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_ayah, parent, false);
        return new AyahViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AyahViewHolder holder, int position) {
        Ayah ayah = ayahList.get(position);
        holder.bind(ayah);
    }

    @Override
    public int getItemCount() {
        return ayahList.size();
    }

    static class AyahViewHolder extends RecyclerView.ViewHolder {
        private final TextView ayahText;
        private final TextView ayahNumber;

        AyahViewHolder(@NonNull View itemView) {
            super(itemView);
            ayahText = itemView.findViewById(R.id.ayah_text);
            ayahNumber = itemView.findViewById(R.id.ayah_number);
        }

        void bind(Ayah ayah) {
            ayahText.setText(ayah.getText());
            ayahNumber.setText("Ayah " + ayah.getNumberInSurah() + "  •  Juz " + ayah.getJuz() + "  •  Page " + ayah.getPage());
        }
    }
}
