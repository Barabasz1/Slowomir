package com.zpi.slowomir.overlay.log

/**
 * Identifies the UI element a gesture was aimed at, the same way predictions identify an element
 * (package, resource id, hierarchy path, label), so it can be found again wherever it is on the screen.
 *
 * [relX] and [relY] tell where inside the element the gesture landed (0..1 of its width and height).
 */
data class UiNodeTarget(
    val packageName: String,
    val resourceId: String?,
    val hierarchyPath: String?,
    val labelHash: String?,
    val label: String?,
    val relX: Float,
    val relY: Float,
) {
    fun toArguments(): Map<String, Any?> = mapOf(
        "targetPackage" to packageName,
        "targetResourceId" to resourceId,
        "targetPath" to hierarchyPath,
        "targetLabelHash" to labelHash,
        "targetLabel" to label,
        "targetRelX" to relX,
        "targetRelY" to relY,
    )

    fun toDescriptor(type: ActionType) = ActionDescriptor(
        type = type,
        packageName = packageName,
        resourceId = resourceId,
        hierarchyPath = hierarchyPath,
        labelHash = labelHash,
        label = label,
    )

    companion object {
        fun fromArguments(arguments: Map<String, Any?>): UiNodeTarget? {
            val packageName = arguments["targetPackage"]?.toString()?.takeIf { it.isNotBlank() } ?: return null
            val resourceId = arguments["targetResourceId"]?.toString()
            val path = arguments["targetPath"]?.toString()
            val labelHash = arguments["targetLabelHash"]?.toString()
            if (resourceId == null && path == null && labelHash == null) return null
            return UiNodeTarget(
                packageName = packageName,
                resourceId = resourceId,
                hierarchyPath = path,
                labelHash = labelHash,
                label = arguments["targetLabel"]?.toString(),
                relX = (arguments["targetRelX"] as? Number)?.toFloat() ?: 0.5f,
                relY = (arguments["targetRelY"] as? Number)?.toFloat() ?: 0.5f,
            )
        }
    }
}
