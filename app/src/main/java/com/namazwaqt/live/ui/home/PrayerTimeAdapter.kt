package com.namazwaqt.live.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.namazwaqt.live.R
import com.namazwaqt.live.model.PrayerTime

class PrayerTimeAdapter : RecyclerView.Adapter<PrayerTimeAdapter.PrayerViewHolder>() {

    private var prayerTimes: List<PrayerTime> = emptyList()
    private var listener: OnItemClickListener? = null

    fun setPrayerTimes(prayerTimes: List<PrayerTime>) {
        this.prayerTimes = prayerTimes
        notifyDataSetChanged()
    }

    interface OnItemClickListener {
        fun onItemClick(prayerTime: PrayerTime)
    }

    fun setOnItemClickListener(listener: OnItemClickListener?) {
        this.listener = listener
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PrayerViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_prayer_time, parent, false)
        return PrayerViewHolder(view)
    }

    override fun onBindViewHolder(holder: PrayerViewHolder, position: Int) {
        val prayerTime = prayerTimes[position]
        holder.bind(prayerTime)
        holder.itemView.setOnClickListener {
            listener?.onItemClick(prayerTime)
        }
    }

    override fun getItemCount(): Int = prayerTimes.size

    class PrayerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val prayerName: TextView = itemView.findViewById(R.id.prayer_name)
        private val prayerTimeText: TextView = itemView.findViewById(R.id.prayer_time)
        private val jamaatTimeText: TextView = itemView.findViewById(R.id.jamaat_time)
        private val activeIndicator: View = itemView.findViewById(R.id.active_indicator)
        private val container: View = itemView.findViewById(R.id.prayer_item_container)

        fun bind(prayerTime: PrayerTime) {
            if (!prayerTime.jamaatTime.isNullOrEmpty()) {
                val label = if (prayerTime.isManual) " (Manual)" else " (Jamaat)"
                prayerName.text = "${prayerTime.name}$label"
                prayerTimeText.text = prayerTime.jamaatTime
                jamaatTimeText.visibility = View.GONE
            } else {
                prayerName.text = prayerTime.name
                prayerTimeText.text = prayerTime.time
                jamaatTimeText.visibility = View.GONE
            }

            val context = itemView.context
            if (prayerTime.isNext) {
                container.setBackgroundResource(R.drawable.bg_next_prayer)
                activeIndicator.visibility = View.VISIBLE
                prayerName.setTextColor(ContextCompat.getColor(context, R.color.gold))
                prayerTimeText.setTextColor(ContextCompat.getColor(context, R.color.gold))
            } else {
                container.setBackgroundResource(R.drawable.bg_card_rounded)
                activeIndicator.visibility = View.GONE
                prayerName.setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                prayerTimeText.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            }
        }
    }
}
