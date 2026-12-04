package com.zpi.slowomir.overlay.macro

import android.graphics.Rect
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.zpi.slowomir.overlay.services.CommandExecutorService
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads and switches the section of the current app ("Home", "Search", "Library"...), i.e. the entry of its
 * navigation bar, tab strip or navigation rail that is currently selected.
 *
 * A navigation bar is recognised by how it is built, not by what it is called: a row or column of several
 * clickable, labelled siblings at an edge of the screen, one of which is selected.
 *
 * Reading uses, in order: a bar with exactly one selected entry, then any single selected labelled entry at a
 * screen edge. Switching uses, in order: the entry of a bar, any clickable node with that label, a node whose label
 * only contains it, and finally scrolling the bar to reveal entries that are off screen.
 */
@Singleton
class ScreenSectionDetector @Inject constructor() {

    private class Item(val node: AccessibilityNodeInfo, val label: String, val bounds: Rect)

    private class Bar(val items: List<Item>, val bounds: Rect)

    private class Scan(val bars: List<Bar>, val items: List<Item>, val screen: Rect)

    fun currentSection(): String? {
        val service = CommandExecutorService.instance ?: return null
        val root = service.rootInActiveWindow?.takeIf { it.packageName?.toString() != service.packageName } ?: return null
        return runCatching { selectedSection(scan(root)) }
            .onFailure { Log.w(TAG, "Could not read the current section", it) }
            .getOrNull()
    }

    fun open(section: String): Boolean {
        val service = CommandExecutorService.instance ?: return false
        val roots = applicationRoots()
        if (roots.isEmpty()) return false
        val scans = roots.map { runCatching { scan(it) }.getOrNull() }.filterNotNull()

        val wanted = normalize(section)
        val strategies = listOf<(Scan) -> Item?>(
            { scan -> scan.bars.firstNotNullOfOrNull { bar -> bar.items.firstOrNull { it.matches(wanted, exact = true) } } },
            { scan -> scan.items.firstOrNull { it.matches(wanted, exact = true) } },
            { scan -> scan.bars.firstNotNullOfOrNull { bar -> bar.items.firstOrNull { it.matches(wanted, exact = false) } } },
            { scan -> scan.items.firstOrNull { it.matches(wanted, exact = false) } },
        )
        for ((index, strategy) in strategies.withIndex()) {
            val item = scans.firstNotNullOfOrNull(strategy) ?: continue
            if (service.touchExecutor?.tapNode(item.node) == true) {
                Log.d(TAG, "Opened section '$section' with strategy $index")
                return true
            }
        }

        val revealed = scans.any { revealMoreEntries(it) }
        if (!revealed) Log.w(TAG, "Section '$section' not found on the screen")
        return false
    }

    private fun applicationRoots(): List<AccessibilityNodeInfo> {
        val service = CommandExecutorService.instance ?: return emptyList()
        val own = service.packageName
        val roots = ArrayList<AccessibilityNodeInfo>()
        service.rootInActiveWindow?.let(roots::add)
        service.windows.sortedByDescending { it.layer }.forEach { window -> window.root?.let(roots::add) }
        return roots.filter { it.packageName?.toString() != own }.distinctBy { it.windowId }
    }

    private fun selectedSection(scan: Scan): String? {
        // 1. A navigation bar with exactly one selected entry
        for (bar in scan.bars.sortedByDescending { it.bounds.centerY() }) {
            if (!bar.onEdgeOf(scan.screen)) continue
            val selected = bar.items.filter { isSelected(it.node) }
            if (selected.size == 1) return selected[0].label
        }
        // 2. Any single selected, labelled, clickable entry at an edge of the screen
        val loose = scan.items.filter { isSelected(it.node) && it.bounds.onEdgeOf(scan.screen) }
        return loose.singleOrNull()?.label
    }

    private fun scan(root: AccessibilityNodeInfo): Scan {
        val screen = Rect().also { root.getBoundsInScreen(it) }
        val bars = ArrayList<Bar>()
        val items = ArrayList<Item>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val node = queue.removeFirst()
            visited++

            val children = (0 until node.childCount).mapNotNull { node.getChild(it) }.filter { it.isVisibleToUser }
            val siblings = children.mapNotNull(::itemOf)
            items += siblings
            if (siblings.size in 2..MAX_BAR_ITEMS && isAligned(siblings)) {
                val bounds = Rect(siblings.first().bounds)
                siblings.forEach { bounds.union(it.bounds) }
                bars += Bar(siblings, bounds)
            }
            children.forEach(queue::add)
        }
        return Scan(bars, items, screen)
    }

    private fun itemOf(node: AccessibilityNodeInfo): Item? {
        if (node.isEditable || node.isPassword || !isClickable(node)) return null
        val label = label(node) ?: return null
        val bounds = Rect().also { node.getBoundsInScreen(it) }
        if (bounds.isEmpty) return null
        return Item(node, label, bounds)
    }

    private fun isClickable(node: AccessibilityNodeInfo): Boolean =
        node.isClickable || node.actionList.any { it.id == AccessibilityNodeInfo.ACTION_CLICK }

    private fun isAligned(items: List<Item>): Boolean {
        val maxHeight = items.maxOf { it.bounds.height() }
        val maxWidth = items.maxOf { it.bounds.width() }
        val sameRow = items.maxOf { it.bounds.centerY() } - items.minOf { it.bounds.centerY() } <= maxHeight / 2
        val sameColumn = items.maxOf { it.bounds.centerX() } - items.minOf { it.bounds.centerX() } <= maxWidth / 2
        return sameRow || sameColumn
    }

    private fun isSelected(node: AccessibilityNodeInfo, depth: Int = 0): Boolean {
        if (node.isSelected || node.collectionItemInfo?.isSelected == true || (node.isCheckable && node.isChecked)) {
            return true
        }
        if (depth >= MAX_STATE_DEPTH) return false
        return (0 until node.childCount).any { i -> node.getChild(i)?.let { isSelected(it, depth + 1) } == true }
    }

    /** Scrolls a bar that has more entries than fit on the screen. */
    private fun revealMoreEntries(scan: Scan): Boolean {
        for (bar in scan.bars) {
            var scrollable: AccessibilityNodeInfo? = bar.items.first().node.parent
            while (scrollable != null && !scrollable.isScrollable) scrollable = scrollable.parent
            scrollable ?: continue
            if (scrollable.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) ||
                scrollable.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
            ) {
                return true
            }
        }
        return false
    }

    private fun Item.matches(wanted: String, exact: Boolean): Boolean {
        val own = normalize(label)
        return if (exact) own == wanted else own.contains(wanted) || wanted.contains(own)
    }

    private fun Bar.onEdgeOf(screen: Rect): Boolean = bounds.onEdgeOf(screen)

    private fun Rect.onEdgeOf(screen: Rect): Boolean {
        val height = screen.height().coerceAtLeast(1)
        val width = screen.width().coerceAtLeast(1)
        val nearTop = centerY() - screen.top < height * EDGE_FRACTION
        val nearBottom = screen.bottom - centerY() < height * EDGE_FRACTION
        val nearSide = centerX() - screen.left < width * SIDE_FRACTION || screen.right - centerX() < width * SIDE_FRACTION
        return nearTop || nearBottom || nearSide
    }

    private fun normalize(text: String): String =
        text.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    private fun label(node: AccessibilityNodeInfo): String? {
        own(node)?.let { return it }
        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(node to 0)
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_LABEL_NODES) {
            val (current, depth) = queue.removeFirst()
            if (depth >= MAX_LABEL_DEPTH) continue
            for (i in 0 until current.childCount) {
                val child = current.getChild(i) ?: continue
                visited++
                own(child)?.let { return it }
                queue.add(child to depth + 1)
            }
        }
        return null
    }

    private fun own(node: AccessibilityNodeInfo): String? =
        listOf(node.text, node.contentDescription)
            .firstNotNullOfOrNull { it?.toString()?.trim()?.takeIf { text -> text.isNotEmpty() } }
            ?.take(MAX_LABEL_LENGTH)

    private companion object {
        const val TAG = "ScreenSectionDetector"
        const val MAX_NODES = 1500
        const val MAX_BAR_ITEMS = 10
        const val MAX_LABEL_LENGTH = 40
        const val MAX_LABEL_DEPTH = 3
        const val MAX_LABEL_NODES = 20
        const val MAX_STATE_DEPTH = 2
        const val EDGE_FRACTION = 0.25f
        const val SIDE_FRACTION = 0.25f
    }
}
