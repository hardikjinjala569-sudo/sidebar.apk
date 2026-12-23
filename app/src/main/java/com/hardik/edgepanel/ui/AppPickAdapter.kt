package com.hardik.edgepanel.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.hardik.edgepanel.AppInfo
import com.hardik.edgepanel.InstalledApps
import com.hardik.edgepanel.databinding.ItemAppPickBinding

/**
 * App list with a checkbox per row, used by the sidebar, floating window and app lock screens.
 */
class AppPickAdapter(private val onToggle: (String, Boolean) -> Unit) :
    RecyclerView.Adapter<AppPickAdapter.Holder>() {

    private val items = ArrayList<AppInfo>()
    private val selected = HashSet<String>()

    fun submit(apps: List<AppInfo>, chosen: Set<String>) {
        items.clear()
        items.addAll(apps)
        selected.clear()
        selected.addAll(chosen)
        notifyDataSetChanged()
    }

    fun selected(): Set<String> = HashSet(selected)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemAppPickBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val app = items[position]
        holder.binding.tvLabel.text = app.label
        holder.binding.ivIcon.setImageDrawable(InstalledApps.icon(holder.binding.root.context, app.pkg))
        holder.binding.cbSelect.setOnCheckedChangeListener(null)
        holder.binding.cbSelect.isChecked = selected.contains(app.pkg)
        holder.binding.cbSelect.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) selected.add(app.pkg) else selected.remove(app.pkg)
            onToggle(app.pkg, isChecked)
        }
        holder.binding.root.setOnClickListener {
            holder.binding.cbSelect.isChecked = !holder.binding.cbSelect.isChecked
        }
    }

    class Holder(val binding: ItemAppPickBinding) : RecyclerView.ViewHolder(binding.root)
}
