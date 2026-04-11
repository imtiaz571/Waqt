package com.namazwaqt.live.ui.map

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.namazwaqt.live.R
import com.namazwaqt.live.model.Mosque
import java.util.*

class MosqueListAdapter : ListAdapter<Mosque, MosqueListAdapter.MosqueViewHolder>(MosqueDiffCallback()) {

    private var listener: OnMosqueClickListener? = null

    interface OnMosqueClickListener {
        fun onMosqueClick(mosque: Mosque)
        fun onJamaatTimeClick(mosque: Mosque)
    }

    fun setOnMosqueClickListener(listener: OnMosqueClickListener?) {
        this.listener = listener
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MosqueViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_mosque, parent, false)
        return MosqueViewHolder(view)
    }

    override fun onBindViewHolder(holder: MosqueViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class MosqueDiffCallback : DiffUtil.ItemCallback<Mosque>() {
        override fun areItemsTheSame(oldItem: Mosque, newItem: Mosque): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Mosque, newItem: Mosque): Boolean {
            return oldItem.roadDistance == newItem.roadDistance &&
                    oldItem.duration == newItem.duration &&
                    oldItem.isLive == newItem.isLive &&
                    oldItem.name == newItem.name
        }
    }

    inner class MosqueViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val mosqueName: TextView = itemView.findViewById(R.id.mosque_name)
        private val mosqueAddress: TextView = itemView.findViewById(R.id.mosque_address)
        private val mosqueDistance: TextView = itemView.findViewById(R.id.mosque_distance)
        private val liveBadge: TextView = itemView.findViewById(R.id.live_badge)
        private val btnDirections: MaterialButton = itemView.findViewById(R.id.btn_directions)
        private val btnJamaatTimes: MaterialButton = itemView.findViewById(R.id.btn_jamaat_times)

        fun bind(mosque: Mosque) {
            mosqueName.text = mosque.name
            mosqueAddress.text = if (!mosque.address.isNullOrEmpty()) mosque.address else "Address not available"

            var distanceTxt = mosque.getFormattedDistance()
            if (mosque.duration > 0) {
                distanceTxt += " • ${mosque.getFormattedDuration()}"
            }
            mosqueDistance.text = distanceTxt

            liveBadge.visibility = if (mosque.isLive) View.VISIBLE else View.GONE

            btnDirections.setOnClickListener { v ->
                val gmmIntentUri = Uri.parse(
                    String.format(
                        Locale.US,
                        "google.navigation:q=%f,%f",
                        mosque.latitude, mosque.longitude
                    )
                )
                val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply {
                    setPackage("com.google.android.apps.maps")
                }

                if (mapIntent.resolveActivity(v.context.packageManager) != null) {
                    v.context.startActivity(mapIntent)
                } else {
                    val webUri = Uri.parse(
                        String.format(
                            Locale.US,
                            "https://www.google.com/maps/dir/?api=1&destination=%f,%f",
                            mosque.latitude, mosque.longitude
                        )
                    )
                    v.context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
                }
            }

            btnJamaatTimes.setOnClickListener {
                listener?.onJamaatTimeClick(mosque)
            }

            itemView.setOnClickListener {
                listener?.onMosqueClick(mosque)
            }
        }
    }
}
