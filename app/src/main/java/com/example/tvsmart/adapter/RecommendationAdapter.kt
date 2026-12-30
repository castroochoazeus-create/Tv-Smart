package com.example.tvsmart.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.tvsmart.R
import com.example.tvsmart.model.MediaItemModel

class RecommendationAdapter(
    private val items: List<MediaItemModel>,
    private val onItemClick: (MediaItemModel) -> Unit,
    private val onItemFocused: ((MediaItemModel, Boolean) -> Unit)? = null
) : RecyclerView.Adapter<RecommendationAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivPoster: ImageView = itemView.findViewById(R.id.iv_poster)
        val tvRating: TextView = itemView.findViewById(R.id.tv_poster_rating)
        val tvCc: TextView = itemView.findViewById(R.id.tv_poster_cc)
        val tvTitle: TextView = itemView.findViewById(R.id.tv_poster_title)

        init {
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position in items.indices) {
                    onItemClick(items[position])
                }
            }
            itemView.setOnFocusChangeListener { view, hasFocus ->
                val scale = if (hasFocus) 1.04f else 1f
                view.animate().scaleX(scale).scaleY(scale).setDuration(150L).start()
                view.elevation = if (hasFocus) 8f else 0f
                val position = bindingAdapterPosition
                if (position in items.indices) {
                    onItemFocused?.invoke(items[position], hasFocus)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recommendation_card, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.itemView.scaleX = 1f
        holder.itemView.scaleY = 1f
        holder.itemView.elevation = 0f
        holder.tvTitle.text = item.title
        holder.tvRating.text = item.rating
        holder.tvCc.visibility = if (item.hasCc) View.VISIBLE else View.GONE

        if (!item.posterUrl.isNullOrBlank()) {
            Glide.with(holder.itemView.context)
                .load(item.posterUrl)
                .centerCrop()
                .into(holder.ivPoster)
        } else {
            Glide.with(holder.itemView.context).clear(holder.ivPoster)
            holder.ivPoster.setImageDrawable(null)
        }
    }

    override fun getItemCount(): Int = items.size
}
