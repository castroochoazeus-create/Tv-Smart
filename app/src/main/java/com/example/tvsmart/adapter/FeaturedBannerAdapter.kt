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

/**
 * Tarjetas destacadas de Películas y Series en el menú principal.
 * Mantiene el mismo diseño limpio de póster que el catálogo de Explorar.
 */
class FeaturedBannerAdapter(
    private val onItemClick: (MediaItemModel) -> Unit,
    private val onItemFocused: ((MediaItemModel) -> Unit)? = null
) : RecyclerView.Adapter<FeaturedBannerAdapter.ViewHolder>() {

    private val items = mutableListOf<MediaItemModel>()

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val container: View = itemView.findViewById(R.id.featured_card)
        val ivPoster: ImageView = itemView.findViewById(R.id.iv_featured_poster)
        val tvRating: TextView? = itemView.findViewById(R.id.tv_featured_rating)
        val tvType: TextView = itemView.findViewById(R.id.tv_featured_type)
        val tvTitle: TextView = itemView.findViewById(R.id.tv_featured_title)

        init {
            container.setOnClickListener {
                val position = bindingAdapterPosition
                if (position in items.indices) onItemClick(items[position])
            }
            container.setOnFocusChangeListener { v, hasFocus ->
                val scale = if (hasFocus) 1.04f else 1f
                v.animate().scaleX(scale).scaleY(scale).setDuration(150L).start()
                v.elevation = if (hasFocus) 8f else 0f
                if (hasFocus) {
                    val position = bindingAdapterPosition
                    if (position in items.indices) onItemFocused?.invoke(items[position])
                }
            }
        }
    }

    fun setItems(newItems: List<MediaItemModel>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    /** Reemplaza un elemento por su versión con más información (mismo id). */
    fun updateItem(updated: MediaItemModel) {
        val index = items.indexOfFirst { it.id == updated.id && it.isSeries == updated.isSeries }
        if (index < 0) return
        items[index] = updated
        notifyItemChanged(index)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_featured_banner, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.itemView.scaleX = 1f
        holder.itemView.scaleY = 1f
        holder.itemView.elevation = 0f

        holder.tvTitle.text = item.title

        val rating = item.rating.trim()
        if (holder.tvRating != null) {
            holder.tvRating.text = rating
            holder.tvRating.visibility = if (rating.isBlank()) View.GONE else View.VISIBLE
        }

        holder.tvType.text = if (item.isSeries) "SERIE" else "PELI"

        val context = holder.itemView.context
        if (!item.posterUrl.isNullOrBlank()) {
            Glide.with(context)
                .load(item.posterUrl)
                .centerCrop()
                .into(holder.ivPoster)
        } else {
            Glide.with(context).clear(holder.ivPoster)
            holder.ivPoster.setImageDrawable(null)
        }
    }

    override fun getItemCount(): Int = items.size
}
