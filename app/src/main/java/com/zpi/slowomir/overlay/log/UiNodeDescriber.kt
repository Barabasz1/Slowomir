package com.zpi.slowomir.overlay.log

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.zpi.slowomir.overlay.log.db.ActionDefEntity
import com.zpi.slowomir.overlay.macro.MacroPlaybackState
import com.zpi.slowomir.overlay.services.CommandExecutorService
import com.zpi.slowomir.prediction.PredictionNodeMatcher
import com.zpi.slowomir.utils.ScreenPoint
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UiNodeDescriber @Inject constructor(
    private val playbackState: MacroPlaybackState,
) {

    private class PathEntry(val node: AccessibilityNodeInfo, val indexInParent: Int)

    /** Where a gesture should really be performed, and the element it is aimed at (null for blank space). */
    data class AimedPoint(val x: Float, val y: Float, val target: UiNodeTarget?)

    /**
     * Decides where to perform a gesture meant for the screen point ([x], [y]).
     *
     * A [saved] target (from a recorded macro) is looked up in the current screen, so the gesture still hits the
     * element after it moved; when it cannot be found the original point is used. Without a saved target the element
     * under the point is described, or nothing when the point is blank space or a macro is playing.
     */
    fun aim(saved: UiNodeTarget?, x: Float, y: Float): AimedPoint {
        if (saved == null) return AimedPoint(x, y, targetAt(x, y))
        val point = try {
            locate(saved)
        } catch (e: Exception) {
            Log.w(TAG, "Could not locate ${saved.label ?: saved.resourceId}", e)
            null
        }
        return AimedPoint(point?.x ?: x, point?.y ?: y, saved)
    }

    private fun targetAt(x: Float, y: Float): UiNodeTarget? {
        if (!ActionLogConfig.isEnabled || playbackState.isPlaying) return null
        return try {
            val service = CommandExecutorService.instance ?: return null
            val root = findRootAt(service, x.toInt(), y.toInt()) ?: return null
            targetInRoot(root, x.toInt(), y.toInt())
        } catch (e: Exception) {
            Log.w(TAG, "Could not describe the element at ($x, $y)", e)
            null
        }
    }

    /** The point inside the one element on screen matching [target], or null when there is none or several. */
    private fun locate(target: UiNodeTarget): ScreenPoint? {
        val service = CommandExecutorService.instance ?: return null
        val definition = ActionDefEntity(
            actionHash = ActionHasher.hash(target.toDescriptor(ActionType.UI_CLICK)),
            actionType = ActionType.UI_CLICK,
            packageName = target.packageName,
            resourceId = target.resourceId,
            hierarchyPath = target.hierarchyPath,
            labelHash = target.labelHash,
        )
        val roots = (service.windows.sortedByDescending { it.layer }.mapNotNull { it.root } +
                listOfNotNull(service.rootInActiveWindow))
            .filter { it.packageName?.toString() == target.packageName }

        val bounds = Rect()
        for (root in roots) {
            val matches = PredictionNodeMatcher.findMatchingNodes(root, definition)
            if (matches.size != 1) continue
            matches[0].getBoundsInScreen(bounds)
            if (bounds.isEmpty) continue
            return ScreenPoint(
                bounds.left + target.relX * bounds.width(),
                bounds.top + target.relY * bounds.height(),
            )
        }
        return null
    }

    private class Hit(val descriptor: ActionDescriptor, val bounds: Rect, val interactive: Boolean)

    /**
     * The element under the point as a [UiNodeTarget], or null for blank space: a container that cannot be clicked
     * or scrolled and shows no text says nothing about where the gesture belongs, so it is replayed by position.
     */
    internal fun targetInRoot(root: AccessibilityNodeInfo, x: Int, y: Int): UiNodeTarget? {
        val hit = hitInRoot(root, x, y) ?: return null
        if (!hit.interactive || hit.bounds.isEmpty) return null
        val d = hit.descriptor
        return UiNodeTarget(
            packageName = d.packageName ?: return null,
            resourceId = d.resourceId,
            hierarchyPath = d.hierarchyPath,
            labelHash = d.labelHash,
            label = d.label,
            relX = ((x - hit.bounds.left).toFloat() / hit.bounds.width()).coerceIn(0f, 1f),
            relY = ((y - hit.bounds.top).toFloat() / hit.bounds.height()).coerceIn(0f, 1f),
        )
    }

    internal fun resolveInRoot(root: AccessibilityNodeInfo, x: Int, y: Int): ActionDescriptor? =
        hitInRoot(root, x, y)?.descriptor

    private fun hitInRoot(root: AccessibilityNodeInfo, x: Int, y: Int): Hit? {
        val chain = findBestTargetChain(root, x, y) ?: return null
        val target = chain.last().node

        val packageName = chain.asReversed()
            .firstNotNullOfOrNull { it.node.packageName?.toString()?.takeIf { name -> name.isNotBlank() } }
            ?: return null

        val path = HierarchyPath.format(
            chain.map { HierarchyPath.segment(it.node.className, it.indexInParent) }
        )
        val label = labelOf(target, lowercase = false) ?: descendantLabel(target, lowercase = false)

        val descriptor = ActionDescriptor(
            type = ActionType.UI_CLICK,
            packageName = packageName,
            resourceId = target.viewIdResourceName?.takeIf { it.isNotBlank() },
            hierarchyPath = path.takeIf { it.isNotEmpty() },
            labelHash = label?.let { ActionHasher.sha256Hex(it.lowercase(Locale.ROOT)) },
            label = label,
        )
        val bounds = Rect().also { target.getBoundsInScreen(it) }
        val interactive = isClickable(target) || target.isLongClickable || target.isScrollable || label != null
        return Hit(descriptor, bounds, interactive)
    }

    private fun findRootAt(service: AccessibilityService, x: Int, y: Int): AccessibilityNodeInfo? {
        val ownPackage = service.packageName
        val bounds = Rect()

        val windowHit = service.windows
            .sortedByDescending { it.layer }
            .firstNotNullOfOrNull { window ->
                window.getBoundsInScreen(bounds)
                val windowRoot = window.root
                val isOwnOverlay = windowRoot?.packageName?.toString() == ownPackage &&
                        window.type != AccessibilityWindowInfo.TYPE_APPLICATION
                if (bounds.contains(x, y) && windowRoot != null && !isOwnOverlay) windowRoot else null
            }
        if (windowHit != null) return windowHit

        val active = service.rootInActiveWindow
        if (active != null) {
            active.getBoundsInScreen(bounds)
            if (bounds.contains(x, y)) return active
        }

        return null
    }

    private fun findBestTargetChain(root: AccessibilityNodeInfo, x: Int, y: Int): List<PathEntry>? {
        val bounds = Rect()
        var bestClickable: List<PathEntry>? = null
        var bestClickableArea = Long.MAX_VALUE
        var bestClickableEnabled = false
        var bestFallback: List<PathEntry>? = null
        var bestFallbackArea = Long.MAX_VALUE
        val currentChain = ArrayList<PathEntry>()

        fun dfs(node: AccessibilityNodeInfo, indexInParent: Int, depth: Int) {
            node.getBoundsInScreen(bounds)
            val containsPoint = x >= bounds.left && x < bounds.right && y >= bounds.top && y < bounds.bottom
            if (!containsPoint && depth > 0) return

            currentChain.add(PathEntry(node, indexInParent))
            if (containsPoint) {
                val width = (bounds.right - bounds.left).coerceAtLeast(0).toLong()
                val height = (bounds.bottom - bounds.top).coerceAtLeast(0).toLong()
                val nodeArea = width * height

                if (isClickable(node)) {
                    val enabled = node.isEnabled
                    if (bestClickable == null ||
                        (enabled && !bestClickableEnabled) ||
                        (enabled == bestClickableEnabled && (
                                nodeArea < bestClickableArea ||
                                        (nodeArea == bestClickableArea && currentChain.size > bestClickable!!.size)
                                ))
                    ) {
                        bestClickable = currentChain.toList()
                        bestClickableArea = nodeArea
                        bestClickableEnabled = enabled
                    }
                } else if (LOG_NON_CLICKABLE_TARGETS) {
                    if (bestFallback == null ||
                        nodeArea < bestFallbackArea ||
                        (nodeArea == bestFallbackArea && currentChain.size > bestFallback!!.size)
                    ) {
                        bestFallback = currentChain.toList()
                        bestFallbackArea = nodeArea
                    }
                }
            }

            if (depth < MAX_DEPTH) {
                for (i in node.childCount - 1 downTo 0) {
                    val child = node.getChild(i) ?: continue
                    if (!child.isVisibleToUser) continue
                    dfs(child, i, depth + 1)
                }
            }

            currentChain.removeAt(currentChain.lastIndex)
        }

        dfs(root, 0, 0)
        return bestClickable ?: bestFallback
    }

    companion object {
        private const val TAG = "UiNodeDescriber"
        private const val MAX_DEPTH = 80
        private const val MAX_LABEL_LENGTH = 100
        private const val MAX_LABEL_SCAN_DEPTH = 3
        private const val MAX_LABEL_SCAN_NODES = 40
        private const val LOG_NON_CLICKABLE_TARGETS = true

        internal fun isClickable(node: AccessibilityNodeInfo): Boolean =
            node.isClickable || node.actionList.orEmpty().any { it.id == AccessibilityNodeInfo.ACTION_CLICK }

        internal fun labelOf(node: AccessibilityNodeInfo, lowercase: Boolean = true): String? {
            if (node.isPassword) return null
            val candidates = if (node.isEditable) {
                listOf(node.hintText, node.contentDescription)
            } else {
                listOf(node.text, node.contentDescription)
            }
            return candidates.firstNotNullOfOrNull { normalizeLabel(it, lowercase) }
        }

        internal fun normalizeLabel(value: CharSequence?, lowercase: Boolean = true): String? =
            value?.toString()
                ?.trim()
                ?.take(MAX_LABEL_LENGTH)
                ?.let { if (lowercase) it.lowercase(Locale.ROOT) else it }
                ?.takeIf { it.isNotEmpty() }

        internal fun descendantLabel(root: AccessibilityNodeInfo, lowercase: Boolean = true): String? {
            val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
            queue.add(root to 0)
            var visited = 0
            while (queue.isNotEmpty() && visited < MAX_LABEL_SCAN_NODES) {
                val (node, depth) = queue.removeFirst()
                if (depth >= MAX_LABEL_SCAN_DEPTH) continue
                for (i in 0 until node.childCount) {
                    val child = node.getChild(i) ?: continue
                    if (!child.isVisibleToUser) continue
                    visited++
                    labelOf(child, lowercase)?.let { return it }
                    queue.add(child to depth + 1)
                }
            }
            return null
        }
    }
}