package com.example.tvsmart.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.tvsmart.R
import com.example.tvsmart.model.ChannelItem

/**
 * Tarjetas verticales (póster) del catálogo de Películas y Series. Usa el mismo estilo
 * visual que las tarjetas de "Quizás te guste" de la pantalla de detalles.
 */
class CatalogPosterAdapter(
    private var items: List<ChannelItem> = emptyList(),
    private val onItemClick: (ChannelItem) -> Unit,
    private val onItemLongClick: ((ChannelItem) -> Unit)? = null,
    private val onItemFocused: ((ChannelItem) -> Unit)? = null
) : RecyclerView.Adapter<CatalogPosterAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val container: View = itemView.findViewById(R.id.catalog_card_container)
        val ivPoster: ImageView = itemView.findViewById(R.id.iv_catalog_poster)
        val tvRating: TextView = itemView.findViewById(R.id.tv_catalog_rating)
        val tvBadge: TextView = itemView.findViewById(R.id.tv_catalog_badge)
        val tvTitle: TextView = itemView.findViewById(R.id.tv_catalog_title)

        init {
            container.setOnClickListener {
                val position = bindingAdapterPosition
                if (position in items.indices) onItemClick(items[position])
            }
            if (onItemLongClick != null) {
                container.setOnLongClickListener {
                    val position = bindingAdapterPosition
                    if (position in items.indices) {
                        onItemLongClick.invoke(items[position])
                        true
                    } else {
                        false
                    }
                }
            }
            container.setOnFocusChangeListener { view, hasFocus ->
                val scale = if (hasFocus) 1.04f else 1f
                view.animate().scaleX(scale).scaleY(scale).setDuration(150L).start()
                view.elevation = if (hasFocus) 8f else 0f
                if (hasFocus) {
                    val position = bindingAdapterPosition
                    if (position in items.indices) onItemFocused?.invoke(items[position])
                }
            }
        }
    }

    fun setItems(newItems: List<ChannelItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_catalog_card, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.itemView.scaleX = 1f
        holder.itemView.scaleY = 1f
        holder.itemView.elevation = 0f

        holder.tvTitle.text = item.name

        val rating = item.rating.orEmpty().trim()
        holder.tvRating.text = rating
        holder.tvRating.visibility = if (rating.isBlank()) View.GONE else View.VISIBLE

        holder.tvBadge.text = if (item.categoryId == ChannelItem.TYPE_SERIES) "SERIE" else "PELI"

        if (!item.logoUrl.isNullOrBlank()) {
            Glide.with(holder.itemView.context)
                .load(item.logoUrl)
                .centerCrop()
                .into(holder.ivPoster)
        } else {
            Glide.with(holder.itemView.context).clear(holder.ivPoster)
            holder.ivPoster.setImageDrawable(null)
        }
    }

    override fun getItemCount(): Int = items.size
}
