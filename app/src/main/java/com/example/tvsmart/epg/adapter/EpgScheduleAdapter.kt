package com.example.tvsmart.epg.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.tvsmart.R
import com.example.tvsmart.epg.model.EpgProgramItem

class EpgScheduleAdapter(
    private val programs: List<EpgProgramItem>,
    private val onProgramClick: (EpgProgramItem) -> Unit
) : RecyclerView.Adapter<EpgScheduleAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTime: TextView = itemView.findViewById(R.id.tv_schedule_time)
        val tvBadge: TextView = itemView.findViewById(R.id.tv_schedule_badge)
        val tvTitle: TextView = itemView.findViewById(R.id.tv_schedule_title)
        val tvDesc: TextView = itemView.findViewById(R.id.tv_schedule_desc)
        val pbProgress: ProgressBar = itemView.findViewById(R.id.pb_schedule_progress)

        init {
            itemView.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos in programs.indices) {
                    onProgramClick(programs[pos])
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_epg_schedule, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = programs[position]

        holder.tvTime.text = item.formattedTimeRange
        holder.tvTitle.text = item.title
        holder.tvDesc.text = item.description ?: "Sin descripción disponible para este programa."

        when {
            item.isCurrent -> {
                holder.tvBadge.text = holder.itemView.context.getString(R.string.live_indicator)
                holder.tvBadge.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.accent_primary))
                holder.tvBadge.visibility = View.VISIBLE
                holder.pbProgress.visibility = View.VISIBLE
                holder.pbProgress.progress = item.progressPercent
            }
            item.isFuture -> {
                holder.tvBadge.text = "PRÓXIMO"
                holder.tvBadge.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.text_secondary))
                holder.tvBadge.visibility = View.VISIBLE
                holder.pbProgress.visibility = View.GONE
            }
            else -> {
                holder.tvBadge.text = "EMITIDO"
                holder.tvBadge.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.text_dim))
                holder.tvBadge.visibility = View.VISIBLE
                holder.pbProgress.visibility = View.GONE
            }
        }
    }

    override fun getItemCount(): Int = programs.size
}
