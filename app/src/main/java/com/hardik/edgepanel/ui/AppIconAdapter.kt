package com.hardik.edgepanel.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.hardik.edgepanel.AppInfo
import com.hardik.edgepanel.InstalledApps
import com.hardik.edgepanel.databinding.ItemAppIconBinding

/**
 * Grid of app icons used inside the floating window panel.
 */
class AppIconAdapter(private val onClick: (String) -> Unit) :
    RecyclerView.Adapter<AppIconAdapter.Holder>() {

    private val items = ArrayList<AppInfo>()

    fun submit(apps: List<AppInfo>) {
        items.clear()
        items.addAll(apps)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemAppIconBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val app = items[position]
        holder.binding.tvLabel.text = app.label
        holder.binding.ivIcon.setImageDrawable(InstalledApps.icon(holder.binding.root.context, app.pkg))
        holder.binding.root.setOnClickListener { onClick(app.pkg) }
    }

    class Holder(val binding: ItemAppIconBinding) : RecyclerView.ViewHolder(binding.root)
}
