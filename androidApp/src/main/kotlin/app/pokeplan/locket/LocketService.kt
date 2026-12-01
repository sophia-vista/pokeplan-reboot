package app.pokeplan.locket

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import app.pokeplan.app.platform.LocketNode
import app.pokeplan.app.platform.LocketReading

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
 * The Locket Photo Dater's eyes (GEAR 5.23, stage 1). It reads the screen of one named app, only when the tool asks, and nothing else: its
 * events are narrowed to this app's own package until a reading starts, and a reading of any other app is refused before any of it is looked at.
 */
class LocketService : AccessibilityService() {
    override fun onServiceConnected() {
        LocketLink.service = this
        narrow(null)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (LocketLink.service === this) LocketLink.service = null
        LocketLink.clear()
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    val canGesture: Boolean get() = serviceInfo?.capabilities?.and(AccessibilityServiceInfo.CAPABILITY_CAN_PERFORM_GESTURES) == AccessibilityServiceInfo.CAPABILITY_CAN_PERFORM_GESTURES

    fun turnOff() { runCatching { disableSelf() } }

    /** Limits the events this service receives to [pkg], or to this app's own package when null. */
    private fun narrow(pkg: String?) {
        runCatching { serviceInfo = serviceInfo?.also { it.packageNames = arrayOf(pkg ?: packageName) } }
    }

    /** Reads the screen showing now if it is [pkg]'s; null when another app is showing. Runs on the main thread. */
    fun read(pkg: String): LocketReading? {
        narrow(pkg)
        try {
            val root = rootInActiveWindow?.takeIf { it.packageName?.toString() == pkg } ?: return null
            val nodes = ArrayList<LocketNode>()
            collect(root, 0, nodes)
            return LocketReading(pkg, nodes, canGesture).also { LocketLink.add(it) }
        } finally {
            narrow(null)
        }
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

    private companion object {
        const val MAX_NODES = 300
        const val MAX_DEPTH = 40
        const val MAX_CHARS = 80
    }
}
