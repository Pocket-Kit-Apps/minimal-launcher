package io.github.pocketkitapps.minimal.ui

import android.graphics.Bitmap
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import io.github.pocketkitapps.minimal.R

data class AppRow(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val icon: Bitmap? = null,
)

class AppRowAdapter(
    private val onClick: (AppRow) -> Unit,
    private val onLongClick: (AppRow, View) -> Unit,
) : RecyclerView.Adapter<AppRowAdapter.Holder>() {

    private val items = mutableListOf<AppRow>()

    fun submit(next: List<AppRow>) {
        items.clear()
        items.addAll(next)
        notifyDataSetChanged()
    }

    fun updateIcon(id: String, icon: Bitmap) {
        val index = items.indexOfFirst { it.id == id }
        if (index < 0) return
        items[index] = items[index].copy(icon = icon)
        notifyItemChanged(index)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_app_row, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class Holder(view: View) : RecyclerView.ViewHolder(view) {
        private val icon: ImageView = view.findViewById(R.id.icon)
        private val title: TextView = view.findViewById(R.id.title)
        private val subtitle: TextView = view.findViewById(R.id.subtitle)

        fun bind(row: AppRow) {
            title.text = row.title
            if (row.subtitle.isNullOrBlank()) {
                subtitle.visibility = View.GONE
            } else {
                subtitle.visibility = View.VISIBLE
                subtitle.text = row.subtitle
            }
            if (row.icon != null) {
                icon.setImageBitmap(row.icon)
            } else {
                icon.setImageDrawable(null)
            }
            itemView.setOnClickListener { onClick(row) }
            itemView.setOnLongClickListener {
                onLongClick(row, it)
                true
            }
        }
    }
}
