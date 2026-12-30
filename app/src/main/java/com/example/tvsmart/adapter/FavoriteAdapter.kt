package com.example.tvsmart.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.tvsmart.R
import com.example.tvsmart.db.FavoriteEntity

class FavoriteAdapter(
    private val onItemClick: (FavoriteEntity) -> Unit,
    private val onItemLongClick: (FavoriteEntity) -> Unit
) : ListAdapter<FavoriteEntity, FavoriteAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_continue_watching, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivPoster: ImageView = itemView.findViewById(R.id.iv_poster)
        private val tvTitle: TextView = itemView.findViewById(R.id.tv_title)
        private val tvType: TextView = itemView.findViewById(R.id.tv_type)
        private val pbProgress = itemView.findViewById<android.widget.ProgressBar>(R.id.pb_progress)

        init {
            // Resalta la tarjeta que tiene el foco del control remoto.
            itemView.setOnFocusChangeListener { v, hasFocus ->
                val scale = if (hasFocus) 1.08f else 1f
                v.animate().scaleX(scale).scaleY(scale).setDuration(150L).start()
                v.elevation = if (hasFocus) 8f else 0f
            }
        }

        fun bind(item: FavoriteEntity) {
            tvTitle.text = item.title
            tvType.text = when (item.mediaType) {
                "channel" -> "TV"
                "movie" -> "PELÍCULA"
                "series" -> "SERIE"
                else -> item.mediaType.uppercase()
            }
            pbProgress.visibility = View.GONE

            if (!item.posterUrl.isNullOrEmpty()) {
                Glide.with(itemView).load(item.posterUrl)
                    .placeholder(R.drawable.ic_tv)
                    .into(ivPoster)
            } else {
                ivPoster.setImageResource(R.drawable.ic_tv)
            }

            itemView.setOnClickListener { onItemClick(item) }
            itemView.setOnLongClickListener { onItemLongClick(item); true }
        }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<FavoriteEntity>() {
            override fun areItemsTheSame(a: FavoriteEntity, b: FavoriteEntity) = a.id == b.id
            override fun areContentsTheSame(a: FavoriteEntity, b: FavoriteEntity) = a == b
        }
    }
}
