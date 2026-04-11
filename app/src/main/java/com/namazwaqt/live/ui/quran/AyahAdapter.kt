package com.namazwaqt.live.ui.quran

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.namazwaqt.live.R
import com.namazwaqt.live.model.quran.Ayah

class AyahAdapter : RecyclerView.Adapter<AyahAdapter.AyahViewHolder>() {

    private var ayahList: List<Ayah> = emptyList()

    fun setAyahList(ayahs: List<Ayah>) {
        this.ayahList = ayahs
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AyahViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ayah, parent, false)
        return AyahViewHolder(view)
    }

    override fun onBindViewHolder(holder: AyahViewHolder, position: Int) {
        holder.bind(ayahList[position])
    }

    override fun getItemCount(): Int = ayahList.size

    class AyahViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ayahText: TextView = itemView.findViewById(R.id.ayah_text)
        private val ayahNumber: TextView = itemView.findViewById(R.id.ayah_number)

        fun bind(ayah: Ayah) {
            ayahText.text = ayah.text
            ayahNumber.text = "Ayah ${ayah.numberInSurah}  •  Juz ${ayah.juz}  •  Page ${ayah.page}"
        }
    }
}
