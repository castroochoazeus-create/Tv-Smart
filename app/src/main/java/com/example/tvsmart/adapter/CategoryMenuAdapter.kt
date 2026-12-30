package com.example.tvsmart.adapter

import android.content.res.ColorStateList
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.tvsmart.R
import com.example.tvsmart.model.CategoryItem

class CategoryMenuAdapter(
    private val items: List<CategoryItem>,
    private val onCategorySelected: (CategoryItem) -> Unit
) : RecyclerView.Adapter<CategoryMenuAdapter.ViewHolder>() {

    var selectedPosition = 0
        private set

    /** Con el foco sobre el reproductor central el menú se reduce solo a sus iconos. */
    private var iconOnly = false
    private var recyclerView: RecyclerView? = null

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val container: LinearLayout = itemView.findViewById(R.id.menu_item_container)
        val icon: ImageView = itemView.findViewById(R.id.menu_icon)
        val title: TextView = itemView.findViewById(R.id.menu_title)

        init {
            container.setOnClickListener {
                val previous = selectedPosition
                selectedPosition = bindingAdapterPosition
                if (previous != RecyclerView.NO_POSITION) notifyItemChanged(previous)
                notifyItemChanged(selectedPosition)
                if (selectedPosition in items.indices) {
                    onCategorySelected(items[selectedPosition])
                }
            }
        }
    }

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        super.onAttachedToRecyclerView(recyclerView)
        this.recyclerView = recyclerView
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        this.recyclerView = null
    }

    /**
     * Activa o desactiva el modo compacto. Se actualizan solo las filas visibles para no
     * reciclar el RecyclerView mientras el foco está entrando o saliendo del menú.
     */
    fun setIconOnly(enabled: Boolean) {
        if (iconOnly == enabled) return
        iconOnly = enabled
        val rv = recyclerView ?: return
        val params = rv.layoutParams
        val targetWidth = rv.resources.getDimensionPixelSize(
            if (enabled) R.dimen.menu_icon_only_width else R.dimen.menu_expanded_width
        )
        if (params.width != targetWidth) {
            params.width = targetWidth
            rv.layoutParams = params
        }
        for (index in 0 until rv.childCount) {
            val holder = rv.getChildViewHolder(rv.getChildAt(index)) as? ViewHolder ?: continue
            applyLayoutMode(holder)
        }
    }

    private fun applyLayoutMode(holder: ViewHolder) {
        holder.title.visibility = if (iconOnly) View.GONE else View.VISIBLE
        // En modo icono el icono debe seguir pegado a la izquierda del menú: nunca centrarlo,
        // porque el menú mide 165dp y el reproductor empieza en 96dp, así que un icono
        // centrado acabaría justo encima del borde del reproductor.
        holder.container.gravity = Gravity.START or Gravity.CENTER_VERTICAL
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_menu, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.title.text = item.title
        holder.icon.setImageResource(item.iconResId)
        holder.container.isSelected = position == selectedPosition

        // Texto e iconos siempre en blanco para que resalten sobre el fondo del reproductor.
        holder.itemView.alpha = 1.0f
        holder.title.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.white))
        holder.icon.imageTintList = ColorStateList.valueOf(
            ContextCompat.getColor(holder.itemView.context, R.color.white)
        )

        applyLayoutMode(holder)
    }

    override fun getItemCount(): Int = items.size
}
