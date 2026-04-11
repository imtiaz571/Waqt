package com.namazwaqt.live.ui.quran

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.namazwaqt.live.R
import com.namazwaqt.live.model.`quran`.Surah
import java.util.*

class SurahAdapter(private val listener: OnSurahClickListener?) : RecyclerView.Adapter<SurahAdapter.SurahViewHolder>() {

    private var surahList: MutableList<Surah> = mutableListOf()
    private var surahListFull: List<Surah> = emptyList()

    interface OnSurahClickListener {
        fun onSurahClick(surah: Surah)
    }

    fun setSurahList(surahs: List<Surah>) {
        this.surahListFull = ArrayList(surahs)
        this.surahList = ArrayList(surahs)
        notifyDataSetChanged()
    }

    fun filter(query: String?) {
        surahList.clear()
        if (query.isNullOrEmpty()) {
            surahList.addAll(surahListFull)
        } else {
            val lowerQuery = query.lowercase(Locale.getDefault()).trim()
            for (s in surahListFull) {
                if (s.englishName.lowercase(Locale.getDefault()).contains(lowerQuery) ||
                    s.englishNameTranslation.lowercase(Locale.getDefault()).contains(lowerQuery) ||
                    s.name.contains(lowerQuery) ||
                    s.number.toString() == lowerQuery
                ) {
                    surahList.add(s)
                }
            }
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SurahViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_surah, parent, false)
        return SurahViewHolder(view)
    }

    override fun onBindViewHolder(holder: SurahViewHolder, position: Int) {
        holder.bind(surahList[position])
    }

    override fun getItemCount(): Int = surahList.size

    inner class SurahViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val surahNumber: TextView = itemView.findViewById(R.id.surah_number)
        private val surahEnglishName: TextView = itemView.findViewById(R.id.surah_english_name)
        private val surahInfo: TextView = itemView.findViewById(R.id.surah_info)
        private val surahArabicName: TextView = itemView.findViewById(R.id.surah_arabic_name)

        fun bind(surah: Surah) {
            surahNumber.text = surah.number.toString()
            surahEnglishName.text = surah.englishName

            val info = "${surah.englishNameTranslation} • ${surah.numberOfAyahs} Ayahs • ${surah.revelationType}"
            surahInfo.text = info
            surahArabicName.text = surah.name

            itemView.setOnClickListener {
                listener?.onSurahClick(surah)
            }
        }
    }
}
