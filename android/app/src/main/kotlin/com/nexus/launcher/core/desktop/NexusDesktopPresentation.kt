package com.nexus.launcher.core.desktop

import android.app.Presentation
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.nexus.launcher.core.data.LaunchableApp

/**
 * Lightweight native Presentation desktop shell rendered on a supported external display.
 * Uses standard Android Views inside Presentation (safe without Compose LifecycleOwner hacks).
 * Supports keyboard D-pad/Enter navigation and mouse click/hover interactions.
 */
class NexusDesktopPresentation(
    outerContext: Context,
    display: Display,
    private val apps: List<LaunchableApp>,
    private val onLaunchApp: (String) -> Unit
) : Presentation(outerContext, display) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#050507"))
            setPadding(48, 36, 48, 36)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(24, 18, 24, 18)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#101116"))
                cornerRadius = 24f
                setStroke(2, Color.parseColor("#26FFFFFF"))
            }
        }

        val title = TextView(context).apply {
            text = "NEXUS Desktop Shell · ${display.name ?: "External Display"}"
            setTextColor(Color.parseColor("#F5F5FA"))
            textSize = 18f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val hint = TextView(context).apply {
            text = "Arrow keys + Enter or click to launch · Esc to exit"
            setTextColor(Color.parseColor("#A3A5B3"))
            textSize = 12f
        }

        header.addView(title)
        header.addView(hint)
        root.addView(header)

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply { topMargin = 28 }
        }

        val columns = if (display.mode.physicalWidth >= 1600) 6 else 4
        val grid = GridLayout(context).apply {
            columnCount = columns
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        apps.take(36).forEach { app ->
            val tile = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                isFocusable = true
                isClickable = true
                setPadding(20, 24, 20, 24)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#141720"))
                    cornerRadius = 22f
                    setStroke(2, Color.parseColor("#1FFFFFFF"))
                }
                val lp = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(12, 12, 12, 12)
                }
                layoutParams = lp
                setOnClickListener { onLaunchApp(app.packageName) }
                setOnFocusChangeListener { v, hasFocus ->
                    val bg = v.background as? GradientDrawable
                    bg?.setStroke(
                        if (hasFocus) 3 else 2,
                        Color.parseColor(if (hasFocus) "#82B8E0" else "#1FFFFFFF")
                    )
                    bg?.setColor(Color.parseColor(if (hasFocus) "#1D2433" else "#141720"))
                }
            }

            val badge = TextView(context).apply {
                text = app.label.take(1).uppercase()
                gravity = Gravity.CENTER
                textSize = 22f
                setTextColor(Color.parseColor("#82B8E0"))
                width = 96
                height = 96
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#1B212E"))
                    cornerRadius = 28f
                }
            }

            val label = TextView(context).apply {
                text = app.label
                gravity = Gravity.CENTER
                maxLines = 1
                textSize = 13f
                setTextColor(Color.parseColor("#F5F5FA"))
                setPadding(0, 12, 0, 0)
            }

            tile.addView(badge)
            tile.addView(label)
            grid.addView(tile)
        }

        scroll.addView(grid)
        root.addView(scroll)

        setContentView(root)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_ESCAPE && event.action == KeyEvent.ACTION_UP) {
            dismiss()
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}
