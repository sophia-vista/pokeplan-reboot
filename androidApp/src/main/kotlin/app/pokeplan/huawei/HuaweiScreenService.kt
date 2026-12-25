package app.pokeplan.huawei

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import app.pokeplan.integrations.huawei.HuaweiHealth
import app.pokeplan.integrations.huawei.HuaweiControls
import app.pokeplan.integrations.huawei.HuaweiOutcome
import app.pokeplan.integrations.huawei.HuaweiRecords
import app.pokeplan.integrations.huawei.HuaweiSources
import app.pokeplan.integrations.huawei.HuaweiVisit
import app.pokeplan.integrations.huawei.HuaweiWalk
import app.pokeplan.integrations.huawei.ScreenCapture
import app.pokeplan.integrations.huawei.ScreenNode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class HuaweiScreenService : AccessibilityService() {
    private val main = Handler(Looper.getMainLooper())

    private val worker = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "huawei-walk").apply { isDaemon = true } }
    private val scope = CoroutineScope(SupervisorJob() + worker.asCoroutineDispatcher())
    @Volatile private var page = ""
    @Volatile private var walkJob: Job? = null
    private val settle = Runnable { if (browsing) huaweiRoots().forEach { capture(it) } else capture() }

    @Volatile var browsing = false
        private set
    private val browseTimeout = Runnable { if (browsing) turnOff() }

    val walking: Boolean get() = walkJob?.isActive == true

    @Volatile private var known = HuaweiWalk.Known()

    @Volatile private var scan = HuaweiWalk.Scan.NEW

    override fun onServiceConnected() { HuaweiCapture.screen = this }

    override fun onUnbind(intent: Intent?): Boolean {
        stop()
        return super.onUnbind(intent)
    }

    override fun onDestroy() { stop(); scope.cancel(); worker.shutdown(); super.onDestroy() }

    private fun stop() {
        browsing = false
        HuaweiCapture.keepPages(NORMAL_SCREENS)
        if (HuaweiCapture.screen === this) HuaweiCapture.screen = null
        main.removeCallbacksAndMessages(null)
        walkJob?.cancel()
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.packageName?.toString() != HuaweiHealth.PACKAGE) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) event.className?.toString()?.substringAfterLast('.')?.takeIf { it.isNotBlank() }?.let { page = it }
        if (!walking) { main.removeCallbacks(settle); main.postDelayed(settle, SETTLE_MS) }
    }

    private fun huaweiRoot(): AccessibilityNodeInfo? = rootInActiveWindow?.takeIf { it.packageName?.toString() == HuaweiHealth.PACKAGE }

    private fun capture(root: AccessibilityNodeInfo? = huaweiRoot()): ScreenCapture? {
        root ?: return null
        val started = System.nanoTime()
        val nodes = ArrayList<ScreenNode>()
        collect(root, 0, nodes)
        captureNanos += System.nanoTime() - started
        captures++
        return ScreenCapture(System.currentTimeMillis(), page, nodes).also { HuaweiCapture.addScreen(it) }
    }

    private var captureNanos = 0L
    private var captures = 0

    private fun collect(node: AccessibilityNodeInfo, depth: Int, out: MutableList<ScreenNode>, via: String = "", viaDistance: Int = 0) {
        if (out.size >= MAX_NODES || depth > MAX_DEPTH || node.isPassword || !node.isVisibleToUser) return
        val text = node.text?.toString()?.trim()?.take(MAX_CHARS).orEmpty()
        val description = node.contentDescription?.toString()?.trim()?.take(MAX_CHARS).orEmpty()
        val id = node.viewIdResourceName.orEmpty()
        val kind = node.className?.toString()?.substringAfterLast('.').orEmpty()
        val here = if (node.isClickable) id.substringAfter(":id/").ifBlank { kind } else via
        val hereDistance = if (node.isClickable) 0 else viaDistance
        val tapVia = if (here.isNotEmpty() && hereDistance <= TAP_LEVELS - 1) here else ""
        if (text.isNotEmpty() || description.isNotEmpty() || node.isScrollable) {
            out += ScreenNode(text, description, id, kind, depth, node.isClickable, node.isScrollable, actionNames(node), tapVia)
        }
        for (i in 0 until node.childCount) node.getChild(i)?.let { collect(it, depth + 1, out, here, hereDistance + 1) }
    }

    private fun actionNames(node: AccessibilityNodeInfo): List<String> = node.actionList.mapNotNull {
        when (it.id) {
            AccessibilityNodeInfo.ACTION_CLICK -> "click"
            AccessibilityNodeInfo.ACTION_LONG_CLICK -> "long-click"
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> "scroll-fwd"
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> "scroll-back"
            AccessibilityNodeInfo.ACTION_SET_TEXT -> "set-text"
            AccessibilityNodeInfo.ACTION_EXPAND -> "expand"
            AccessibilityNodeInfo.ACTION_COLLAPSE -> "collapse"
            else -> null
        }
    }

    private fun visible(root: AccessibilityNodeInfo): Sequence<AccessibilityNodeInfo> = sequence {
        val queue = ArrayDeque(listOf(root))
        var visited = 0
        while (queue.isNotEmpty() && visited++ < MAX_NODES * 4) {
            val n = queue.removeFirst()
            if (!n.isVisibleToUser) continue
            yield(n)
            for (i in 0 until n.childCount) n.getChild(i)?.let { queue.addLast(it) }
        }
    }

    private fun AccessibilityNodeInfo.id() = viewIdResourceName.orEmpty().substringAfter(":id/")

    private fun mainScroller(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val r = Rect()
        return visible(root).filter { it.isScrollable }.maxByOrNull { it.getBoundsInScreen(r); r.width().toLong() * r.height() }
    }

    private fun isHealthPage(root: AccessibilityNodeInfo) = visible(root).any { it.id() == "id_recyclerview" } && visible(root).any { it.id() == "function_set_items_title" }

    private fun card(root: AccessibilityNodeInfo, wanted: HuaweiWalk.Card) = visible(root).firstOrNull { it.id() == "function_set_items_title" && wanted.matches(it.text?.toString().orEmpty()) }

    private fun titles(root: AccessibilityNodeInfo) = visible(root).filter { it.id() == "function_set_items_title" }.toList()

    private fun tap(node: AccessibilityNodeInfo): Boolean {
        node.refresh()
        var n: AccessibilityNodeInfo? = node
        repeat(TAP_LEVELS) {
            val c = n ?: return@repeat
            if (c.isClickable && c.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            n = c.parent
        }
        return touch(node)
    }

    private fun touch(node: AccessibilityNodeInfo): Boolean {
        node.refresh()
        val r = Rect()
        node.getBoundsInScreen(r)
        if (r.width() <= 0 || r.height() <= 0) { lastTouch = "no bounds"; return false }
        if (serviceInfo?.capabilities?.and(android.accessibilityservice.AccessibilityServiceInfo.CAPABILITY_CAN_PERFORM_GESTURES) == 0) { lastTouch = "gestures not granted"; return false }
        val path = Path().apply { moveTo(r.exactCenterX(), r.exactCenterY()) }
        val gesture = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, TOUCH_MS)).build()
        val sent = runCatching { dispatchGesture(gesture, null, null) }.onFailure { lastTouch = "error ${it.javaClass.simpleName}" }.getOrDefault(false)
        if (sent) lastTouch = "sent" else if (!lastTouch.startsWith("error")) lastTouch = "refused"
        return sent
    }

    private var lastTouch = "not tried"

    private fun triedChain(node: AccessibilityNodeInfo): String {
        val out = ArrayList<String>()
        var n: AccessibilityNodeInfo? = node
        repeat(TAP_LEVELS) { val c = n ?: return@repeat; out += c.id().ifBlank { c.className?.toString()?.substringAfterLast('.').orEmpty() } + if (c.isClickable) "(tap)" else ""; n = c.parent }
        return out.joinToString(" > ")
    }

    private fun clickableAncestor(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var n: AccessibilityNodeInfo? = node
        repeat(TAP_LEVELS) { if (n == null) return null; if (n!!.isClickable) return n; n = n!!.parent }
        return null
    }

    fun startBrowsing(done: (String?) -> Unit) {
        if (walking) { done("Already reading Huawei Health"); return } // copy-ok: result
        val launch = packageManager.getLaunchIntentForPackage(HuaweiHealth.PACKAGE) ?: run { done("Huawei Health is not installed"); return } // copy-ok: result
        browsing = true
        HuaweiCapture.keepPages(BROWSE_SCREENS)
        main.removeCallbacks(browseTimeout); main.postDelayed(browseTimeout, BROWSE_MS)
        runCatching { startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        done(null)
    }

    fun finishBrowsing() {
        if (!browsing) return
        main.removeCallbacks(settle)
        huaweiRoots().forEach { capture(it) }
        main.removeCallbacks(browseTimeout)
        comeBack()
        turnOff()
    }

    fun walk(known: HuaweiWalk.Known = HuaweiWalk.Known(), done: (String?) -> Unit, scan: HuaweiWalk.Scan = HuaweiWalk.Scan.NEW) {
        this.known = known
        this.scan = scan
        if (walking) { done("Already reading Huawei Health"); return } // copy-ok: result
        val launch = packageManager.getLaunchIntentForPackage(HuaweiHealth.PACKAGE) ?: run { done("Huawei Health is not installed"); return } // copy-ok: result
        main.removeCallbacks(settle)
        captureNanos = 0L; captures = 0
        note("Walk started (${if (scan == HuaweiWalk.Scan.ALL) "all" else "new"}; Android ${android.os.Build.VERSION.SDK_INT}, accessibility tool ${if (android.os.Build.VERSION.SDK_INT >= 34) serviceInfo?.isAccessibilityTool else "n/a"})")
        var answered = false
        fun answer(problem: String?) { if (!answered) { answered = true; main.post { done(problem) } } }
        walkJob = scope.launch {
            startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            val startedAt = System.currentTimeMillis()
            val budget = if (scan == HuaweiWalk.Scan.ALL) TIMEOUT_ALL_MS else TIMEOUT_MS
            val problem = withTimeoutOrNull(budget) { runWalk() ?: OK } ?: "Huawei Health took too long. What was seen is kept." // copy-ok: result
            note("Walk took ${(System.currentTimeMillis() - startedAt) / 1000} s; reading screens took ${captureNanos / 1_000_000_000} s in $captures reads")
            comeBack()
            answer(problem.takeIf { it != OK })
        }.also { job ->
            job.invokeOnCompletion { e ->
                main.post {
                    if (e != null) answer("Screen reading was turned off. What was seen is kept.")
                    if (HuaweiCapture.screen === this) turnOff()
                }
            }
        }
    }

    private suspend fun runWalk(): String? {
        delay(FIRST_WAIT_MS)
        if (awaitHealthPage() == null) return "Huawei Health did not show its Health page" // copy-ok: result
        val opened = HashSet<String>()
        note("Health page found")
        capture()
        val stepsEl = huaweiRoot()?.let { root -> visible(root).firstOrNull { it.id() == HuaweiWalk.STEPS_ID } }
        if (stepsEl == null) note("Steps: summary not found") else {
            note("Steps: in view")
            if (HuaweiWalk.skipCard(HuaweiWalk.STEPS, known, scan)) { note("Steps: skipped, nothing new"); addVisit(HuaweiWalk.STEPS.title, skipped = true) }
            else visit(HuaweiWalk.STEPS, stepsEl) { huaweiRoot()?.let { r -> visible(r).firstOrNull { it.id() == HuaweiWalk.STEPS_ID } } }?.let { return it }
        }
        var scrolls = 0
        while (true) {
            val root = huaweiRoot() ?: return "Huawei Health closed" // copy-ok: result
            val next = titles(root).firstNotNullOfOrNull { el -> HuaweiWalk.cardFor(el.text?.toString().orEmpty())?.takeIf { it.title !in opened }?.let { it to el } }
            if (next != null && HuaweiWalk.skipCard(next.first, known, scan)) {
                opened += next.first.title
                note("${next.first.title}: skipped, nothing new")
                addVisit(next.first.title, skipped = true)
                continue
            }
            if (next != null) {
                opened += next.first.title
                note("${next.first.title}: in view")
                visit(next.first, next.second) { huaweiRoot()?.let { r -> titles(r).firstOrNull { it.text?.toString()?.trim() == next.second.text?.toString()?.trim() } } }?.let { return it }
                continue
            }
            if (scrolls++ >= HuaweiWalk.HOME_SCROLLS) { note("Health page: scroll limit reached"); break }
            val before = capture(root)?.signature
            if (mainScroller(root)?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) != true) { note("Health page: scroll refused"); break }
            delay(SCROLL_WAIT_MS)
            if (capture()?.signature == before) { note("Health page: end of list"); break }
            note("Health page: scrolled")
        }
        for (wanted in HuaweiWalk.remaining(opened)) {
            val root = huaweiRoot() ?: return "Huawei Health closed" // copy-ok: result
            val target = findCard(root, wanted) ?: run { note("${wanted.title}: not found"); addVisit(wanted.title, reason = "Not found on the Health page this read."); null } ?: continue
            visit(wanted, target)?.let { return it }
        }
        return null
    }

    private suspend fun visit(wanted: HuaweiWalk.Card, target: AccessibilityNodeInfo, refind: () -> AccessibilityNodeInfo? = { null }): String? {
        if (!tap(target)) {
            delay(RETAP_WAIT_MS)
            val again = refind()
            if (again == null || !tap(again)) { note("${wanted.title}: tap refused (${triedChain(again ?: target)}; touch ${lastTouch})"); return null }
        }
        delay(PAGE_WAIT_MS)
        var detail = awaitDetail() ?: return "Huawei Health closed" // copy-ok: result
        if (isHealthPage(detail)) {
            val touched = touch(target)
            note("${wanted.title}: click opened nothing, touch ${if (touched) "sent" else lastTouch}")
            if (!touched) return null
            delay(PAGE_WAIT_MS)
            detail = awaitDetail() ?: return "Huawei Health closed" // copy-ok: result
            if (isHealthPage(detail)) { note("${wanted.title}: tap opened nothing"); return null }
        }
        var shown = captureAll()
        if (shown == null || shown.nodes.none { it.text.isNotBlank() || it.description.isNotBlank() }) {
            note("${wanted.title}: no words yet${structureSummary()}${windowSummary()}")
            performGlobalAction(GLOBAL_ACTION_BACK)
            delay(BACK_WAIT_MS)
            val again = awaitHealthPage()?.let { findCard(it, wanted) }
            if (again != null) {
                if (touch(again) || tap(again)) {
                    delay(PAGE_WAIT_MS)
                    detail = awaitDetail() ?: detail
                    shown = captureAll()
                    note("${wanted.title}: retried, ${if (shown?.nodes?.any { it.text.isNotBlank() || it.description.isNotBlank() } == true) "the page shows words" else "still no words"}")
                } else note("${wanted.title}: retried, the touch and click were refused")
            } else note("${wanted.title}: retried, the card was not found")
        }
        note("${wanted.title}: opened ${page.ifBlank { "a page" }} (${shown?.nodes?.size ?: 0} elements)")
        val firstPage = shown?.title.orEmpty()
        val readable = shown?.nodes?.any { it.text.isNotBlank() || it.description.isNotBlank() } == true
        val source = HuaweiSources.sourceOf(wanted.title)
        if (!readable) {
            addVisit(wanted.title, firstPage, reason = "It opened a blank window: no words the phone can read and no menu.")
        } else if (source != null && source.support != HuaweiOutcome.READ) {
            addVisit(wanted.title, firstPage, words = true, reason = source.why)
        }
        if (!readable || (source != null && source.support != HuaweiOutcome.READ)) {
            if (!backToHealth(2)) return "Stopped after ${wanted.title}: Back did not return to the Health page" // copy-ok: result
            note("${wanted.title}: Back to the Health page")
            return null
        }
        val exercise = HuaweiWalk.canonical(wanted.title) == HuaweiWalk.canonical("Exercise records")
        val pillsFirst = wanted.pills.isNotEmpty()
        if (!pillsFirst) scrollThrough(HuaweiWalk.pageScrolls(wanted, scan)) {
            exercise && HuaweiWalk.stopExercise(it, known, scan, System.currentTimeMillis(), TimeZone.currentSystemDefault())
        }
        if (wanted.week) {
            val tapped = openWeek()
            note("${wanted.title}: Week tab ${if (tapped) "tapped" else "not tapped"}")
            if (tapped) { delay(PAGE_WAIT_MS); scrollThrough(HuaweiWalk.pageScrolls(wanted, scan)) }
        }
        var pillsOpened = 0
        var allDataOpened = false
        var menuFound = false
        if (wanted.pills.isNotEmpty()) {
            if (wanted.allData && openAllData(wanted)) {
                allDataOpened = true; menuFound = true
                for (pill in wanted.pills) if (openPillOnAllData(wanted, pill)) pillsOpened++
                backToCardPage()
            } else {
                for (pill in wanted.pills) if (openPill(wanted, pill)) pillsOpened++
            }
        }
        if (pillsFirst) scrollThrough(HuaweiWalk.pageScrolls(wanted, scan))
        for (item in wanted.menuItems) openMenuItem(wanted, item)
        if (wanted.allData && !allDataOpened && (wanted.pills.isEmpty() || pillsOpened == 0)) {
            if (openAllData(wanted)) { allDataOpened = true; menuFound = true }
            backToCardPage()
        }
        if (!backToHealth(if (wanted.allData) 4 else if (HuaweiWalk.isWanted(wanted)) 2 else 3)) return "Stopped after ${wanted.title}: Back did not return to the Health page" // copy-ok: result
        addVisit(wanted.title, firstPage, words = true, menu = menuFound)
        note("${wanted.title}: Back to the Health page")
        return null
    }

    private fun huaweiRoots(): List<AccessibilityNodeInfo> {
        val out = ArrayList<AccessibilityNodeInfo>()
        huaweiRoot()?.let { out += it }
        for (w in windows) {
            val root = w.root ?: continue
            if (root.packageName?.toString() != HuaweiHealth.PACKAGE) continue
            if (out.none { it === root }) out += root
        }
        return out
    }

    private fun captureAll(): ScreenCapture? = huaweiRoots().filter { isCardPage(it) }.mapNotNull { capture(it) }.maxByOrNull { it.nodes.size }

    private fun isInsightsPage(root: AccessibilityNodeInfo) = visible(root).any { it.id() == "insights_text_one" }

    private fun isCardPage(root: AccessibilityNodeInfo) = !isHealthPage(root) && !isInsightsPage(root)

    private fun wordCount(root: AccessibilityNodeInfo) = visible(root).count { !it.text.isNullOrBlank() || !it.contentDescription.isNullOrBlank() }

    private suspend fun awaitDetail(): AccessibilityNodeInfo? {
        repeat(DETAIL_TRIES) {
            huaweiRoots().filter { isCardPage(it) }.maxByOrNull { wordCount(it) }?.takeIf { wordCount(it) >= DETAIL_WORDS }?.let { return it }
            delay(DETAIL_POLL_MS)
        }
        return huaweiRoots().maxByOrNull { wordCount(it) }
    }

    private fun pageText(): String = huaweiRoots().flatMap { r -> visible(r).map { "${it.text ?: ""}|${it.contentDescription ?: ""}" } }.joinToString("\n")

    private fun pillNode(words: List<String>): AccessibilityNodeInfo? {
        val titled = setOf("action_bar_title", "topAppBarTitle", "function_set_items_title")
        val found = huaweiRoots().flatMap { r ->
            visible(r).filter { n ->
                n.id() !in titled && words.any { w ->
                    fun says(s: String?) = s?.trim()?.equals(w, ignoreCase = true) == true
                    says(n.text?.toString()) || says(n.contentDescription?.toString())
                }
            }
        }.toList()
        return found.firstOrNull { it.isClickable || clickableAncestor(it) != null } ?: found.firstOrNull()
    }

    private suspend fun openPill(wanted: HuaweiWalk.Card, words: List<String>): Boolean {
        val name = words.first()
        val pill = pillNode(words)
        if (pill == null) {
            noteElements("${wanted.title}: elements while looking for $name")
            val before = pageText()
            if (HuaweiWalk.canonical(wanted.title) == HuaweiWalk.canonical("Emotional wellbeing") && tapAtFraction(if (words.any { it.startsWith("Emotion", true) }) 0.29f else 0.73f, 0.66f)) {
                delay(PAGE_WAIT_MS)
                if (pageText() == before) { note("${wanted.title}: pill $name tapped by position but the page did not change"); return false }
                val shown = captureAll()
                note("${wanted.title}: pill $name tapped by position (${shown?.nodes?.size ?: 0} elements)")
                if (wanted.allData) openAllData(wanted)
                backToCardPage()
                return true
            }
            note("${wanted.title}: pill $name not found${windowSummary()}")
            return false
        }
        if (!tap(pill)) { note("${wanted.title}: pill $name tap refused"); return false }
        delay(PAGE_WAIT_MS)
        val shown = captureAll()
        note("${wanted.title}: pill $name opened (${shown?.nodes?.size ?: 0} elements)")
        if (wanted.allData) openAllData(wanted)
        backToCardPage()
        return true
    }

    private suspend fun openPillOnAllData(wanted: HuaweiWalk.Card, words: List<String>): Boolean {
        val name = words.first()
        val pill = pillNode(words)
        val first = words.any { it.startsWith("Emotion", true) }
        val before = pageText()
        if (pill == null) noteElements("${wanted.title}: elements on All data while looking for $name")
        if (pill != null) {
            if (!tap(pill)) { note("${wanted.title}: pill $name tap refused on All data"); return false }
        } else if (HuaweiWalk.canonical(wanted.title) == HuaweiWalk.canonical("Emotional wellbeing") &&
            tapAtFraction(if (first) 0.15f else 0.37f, 0.245f)) {
            delay(PAGE_WAIT_MS)
            if (!first && pageText() == before) { note("${wanted.title}: pill $name tapped by position on All data but the page did not change"); return false }
            note("${wanted.title}: pill $name tapped by position on All data")
        } else {
            note("${wanted.title}: pill $name not on the All data page${windowSummary()}")
            return false
        }
        delay(PAGE_WAIT_MS)
        val shown = captureAll()
        note("${wanted.title}: pill $name opened on All data (${shown?.nodes?.size ?: 0} elements)")
        scrollThrough(HuaweiWalk.allDataBudget(wanted, scan)) {
            HuaweiWalk.stopAllData(it, wanted, known, scan, System.currentTimeMillis(), TimeZone.currentSystemDefault())
        }
        return true
    }

    private suspend fun backToHealth(presses: Int): Boolean {
        repeat(presses) {
            if (huaweiRoot()?.let { isHealthPage(it) } == true) return true
            performGlobalAction(GLOBAL_ACTION_BACK)
            delay(BACK_WAIT_MS)
        }
        return awaitHealthPage() != null
    }

    private fun onAnyAllDataPage(root: AccessibilityNodeInfo) = onAllDataPage(root) || visible(root).any { it.id() == "hw_show_health_data_history_listview" }

    private suspend fun backToCardPage() {
        repeat(3) {
            val r = huaweiRoot() ?: return
            if (!onAnyAllDataPage(r)) return
            performGlobalAction(GLOBAL_ACTION_BACK)
            delay(BACK_WAIT_MS)
        }
    }

    private fun menuItem(label: String): AccessibilityNodeInfo? {
        return huaweiRoots().firstNotNullOfOrNull { r ->
            visible(r).firstOrNull { n -> listOf(n.text, n.contentDescription).any { it?.toString()?.trim().equals(label, ignoreCase = true) } }
        }
    }

    private fun onAllDataPage(root: AccessibilityNodeInfo) = visible(root).any { it.id() == "titleSpinner" || it.id() == "privacy_title" }

    private fun menuButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val r = Rect()
        return visible(root).filter { n -> HuaweiWalk.isMenuButton(n.contentDescription?.toString().orEmpty()) && clickableAncestor(n) != null }
            .minByOrNull { it.getBoundsInScreen(r); r.top * 10_000 - r.right }
    }

    private suspend fun findMenuButton(): AccessibilityNodeInfo? {
        repeat(MENU_TRIES) {
            val found = huaweiRoots().firstNotNullOfOrNull { menuButton(it) }
            if (found != null) return found
            delay(DETAIL_POLL_MS)
        }
        return null
    }

    private suspend fun awaitMenuItem(label: String): AccessibilityNodeInfo? {
        var item = menuItem(label) ?: periodItem(label)
        repeat(MENU_TRIES) {
            if (item != null) return item
            delay(DETAIL_POLL_MS)
            item = menuItem(label) ?: periodItem(label)
            captureAll()
        }
        return item
    }

    private fun periodItem(label: String): AccessibilityNodeInfo? {
        if (!label.contains("period", ignoreCase = true)) return null
        return huaweiRoots().firstNotNullOfOrNull { r ->
            visible(r).firstOrNull { n ->
                (n.id() == "list_popup_window_item_text" || n.id() == "list_popup_window_item") &&
                    listOf(n.text, n.contentDescription).any { it?.toString()?.contains("period", ignoreCase = true) == true }
            }
        }
    }

    private fun longPress(node: AccessibilityNodeInfo): Boolean {
        val r = Rect()
        node.getBoundsInScreen(r)
        if (r.width() <= 0 || r.height() <= 0) return false
        if (serviceInfo?.capabilities?.and(android.accessibilityservice.AccessibilityServiceInfo.CAPABILITY_CAN_PERFORM_GESTURES) == 0) return false
        val path = Path().apply { moveTo(r.exactCenterX(), r.exactCenterY()) }
        val gesture = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, LONG_PRESS_MS)).build()
        return runCatching { dispatchGesture(gesture, null, null) }.getOrDefault(false)
    }

    private suspend fun openAllData(wanted: HuaweiWalk.Card, label: String = HuaweiWalk.ALL_DATA): Boolean {
        val windowsBefore = windows.size
        val button = findMenuButton()
        var item: AccessibilityNodeInfo? = null
        if (button == null) {
            note("${wanted.title}: no menu button found${windowSummary()}")
            if (topRightMenuTap()) {
                note("${wanted.title}: menu tapped at the top right")
                item = awaitMenuItem(label)
            }
        } else {
            if (!tap(button)) { note("${wanted.title}: menu tap refused"); return false }
            delay(MENU_WAIT_MS)
            captureAll()
            item = awaitMenuItem(label)
            if (item == null) {
                val touched = touch(button)
                if (touched) {
                    note("${wanted.title}: menu touched")
                    item = awaitMenuItem(label)
                }
            }
            if (item == null && longPress(button)) {
                note("${wanted.title}: menu long-pressed")
                item = awaitMenuItem(label)
            }
            if (item == null && topRightMenuTap()) {
                note("${wanted.title}: menu tapped at the top right")
                item = awaitMenuItem(label)
            }
        }
        val choice = item
        if (choice == null) {
            if (windows.size > windowsBefore) { performGlobalAction(GLOBAL_ACTION_BACK); delay(BACK_WAIT_MS) }
            note("${wanted.title}: '$label' is not in the menu${windowSummary()}")
            return false
        }
        if (!tap(choice)) { note("${wanted.title}: '$label' tap refused"); return false }
        delay(PAGE_WAIT_MS)
        note("${wanted.title}: $label opened ${page.ifBlank { "a page" }}")
        captureAll()
        if (label != HuaweiWalk.ALL_DATA) {
            scrollThrough(2)
            repeat(3) {
                val r = huaweiRoot() ?: return true
                if (isHealthPage(r) || visible(r).any { HuaweiWalk.isMenuButton(it.contentDescription?.toString().orEmpty()) }) return@repeat
                performGlobalAction(GLOBAL_ACTION_BACK)
                delay(BACK_WAIT_MS)
            }
            return true
        }
        if (wanted.pills.isNotEmpty()) return true
        val entries = HuaweiWalk.entryBudget(wanted, scan)
        if (entries > 0) openEntries(wanted, entries)
        scrollThrough(HuaweiWalk.allDataBudget(wanted, scan)) {
            HuaweiWalk.stopAllData(it, wanted, known, scan, System.currentTimeMillis(), TimeZone.currentSystemDefault())
        }
        return true
    }

    private fun topRightMenuTap(): Boolean {
        val dm = resources.displayMetrics
        val density = dm.density.takeIf { it > 0f } ?: 1f
        return tapAt(dm.widthPixels - (26 * density).toInt(), statusBarHeightPx() + (52 * density).toInt())
    }

    private fun tapAtFraction(x: Float, y: Float): Boolean {
        val dm = resources.displayMetrics
        return tapAt((dm.widthPixels * x).toInt(), (dm.heightPixels * y).toInt())
    }

    private fun tapAt(x: Int, y: Int): Boolean {
        if (x <= 0 || y <= 0) return false
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        val gesture = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, TOUCH_MS)).build()
        return runCatching { dispatchGesture(gesture, null, null) }.getOrDefault(false)
    }

    private fun statusBarHeightPx(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else (24 * resources.displayMetrics.density).toInt()
    }

    private suspend fun openMenuItem(wanted: HuaweiWalk.Card, label: String) = openAllData(wanted, label)

    private fun rowDateText(title: AccessibilityNodeInfo): String? {
        val p = title.parent ?: return null
        return (0 until p.childCount).mapNotNull { p.getChild(it) }.firstOrNull { it.id() == "privacy_time" }?.text?.toString()
    }

    private fun rowKey(title: AccessibilityNodeInfo): String {
        val p = title.parent ?: return title.text?.toString().orEmpty()
        return (0 until p.childCount).mapNotNull { p.getChild(it)?.text?.toString() }.joinToString("|")
    }

    private suspend fun openEntries(wanted: HuaweiWalk.Card, limit: Int) {
        val done = HashSet<String>()
        var opened = 0
        var rounds = 0
        val today = Instant.fromEpochMilliseconds(System.currentTimeMillis()).toLocalDateTime(TimeZone.currentSystemDefault()).date
        while (opened < limit && rounds++ < limit * 3) {
            val root = huaweiRoot() ?: return
            if (!onAllDataPage(root)) return
            val row = visible(root).filter { it.id() == "privacy_content_title" }.firstOrNull { rowKey(it) !in done }
            if (row == null) {
                val before = capture(root)?.signature
                if (mainScroller(root)?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) != true) return
                delay(SCROLL_WAIT_MS)
                if (capture()?.signature == before) return
                continue
            }
            done += rowKey(row)
            val day = rowDateText(row)?.let { HuaweiRecords.rowDate(it, today) }
            if (scan == HuaweiWalk.Scan.NEW && day != null && day in known.nightDays) { note("${wanted.title}: reached a saved day, nothing older to open"); break }
            if (!tap(row)) { note("${wanted.title}: entry tap refused"); continue }
            delay(PAGE_WAIT_MS)
            val detail = captureAll()
            opened++
            note("${wanted.title}: entry $opened opened ${page.ifBlank { "a page" }} (${detail?.nodes?.size ?: 0} elements)")
            repeat(2) {
                val now = huaweiRoot() ?: return
                if (onAllDataPage(now) || isHealthPage(now)) return@repeat
                performGlobalAction(GLOBAL_ACTION_BACK)
                delay(BACK_WAIT_MS)
            }
        }
        note("${wanted.title}: $opened entries opened")
    }

    private fun openWeek(): Boolean {
        val root = huaweiRoot() ?: return false
        if (isHealthPage(root)) return false
        val tab = visible(root).firstOrNull { it.text?.toString()?.trim() == "Week" && it.className?.toString()?.endsWith("TextView") == true } ?: return false
        if (tab.isSelected) return false
        return clickableAncestor(tab)?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
    }

    private suspend fun awaitHealthPage(): AccessibilityNodeInfo? {
        repeat(MAX_TRIES) {
            huaweiRoot()?.takeIf { isHealthPage(it) }?.let { return it }
            delay(RETRY_MS)
        }
        return null
    }

    private suspend fun scrollThrough(max: Int, enough: (ScreenCapture) -> Boolean = { false }) {
        var now = capture()
        var last = now?.signature
        repeat(max) {
            if (now != null && enough(now!!)) return
            val root = huaweiRoot() ?: return
            val scroller = mainScroller(root) ?: return
            if (!scroller.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) return
            delay(SCROLL_WAIT_MS)
            now = capture()
            if (now?.signature == last) return
            last = now?.signature
        }
    }

    private suspend fun findCard(start: AccessibilityNodeInfo, wanted: HuaweiWalk.Card): AccessibilityNodeInfo? {
        card(start, wanted)?.let { return it }
        for (direction in listOf(false, true)) repeat(HuaweiWalk.HOME_SCROLLS) {
            val root = huaweiRoot() ?: return null
            card(root, wanted)?.let { return it }
            val scroller = mainScroller(root) ?: return null
            if (!scroller.performAction(if (direction) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) return@repeat
            delay(SCROLL_WAIT_MS)
        }
        return huaweiRoot()?.let { card(it, wanted) }
    }

    private fun windowSummary(): String {
        val all = windows
        val mine = all.count { w -> w.root?.packageName?.toString() == HuaweiHealth.PACKAGE }
        return "; ${all.size} windows, $mine Huawei Health, types ${all.map { it.type }.joinToString(",")}"
    }

    private fun structureSummary(): String {
        val roots = huaweiRoots()
        if (roots.isEmpty()) return "; no windows"
        return "; " + roots.joinToString(" + ") { root ->
            val kind = root.className?.toString()?.substringAfterLast('.')?.ifBlank { "?" } ?: "?"
            val ids = visible(root).filter { it.isClickable }.map { it.id().ifBlank { it.className?.toString()?.substringAfterLast('.') ?: "?" } }.distinct().take(8)
            "$kind[${ids.joinToString("/")}]"
        }
    }

    private fun noteElements(heading: String) {
        val screen = resources.displayMetrics
        val box = Rect()
        val lines = huaweiRoots().flatMap { root ->
            visible(root).filter { it.isClickable || !it.text.isNullOrBlank() || !it.contentDescription.isNullOrBlank() }.map { n ->
                n.getBoundsInScreen(box)
                val node = ScreenNode(n.text?.toString().orEmpty(), n.contentDescription?.toString().orEmpty(), n.viewIdResourceName.orEmpty(), n.className?.toString()?.substringAfterLast('.').orEmpty(), clickable = n.isClickable)
                HuaweiControls.placed(node, box.left, box.top, box.right, box.bottom, screen.widthPixels, screen.heightPixels)
            }.toList()
        }
        note(heading)
        lines.take(MAX_PLACED).forEach(::note)
    }

    private fun note(line: String) = HuaweiCapture.log(line)

    private fun addVisit(title: String, page: String = "", words: Boolean = false, menu: Boolean = false, skipped: Boolean = false, reason: String = "") =
        HuaweiCapture.addVisit(HuaweiVisit(title, page, words, menu, skipped, reason))

    fun turnOff() {
        stop()
        disableSelf()
    }

    private fun comeBack() {
        packageManager.getLaunchIntentForPackage(packageName)?.let { runCatching { startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }

    private companion object {
        const val OK = ""
        const val NORMAL_SCREENS = 150
        const val BROWSE_SCREENS = 600
        const val BROWSE_MS = 20 * 60_000L
        const val SETTLE_MS = 800L
        const val FIRST_WAIT_MS = 2_500L
        const val RETRY_MS = 1_500L
        const val SCROLL_WAIT_MS = 1_000L
        const val PAGE_WAIT_MS = 2_500L
        const val BACK_WAIT_MS = 1_500L
        const val MENU_WAIT_MS = 1_000L
        const val RETAP_WAIT_MS = 800L
        const val DETAIL_TRIES = 20
        const val DETAIL_POLL_MS = 700L
        const val DETAIL_WORDS = 4
        const val MENU_TRIES = 12
        const val TOUCH_MS = 60L
        const val LONG_PRESS_MS = 800L
        const val TIMEOUT_MS = 420_000L
        const val TIMEOUT_ALL_MS = 900_000L
        const val MAX_TRIES = 4
        const val MAX_NODES = 400
        const val MAX_PLACED = 60
        const val MAX_DEPTH = 40
        const val TAP_LEVELS = 8
        const val MAX_CHARS = 200
    }
}
