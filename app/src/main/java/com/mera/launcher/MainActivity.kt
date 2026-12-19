package com.mera.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var gridView: GridView
    private lateinit var apps: List<ResolveInfo>
    private lateinit var adapter: AppGridAdapter
    private lateinit var modeSwitchBtn: Button

    private val prefsName = "launcher_prefs"
    private var iconSizeDp = 56
    private var gridColumns = 4
    private var showLabels = true
    private var isListMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        iconSizeDp = prefs.getInt("icon_size", 56)
        gridColumns = prefs.getInt("grid_columns", 4)
        showLabels = prefs.getBoolean("show_labels", true)
        isListMode = prefs.getBoolean("is_list_mode", false)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            setPadding(dpToPx(16), dpToPx(12), dpToPx(16), dpToPx(8))
        }

        modeSwitchBtn = Button(this).apply {
            text = if (isListMode) "▦ Grid" else "☰ List"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#333333"))
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dpToPx(8)
            }
            setOnClickListener { toggleLayoutMode() }
        }

        val settingsBtn = Button(this).apply {
            text = "⚙ Layout"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.DKGRAY)
            textSize = 13f
            setOnClickListener { showCustomizationDialog() }
        }

        topBar.addView(modeSwitchBtn)
        topBar.addView(settingsBtn)
        rootLayout.addView(topBar)

        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        apps = packageManager.queryIntentActivities(mainIntent, 0)
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }

        gridView = GridView(this).apply {
            numColumns = if (isListMode) 1 else gridColumns
            verticalSpacing = if (isListMode) dpToPx(6) else dpToPx(18)
            horizontalSpacing = dpToPx(8)
            setPadding(dpToPx(12), dpToPx(12), dpToPx(12), dpToPx(12))
            clipToPadding = false
        }

        adapter = AppGridAdapter()
        gridView.adapter = adapter

        gridView.setOnItemClickListener { _, _, position, _ ->
            val selectedApp = apps[position]
            val launchIntent = packageManager.getLaunchIntentForPackage(selectedApp.activityInfo.packageName)
            if (launchIntent != null) {
                startActivity(launchIntent)
            }
        }

        rootLayout.addView(
            gridView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(rootLayout)
    }

    private fun toggleLayoutMode() {
        isListMode = !isListMode
        modeSwitchBtn.text = if (isListMode) "▦ Grid" else "☰ List"

        gridView.numColumns = if (isListMode) 1 else gridColumns
        gridView.verticalSpacing = if (isListMode) dpToPx(6) else dpToPx(18)
        adapter.notifyDataSetChanged()

        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putBoolean("is_list_mode", isListMode)
            .apply()
    }

    private fun showCustomizationDialog() {
        val dialogLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(24), dpToPx(16), dpToPx(24), dpToPx(8))
        }

        val sizeLabel = TextView(this).apply {
            text = "Icon Size: ${iconSizeDp}dp"
            textSize = 15f
        }
        val sizeSeekBar = SeekBar(this).apply {
            max = 60
            progress = (iconSizeDp - 36).coerceIn(0, 60)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    iconSizeDp = 36 + progress
                    sizeLabel.text = "Icon Size: ${iconSizeDp}dp"
                    adapter.notifyDataSetChanged()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }

        val colLabel = TextView(this).apply {
            text = "Columns (Row mein apps): $gridColumns"
            textSize = 15f
            setPadding(0, dpToPx(16), 0, 0)
        }
        val colSeekBar = SeekBar(this).apply {
            max = 3
            progress = (gridColumns - 3).coerceIn(0, 3)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    gridColumns = 3 + progress
                    colLabel.text = "Columns (Row mein apps): $gridColumns"
                    if (!isListMode) {
                        gridView.numColumns = gridColumns
                    }
                    adapter.notifyDataSetChanged()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }

        val labelToggleBtn = Button(this).apply {
            text = if (showLabels) "App Names: ON" else "App Names: OFF"
            setOnClickListener {
                showLabels = !showLabels
                text = if (showLabels) "App Names: ON" else "App Names: OFF"
                adapter.notifyDataSetChanged()
            }
        }

        dialogLayout.addView(sizeLabel)
        dialogLayout.addView(sizeSeekBar)
        dialogLayout.addView(colLabel)
        dialogLayout.addView(colSeekBar)
        dialogLayout.addView(labelToggleBtn)

        AlertDialog.Builder(this)
            .setTitle("Launcher Layout Settings")
            .setView(dialogLayout)
            .setPositiveButton("Save") { _, _ ->
                getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
                    .putInt("icon_size", iconSizeDp)
                    .putInt("grid_columns", gridColumns)
                    .putBoolean("show_labels", showLabels)
                    .apply()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    inner class AppGridAdapter : BaseAdapter() {
        override fun getCount(): Int = apps.size
        override fun getItem(position: Int): Any = apps[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val appInfo = apps[position]
            val appName = appInfo.loadLabel(packageManager).toString()

            if (isListMode) {
                return TextView(this@MainActivity).apply {
                    text = appName
                    setTextColor(Color.WHITE)
                    textSize = 20f
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(dpToPx(16), dpToPx(12), dpToPx(16), dpToPx(12))
                }
            } else {
                val appIcon: Drawable = appInfo.loadIcon(packageManager)

                val container = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dpToPx(4), dpToPx(6), dpToPx(4), dpToPx(6))
                }

                val iconPx = dpToPx(iconSizeDp)
                val iconView = ImageView(this@MainActivity).apply {
                    setImageDrawable(appIcon)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    layoutParams = LinearLayout.LayoutParams(iconPx, iconPx)
                }
                container.addView(iconView)

                if (showLabels) {
                    val textView = TextView(this@MainActivity).apply {
                        text = appName
                        setTextColor(Color.WHITE)
                        textSize = 12f
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                        gravity = Gravity.CENTER
                        setPadding(0, dpToPx(4), 0, 0)
                    }
                    container.addView(textView)
                }

                return container
            }
        }
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Home screen par back button se app close na ho
    }
}
