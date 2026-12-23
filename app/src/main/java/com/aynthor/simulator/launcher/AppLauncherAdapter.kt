package com.aynthor.simulator.launcher

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.aynthor.simulator.R

sealed class DrawerItem {
    data class Folder(val name: String, val apps: List<AppInfo>) : DrawerItem()
    data class App(val app: AppInfo) : DrawerItem()
}

class AppLauncherAdapter(
    private val onAppClick: (AppInfo) -> Unit,
    private val onFolderClick: (String) -> Unit,
    private val onAppLongClick: ((AppInfo) -> Unit)? = null,
    private val onFolderLongClick: ((String) -> Unit)? = null,
    private val onSelectionChanged: ((Int) -> Unit)? = null
) : RecyclerView.Adapter<AppLauncherAdapter.AppViewHolder>() {

    private val items = mutableListOf<DrawerItem>()
    private val checkedPackages = LinkedHashSet<String>()

    var multiSelectMode: Boolean = false
        private set

    var selectedPosition: Int = -1
        private set

    var isLightTheme: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                notifyDataSetChanged()
            }
        }

    fun enterMultiSelect(initialPackage: String? = null) {
        multiSelectMode = true
        checkedPackages.clear()
        if (!initialPackage.isNullOrBlank()) {
            checkedPackages.add(initialPackage)
        }
        notifyDataSetChanged()
        onSelectionChanged?.invoke(checkedPackages.size)
    }

    fun exitMultiSelect() {
        if (!multiSelectMode && checkedPackages.isEmpty()) return
        multiSelectMode = false
        checkedPackages.clear()
        notifyDataSetChanged()
        onSelectionChanged?.invoke(0)
    }

    fun togglePackageSelection(packageName: String) {
        if (!multiSelectMode) return
        if (!checkedPackages.add(packageName)) {
            checkedPackages.remove(packageName)
        }
        var updatedAny = false
        for (i in items.indices) {
            val item = items[i]
            if (item is DrawerItem.App && item.app.packageName == packageName) {
                notifyItemChanged(i)
                updatedAny = true
            }
        }
        if (!updatedAny) {
            notifyDataSetChanged()
        }
        onSelectionChanged?.invoke(checkedPackages.size)
    }

    fun toggleSelectAllVisible() {
        if (!multiSelectMode) return
        val visiblePkgs = items.filterIsInstance<DrawerItem.App>().map { it.app.packageName }
        val allVisibleSelected = visiblePkgs.isNotEmpty() && visiblePkgs.all { checkedPackages.contains(it) }
        if (allVisibleSelected) {
            checkedPackages.removeAll(visiblePkgs.toSet())
        } else {
            checkedPackages.addAll(visiblePkgs)
        }
        notifyDataSetChanged()
        onSelectionChanged?.invoke(checkedPackages.size)
    }

    fun isAllVisibleSelected(): Boolean {
        val visibleApps = items.filterIsInstance<DrawerItem.App>()
        return visibleApps.isNotEmpty() && visibleApps.all { checkedPackages.contains(it.app.packageName) }
    }

    fun getSelectedPackages(): List<String> = checkedPackages.toList()

    fun getSelectedCount(): Int = checkedPackages.size

    fun submitList(newItems: List<DrawerItem>) {
        items.clear()
        items.addAll(newItems)
        if (selectedPosition >= items.size) {
            selectedPosition = if (items.isEmpty()) -1 else items.size - 1
        }
        notifyDataSetChanged()
    }

    fun setSelectedPosition(pos: Int) {
        val clamped = when {
            items.isEmpty() -> -1
            pos < 0 -> 0
            pos >= items.size -> items.size - 1
            else -> pos
        }
        if (clamped != selectedPosition) {
            val prev = selectedPosition
            selectedPosition = clamped
            if (prev in items.indices) notifyItemChanged(prev)
            if (clamped in items.indices) notifyItemChanged(clamped)
        }
    }

    fun getSelectedItem(): DrawerItem? {
        return if (selectedPosition in items.indices) items[selectedPosition] else items.firstOrNull()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app_grid, parent, false)
        return AppViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val item = items[position]
        val isChecked = multiSelectMode && item is DrawerItem.App && checkedPackages.contains(item.app.packageName)
        holder.bind(item, position == selectedPosition, isChecked)
    }

    override fun getItemCount(): Int = items.size

    private val accentColor = Color.parseColor("#4C9AFF")
    private val textDark = Color.parseColor("#18181B")
    private val textLight = Color.parseColor("#F0F0F5")
    private val itemHighlightBgLight = Color.parseColor("#DBEAFE")
    private val itemHighlightBgDark = Color.parseColor("#1E3A5F")
    private val itemBgLight = Color.parseColor("#E4E4E7")
    private val itemBgDark = Color.parseColor("#1A1A22")
    private val itemStrokeLight = Color.parseColor("#D4D4D8")
    private val itemStrokeDark = Color.parseColor("#2A2A35")
    private val badgeUncheckedBgLight = Color.parseColor("#22000000")
    private val badgeUncheckedBgDark = Color.parseColor("#33000000")
    private val badgeUncheckedStrokeLight = Color.parseColor("#71717A")
    private val badgeUncheckedStrokeDark = Color.parseColor("#88FFFFFF")
    private val folderPreviewBgLight = Color.parseColor("#D4D4DF")
    private val folderPreviewBgDark = Color.parseColor("#282838")
    private val folderPreviewStrokeLight = Color.parseColor("#B4B4C4")
    private val folderPreviewStrokeDark = Color.parseColor("#44445C")

    inner class AppViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val iconView: ImageView = itemView.findViewById(R.id.appIcon)
        private val folderPreviewGrid: LinearLayout = itemView.findViewById(R.id.folderPreviewGrid)
        private val miniIcons: List<ImageView> = listOf(
            itemView.findViewById(R.id.folderMini1),
            itemView.findViewById(R.id.folderMini2),
            itemView.findViewById(R.id.folderMini3),
            itemView.findViewById(R.id.folderMini4)
        )
        private val labelView: TextView = itemView.findViewById(R.id.appLabel)
        private val badgeView: TextView = itemView.findViewById(R.id.appSelectBadge)

        fun bind(item: DrawerItem, isFocusSelected: Boolean, isChecked: Boolean) {
            labelView.setTextColor(if (isLightTheme) textDark else textLight)

            when (item) {
                is DrawerItem.App -> bindApp(item.app, isFocusSelected, isChecked)
                is DrawerItem.Folder -> bindFolder(item, isFocusSelected)
            }
        }

        private fun bindApp(app: AppInfo, isFocusSelected: Boolean, isChecked: Boolean) {
            iconView.visibility = View.VISIBLE
            folderPreviewGrid.visibility = View.GONE
            iconView.setImageDrawable(app.icon)
            labelView.text = app.label
            itemView.alpha = 1f

            val highlighted = if (multiSelectMode) isChecked else isFocusSelected
            val bg = GradientDrawable().apply {
                cornerRadius = 18f
                if (highlighted) {
                    setColor(if (isLightTheme) itemHighlightBgLight else itemHighlightBgDark)
                    setStroke(4, accentColor)
                } else {
                    setColor(if (isLightTheme) itemBgLight else itemBgDark)
                    setStroke(1, if (isLightTheme) itemStrokeLight else itemStrokeDark)
                }
            }
            itemView.background = bg

            if (multiSelectMode) {
                badgeView.visibility = View.VISIBLE
                val badgeBg = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    if (isChecked) {
                        setColor(accentColor)
                    } else {
                        setColor(if (isLightTheme) badgeUncheckedBgLight else badgeUncheckedBgDark)
                        setStroke(3, if (isLightTheme) badgeUncheckedStrokeLight else badgeUncheckedStrokeDark)
                    }
                }
                badgeView.background = badgeBg
                badgeView.text = if (isChecked) "✓" else ""
            } else {
                badgeView.visibility = View.GONE
            }

            itemView.isFocusable = true
            itemView.isFocusableInTouchMode = false

            itemView.setOnClickListener {
                if (multiSelectMode) {
                    togglePackageSelection(app.packageName)
                } else {
                    onAppClick(app)
                }
            }

            itemView.setOnLongClickListener {
                if (multiSelectMode) {
                    togglePackageSelection(app.packageName)
                    true
                } else {
                    onAppLongClick?.invoke(app)
                    onAppLongClick != null
                }
            }

            itemView.setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_UP &&
                    (keyCode == KeyEvent.KEYCODE_BUTTON_A ||
                        keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                        keyCode == KeyEvent.KEYCODE_ENTER)
                ) {
                    if (multiSelectMode) {
                        togglePackageSelection(app.packageName)
                    } else {
                        onAppClick(app)
                    }
                    true
                } else {
                    false
                }
            }
        }

        private fun bindFolder(folder: DrawerItem.Folder, isFocusSelected: Boolean) {
            iconView.visibility = View.GONE
            folderPreviewGrid.visibility = View.VISIBLE
            labelView.text = folder.name
            badgeView.visibility = View.GONE
            itemView.alpha = if (multiSelectMode) 0.45f else 1f

            val previewBg = GradientDrawable().apply {
                cornerRadius = 22f
                if (isLightTheme) {
                    setColor(folderPreviewBgLight)
                    setStroke(2, folderPreviewStrokeLight)
                } else {
                    setColor(folderPreviewBgDark)
                    setStroke(2, folderPreviewStrokeDark)
                }
            }
            folderPreviewGrid.background = previewBg

            for (i in miniIcons.indices) {
                if (i < folder.apps.size) {
                    miniIcons[i].setImageDrawable(folder.apps[i].icon)
                    miniIcons[i].visibility = View.VISIBLE
                } else {
                    miniIcons[i].setImageDrawable(null)
                    miniIcons[i].visibility = View.INVISIBLE
                }
            }

            val highlighted = !multiSelectMode && isFocusSelected
            val bg = GradientDrawable().apply {
                cornerRadius = 18f
                if (highlighted) {
                    setColor(if (isLightTheme) itemHighlightBgLight else itemHighlightBgDark)
                    setStroke(4, accentColor)
                } else {
                    setColor(if (isLightTheme) itemBgLight else itemBgDark)
                    setStroke(1, if (isLightTheme) itemStrokeLight else itemStrokeDark)
                }
            }
            itemView.background = bg

            itemView.isFocusable = true
            itemView.isFocusableInTouchMode = false

            itemView.setOnClickListener {
                if (!multiSelectMode) {
                    onFolderClick(folder.name)
                }
            }

            itemView.setOnLongClickListener {
                if (!multiSelectMode && onFolderLongClick != null) {
                    onFolderLongClick.invoke(folder.name)
                    true
                } else {
                    false
                }
            }

            itemView.setOnKeyListener { _, keyCode, event ->
                if (!multiSelectMode &&
                    event.action == KeyEvent.ACTION_UP &&
                    (keyCode == KeyEvent.KEYCODE_BUTTON_A ||
                        keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                        keyCode == KeyEvent.KEYCODE_ENTER)
                ) {
                    onFolderClick(folder.name)
                    true
                } else {
                    false
                }
            }
        }
    }
}
