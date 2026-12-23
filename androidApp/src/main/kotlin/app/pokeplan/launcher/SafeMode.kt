package app.pokeplan.launcher

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import app.pokeplan.ui.launcher.LauncherApp

internal class SafeModeView(
    private val activity: Activity,
    private val onOpen: (String) -> Unit,
    private val onCopyLog: (() -> Boolean)?,
    private val onTryAgain: () -> Unit,
    title: String = "Safe mode",
    message: String = "PokéLife stopped three times in a minute, so it started plain. Your apps still open from here.",
) {
    private var keys: List<String> = emptyList()
    private val labels = ArrayAdapter<String>(activity, android.R.layout.simple_list_item_1, mutableListOf())

    private val page = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(Color.parseColor("#14181F"))
        val pad = dp(16)
        setPadding(pad, pad, pad, pad)
        addView(text(title, 24f, bold = true))
        addView(text(message, 15f, "#B8C0CC"))
        addView(LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START
            val copy = onCopyLog?.let { log -> Button(activity).apply { text = "Copy crash log"; setOnClickListener { text = if (log()) "Copied" else "Could not copy" } } }
            val again = Button(activity).apply { text = "Try again"; setOnClickListener { onTryAgain() } }
            copy?.let(::addView)
            addView(again)
        })
        addView(ListView(activity).apply {
            adapter = labels
            setOnItemClickListener { _, _, position, _ -> keys.getOrNull(position)?.let(onOpen) }
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
    }

    val root: View = FrameLayout(activity).apply {
        setBackgroundColor(Color.parseColor("#14181F"))
        fitsSystemWindows = true
        addView(page)
    }

    fun show(apps: List<LauncherApp>) {
        val sorted = apps.sortedBy { it.label.lowercase() }
        keys = sorted.map { it.key }
        labels.clear()
        labels.addAll(sorted.map { it.label })
    }

    private fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), activity.resources.displayMetrics).toInt()

    private fun text(value: String, sp: Float, color: String = "#FFFFFF", bold: Boolean = false) = TextView(activity).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(Color.parseColor(color))
        if (bold) setTypeface(typeface, Typeface.BOLD)
        setPadding(0, 0, 0, dp(8))
    }
}
