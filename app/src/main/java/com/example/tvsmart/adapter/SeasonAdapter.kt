package com.example.tvsmart.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.tvsmart.R

class SeasonAdapter(
    private val seasons: List<String>,
    private val onSeasonSelected: (String) -> Unit
) : RecyclerView.Adapter<SeasonAdapter.ViewHolder>() {

    var selectedIndex = 0

    fun updateSelection(index: Int) {
        val old = selectedIndex
        selectedIndex = index
        notifyItemChanged(old)
        notifyItemChanged(selectedIndex)
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val container: View = itemView.findViewById(R.id.season_container)
        val tvSeasonName: TextView = itemView.findViewById(R.id.tv_season_name)

        init {
            container.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos in seasons.indices) {
                    updateSelection(pos)
                    onSeasonSelected(seasons[pos])
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_season, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val season = seasons[position]
        val isSelected = position == selectedIndex
        holder.container.isSelected = isSelected
        holder.tvSeasonName.text = "Temporada $season"
    }

    override fun getItemCount(): Int = seasons.size
}
