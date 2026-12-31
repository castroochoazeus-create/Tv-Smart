package com.example.tvsmart.adapter

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.tvsmart.R
import com.example.tvsmart.model.ChannelItem
import com.example.tvsmart.util.ThemeManager

class ChannelAdapter(
    private var channels: List<ChannelItem>,
    private val onChannelSelected: (ChannelItem) -> Unit,
    private val onChannelLongClick: ((ChannelItem) -> Unit)? = null,
    private val onChannelFocused: ((ChannelItem) -> Unit)? = null,
    private val rowHeightDp: Int = 0
) : RecyclerView.Adapter<ChannelAdapter.ViewHolder>() {

    var selectedChannelId: String? = null
    private var showLogos: Boolean? = null

    /**
     * Vista a la que va el foco al pulsar ◄ sobre un canal (p. ej. el reproductor central).
     * Antes cada fila apuntaba a sí misma y el foco quedaba atrapado en la lista.
     */
    var nextFocusLeftId: Int = View.NO_ID

    fun updateSelectedChannel(channelId: String) {
        val oldId = selectedChannelId
        if (oldId == channelId) return
        selectedChannelId = channelId
        val oldPos = channels.indexOfFirst { it.id == oldId }
        val newPos = channels.indexOfFirst { it.id == channelId }
        if (oldPos != -1) notifyItemChanged(oldPos)
        if (newPos != -1) notifyItemChanged(newPos)
    }

    fun setChannels(newChannels: List<ChannelItem>) {
        this.channels = newChannels
        showLogos = null
        notifyDataSetChanged()
    }

    fun indexOf(channelId: String?): Int = channels.indexOfFirst { it.id == channelId }

    fun getItem(position: Int): ChannelItem? = channels.getOrNull(position)

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val container: View = itemView.findViewById(R.id.channel_item_container)
        val logoFrame: FrameLayout = itemView.findViewById(R.id.channel_logo_frame)
        val logoImg: ImageView = itemView.findViewById(R.id.channel_logo_img)
        val logoText: TextView = itemView.findViewById(R.id.channel_logo_text)
        val channelName: TextView = itemView.findViewById(R.id.channel_name)
        val playingIndicator: ImageView = itemView.findViewById(R.id.channel_playing_indicator)

        init {
            container.setOnClickListener {
                val position = bindingAdapterPosition
                if (position in channels.indices) {
                    val channel = channels[position]
                    updateSelectedChannel(channel.id)
                    onChannelSelected(channel)
                }
            }
            if (onChannelLongClick != null) {
                container.setOnLongClickListener {
                    val position = bindingAdapterPosition
                    if (position in channels.indices) {
                        onChannelLongClick.invoke(channels[position])
                        true
                    } else {
                        false
                    }
                }
            }
            if (onChannelFocused != null) {
                container.setOnFocusChangeListener { _, hasFocus ->
                    if (hasFocus) {
                        val position = bindingAdapterPosition
                        if (position in channels.indices) {
                            onChannelFocused.invoke(channels[position])
                        }
                    }
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_channel, parent, false)
        val itemH = resolveRowHeight(parent)
        if (itemH > 0) {
            view.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                itemH
            )
        }
        return ViewHolder(view).also { it.container.nextFocusLeftId = nextFocusLeftId }
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val parent = holder.itemView.parent as? ViewGroup
        if (parent != null) {
            val itemH = resolveRowHeight(parent)
            if (itemH > 0 && holder.itemView.layoutParams.height != itemH) {
                holder.itemView.layoutParams.height = itemH
            }
        }
        val channel = channels[position]
        // La calificación se muestra aparte; ya no se guarda dentro del nombre.
        holder.channelName.text = if (!channel.rating.isNullOrBlank()) {
            "${channel.name}  ★ ${channel.rating}"
        } else {
            channel.name
        }
        holder.logoText.text = channel.badgeText

        // Apply custom badge background color
        val badgeBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 6f * holder.itemView.resources.displayMetrics.density
            try {
                setColor(Color.parseColor(channel.badgeColorHex))
            } catch (_: Exception) {
                setColor(ContextCompat.getColor(holder.itemView.context, R.color.badge_granja))
            }
        }
        holder.logoFrame.background = badgeBg

        // Load channel logo from remote URL if available, else show badge text
        val logosEnabled = showLogos ?: ThemeManager.showChannelLogos(holder.itemView.context).also { showLogos = it }
        if (logosEnabled && !channel.logoUrl.isNullOrBlank()) {
            holder.logoImg.visibility = View.VISIBLE
            holder.logoText.visibility = View.GONE
            Glide.with(holder.itemView.context)
                .load(channel.logoUrl)
                .override(160, 160)
                .centerInside()
                .into(holder.logoImg)
        } else {
            Glide.with(holder.itemView.context).clear(holder.logoImg)
            holder.logoImg.visibility = View.GONE
            holder.logoText.visibility = View.VISIBLE
        }

        val isPlaying = channel.id == selectedChannelId
        holder.container.isSelected = isPlaying
        holder.playingIndicator.visibility = if (isPlaying) View.VISIBLE else View.GONE
    }

    /**
     * Altura de fila para que se vean exactamente [VISIBLE_ROWS] filas.
     * La lista de canales está configurada para mostrar 8 filas (8 x 44dp = 352dp).
     */
    private fun resolveRowHeight(parent: ViewGroup): Int {
        if (parent.height <= 0) return 0
        val density = parent.context.resources.displayMetrics.density
        if (rowHeightDp > 0) return (rowHeightDp * density).toInt()
        val minH = (MIN_ROW_DP * density).toInt()
        val maxH = (MAX_ROW_DP * density).toInt()
        return (parent.height / VISIBLE_ROWS).coerceIn(minH, maxH)
    }

    override fun getItemCount(): Int = channels.size

    companion object {
        private const val VISIBLE_ROWS = 8
        private const val MIN_ROW_DP = 38
        private const val MAX_ROW_DP = 48
    }
}
