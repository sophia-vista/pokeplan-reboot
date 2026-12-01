package app.pokeplan.locket

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import app.pokeplan.app.platform.LocketNode
import app.pokeplan.app.platform.LocketReading
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Where the running service and the readings are kept: in memory only, never written anywhere (GEAR 5.23). */
internal object LocketLink {
    @Volatile var service: LocketService? = null
    private val kept = ArrayList<LocketReading>()
    fun add(r: LocketReading) = synchronized(kept) { kept.add(0, r); while (kept.size > MAX_READINGS) kept.removeAt(kept.size - 1) }
    fun readings(): List<LocketReading> = synchronized(kept) { kept.toList() }
    fun clear() = synchronized(kept) { kept.clear() }
    private const val MAX_READINGS = 4
}

/**
 * The Locket Photo Dater's eyes and hands (GEAR 5.23). It reads the screen of one named app, only when the tool asks, and nothing else: its
 * events are narrowed to this app's own package until a reading or a run starts, and a reading of any other app is refused before any of it is looked at.
 * The copy loop ([LocketRunner]) lives here so it carries on while Locket is in front of PokéLife.
 */
class LocketService : AccessibilityService() {
    internal val runner by lazy { LocketRunner(this) }

    override fun onServiceConnected() {
        LocketLink.service = this
        narrow(null)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        runner.stop()
        if (LocketLink.service === this) LocketLink.service = null
        LocketLink.clear()
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    val canGesture: Boolean get() = serviceInfo?.capabilities?.and(AccessibilityServiceInfo.CAPABILITY_CAN_PERFORM_GESTURES) == AccessibilityServiceInfo.CAPABILITY_CAN_PERFORM_GESTURES

    /** The phone's Back, used once to get out of a menu Locket left open. */
    internal fun back(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    fun turnOff() { runner.stop(); runCatching { disableSelf() } }

    /** Limits the events this service receives to [pkg], or to this app's own package when null. */
    internal fun narrow(pkg: String?) {
        runCatching { serviceInfo = serviceInfo?.also { it.packageNames = arrayOf(pkg ?: packageName) } }
    }

    /** A probe reading: the screen showing now if it is [pkg]'s (kept for the tool's list), null when another app is showing. Runs on the main thread. */
    fun read(pkg: String): LocketReading? {
        narrow(pkg)
        try { return snapshot(pkg)?.also { LocketLink.add(it) } } finally { narrow(null) }
    }

    /** The screen showing now if it is [pkg]'s, not kept anywhere. Another app's screen is refused before any of it is looked at. */
    internal fun snapshot(pkg: String): LocketReading? {
        val root = rootInActiveWindow?.takeIf { it.packageName?.toString() == pkg } ?: return null
        val nodes = ArrayList<LocketNode>()
        collect(root, 0, nodes)
        return LocketReading(pkg, nodes, canGesture)
    }

    private fun collect(node: AccessibilityNodeInfo, depth: Int, out: MutableList<LocketNode>) {
        if (out.size >= MAX_NODES || depth > MAX_DEPTH || node.isPassword || !node.isVisibleToUser) return
        val text = node.text?.toString()?.trim()?.take(MAX_CHARS).orEmpty()
        val description = node.contentDescription?.toString()?.trim()?.take(MAX_CHARS).orEmpty()
        if (text.isNotEmpty() || description.isNotEmpty() || node.isClickable || node.isScrollable) {
            val box = Rect().also { node.getBoundsInScreen(it) }
            out += LocketNode(
                text, description, node.viewIdResourceName.orEmpty().substringAfter(":id/"), node.className?.toString()?.substringAfterLast('.').orEmpty(),
                node.isClickable, node.isScrollable, "${box.left},${box.top},${box.right},${box.bottom}",
            )
        }
        for (i in 0 until node.childCount) node.getChild(i)?.let { collect(it, depth + 1, out) }
    }

    /** The photo screen's share button: the unlabelled tappable furthest right in the top fifth of the screen. */
    internal suspend fun tapShare(pkg: String): Boolean {
        val root = rootInActiveWindow?.takeIf { it.packageName?.toString() == pkg } ?: return false
        val dm = resources.displayMetrics
        var best: AccessibilityNodeInfo? = null
        var bestLeft = -1
        fun visit(n: AccessibilityNodeInfo, depth: Int) {
            if (depth > MAX_DEPTH) return
            if (n.isClickable && n.text.isNullOrBlank() && n.contentDescription.isNullOrBlank()) {
                val box = Rect().also { n.getBoundsInScreen(it) }
                if (box.top < dm.heightPixels / 5 && box.left > dm.widthPixels * 7 / 10 && box.left > bestLeft) { best = n; bestLeft = box.left }
            }
            for (i in 0 until n.childCount) n.getChild(i)?.let { visit(it, depth + 1) }
        }
        visit(root, 0)
        return best?.let { click(it) } ?: false
    }

    /** Taps the button labelled [label] (its text or its description) on the screen showing, looking for the nearest tappable around the label. */
    internal suspend fun tapLabel(pkg: String, label: String): Boolean {
        val root = rootInActiveWindow?.takeIf { it.packageName?.toString() == pkg } ?: return false
        val hit = root.findAccessibilityNodeInfosByText(label).orEmpty().firstOrNull { it.isVisibleToUser } ?: return false
        var n: AccessibilityNodeInfo? = hit
        repeat(5) { if (n != null) { if (n!!.isClickable) return click(n!!); n = n!!.parent } }
        return click(hit)
    }

    private suspend fun click(n: AccessibilityNodeInfo): Boolean {
        if (n.isClickable && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        val box = Rect().also { n.getBoundsInScreen(it) }
        return gesture(box.exactCenterX(), box.exactCenterY(), box.exactCenterX(), box.exactCenterY(), 60)
    }

    /** One swipe across the photo, from its [fromFraction] of the screen's width to [toFraction], at a bit under half the screen's height. */
    internal suspend fun swipe(fromFraction: Float, toFraction: Float): Boolean {
        val dm = resources.displayMetrics
        val y = dm.heightPixels * 0.42f
        return gesture(dm.widthPixels * fromFraction, y, dm.widthPixels * toFraction, y, 260)
    }

    private suspend fun gesture(x1: Float, y1: Float, x2: Float, y2: Float, ms: Long): Boolean = suspendCancellableCoroutine { c ->
        val path = Path().apply { moveTo(x1, y1); lineTo(x2, y2) }
        val g = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, ms)).build()
        val sent = runCatching {
            dispatchGesture(g, object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) { if (c.isActive) c.resume(true) }
                override fun onCancelled(gestureDescription: GestureDescription?) { if (c.isActive) c.resume(false) }
            }, null)
        }.getOrDefault(false)
        if (!sent && c.isActive) c.resume(false)
    }

    private companion object {
        const val MAX_NODES = 300
        const val MAX_DEPTH = 40
        const val MAX_CHARS = 80
    }
}
