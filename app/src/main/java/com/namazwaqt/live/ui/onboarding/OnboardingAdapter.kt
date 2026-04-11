package com.namazwaqt.live.ui.onboarding

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.namazwaqt.live.R

class OnboardingAdapter(
    private val titles: IntArray,
    private val descriptions: IntArray,
    private val images: IntArray
) : RecyclerView.Adapter<OnboardingAdapter.SlideViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SlideViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.fragment_onboarding_slide, parent, false)
        return SlideViewHolder(view)
    }

    override fun onBindViewHolder(holder: SlideViewHolder, position: Int) {
        holder.title.setText(titles[position])
        holder.description.setText(descriptions[position])
        holder.image.setImageResource(images[position])
    }

    override fun getItemCount(): Int = titles.size

    class SlideViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val image: ImageView = itemView.findViewById(R.id.slide_image)
        val title: TextView = itemView.findViewById(R.id.slide_title)
        val description: TextView = itemView.findViewById(R.id.slide_description)
    }
}
