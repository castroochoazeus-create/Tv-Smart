package com.example.tvsmart.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.tvsmart.R
import com.example.tvsmart.xtream.model.XtreamCategory

class LiveCategoryAdapter(
    private var categories: List<XtreamCategory>,
    private var selectedCategoryId: String,
    private val onCategorySelected: (XtreamCategory) -> Unit,
    private val onCategoryFocused: ((XtreamCategory) -> Unit)? = null
) : RecyclerView.Adapter<LiveCategoryAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val container: View = itemView.findViewById(R.id.live_category_container)
        val name: TextView = itemView.findViewById(R.id.live_category_name)

        init {
            container.setOnClickListener {
                val position = bindingAdapterPosition
                if (position in categories.indices) {
                    onCategorySelected(categories[position])
                }
            }
            if (onCategoryFocused != null) {
                container.setOnFocusChangeListener { _, hasFocus ->
                    if (hasFocus) {
                        val position = bindingAdapterPosition
                        if (position in categories.indices) {
                            onCategoryFocused.invoke(categories[position])
                        }
                    }
                }
            }
        }
    }

    fun setCategories(items: List<XtreamCategory>, selectedId: String) {
        categories = items
        selectedCategoryId = selectedId
        notifyDataSetChanged()
    }

    fun updateSelectedCategory(selectedId: String) {
        if (selectedCategoryId == selectedId) return
        val previous = categories.indexOfFirst { it.id == selectedCategoryId }
        selectedCategoryId = selectedId
        val current = categories.indexOfFirst { it.id == selectedId }
        if (previous >= 0) notifyItemChanged(previous)
        if (current >= 0) notifyItemChanged(current)
    }

    fun indexOf(categoryId: String?): Int =
        categories.indexOfFirst { it.id == categoryId }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_live_category, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val category = categories[position]
        holder.name.text = category.name
        holder.container.isSelected = category.id == selectedCategoryId
    }

    override fun getItemCount(): Int = categories.size
}
