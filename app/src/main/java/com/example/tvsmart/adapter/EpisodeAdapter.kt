package com.example.tvsmart.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.tvsmart.R
import com.example.tvsmart.model.EpisodeModel

class EpisodeAdapter(
    private val episodes: List<EpisodeModel>,
    private val onEpisodeSelected: (EpisodeModel) -> Unit,
    private val watchedEpisodes: Set<Int> = emptySet()
) : RecyclerView.Adapter<EpisodeAdapter.ViewHolder>() {

    var selectedIndex = 0

    fun updateSelection(index: Int) {
        val old = selectedIndex
        selectedIndex = index
        notifyItemChanged(old)
        notifyItemChanged(selectedIndex)
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val container: View = itemView.findViewById(R.id.episode_container)
        val ivPlay: ImageView = itemView.findViewById(R.id.iv_episode_play)
        val tvNumber: TextView = itemView.findViewById(R.id.tv_episode_number)

        init {
            container.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos in episodes.indices) {
                    updateSelection(pos)
                    onEpisodeSelected(episodes[pos])
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_episode, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val episode = episodes[position]
        val isSelected = position == selectedIndex
        val isWatched = watchedEpisodes.contains(episode.episodeNumber)
        holder.container.isSelected = isSelected

        if (isSelected) {
            holder.ivPlay.visibility = View.VISIBLE
            holder.tvNumber.visibility = View.GONE
        } else {
            holder.ivPlay.visibility = View.GONE
            holder.tvNumber.visibility = View.VISIBLE
            holder.tvNumber.text = episode.episodeNumber.toString()
        }

        holder.tvNumber.setTextColor(
            ContextCompat.getColor(
                holder.itemView.context,
                if (isWatched) R.color.accent_primary else R.color.white
            )
        )
    }

    override fun getItemCount(): Int = episodes.size
}
