package com.example.lemon.service

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Inspects the active window's view hierarchy to detect restricted
 * short-form feed containers (Shorts, Reels, Spotlight).
 */
object SubFeatureDetector {

    private const val MAX_TRAVERSAL_DEPTH = 20

    private val YOUTUBE_SHORTS_IDS = setOf(
        "reel_recycler_view",
        "shorts_container",
        "shorts_player",
        "reel_player",
        "shorts_video_player",
        "shorts_shelf_item_list"
    )

    private val INSTAGRAM_REELS_IDS = setOf(
        "reels_viewer_container",
        "clips_video_container",
        "reels_video_view",
        "reels_tab",
        "clips_viewer",
        "ig_reel_chaining_unit_container"
    )

    private val SNAPCHAT_SPOTLIGHT_IDS = setOf(
        "spotlight_container",
        "carousel_story",
        "spotlight",
        "spotlight_player",
        "stories_feed_view"
    )

    private val YOUTUBE_SHORTS_KEYWORDS = setOf("shorts", "reel")
    private val INSTAGRAM_REELS_KEYWORDS = setOf("reels", "reel", "clips")
    private val SNAPCHAT_SPOTLIGHT_KEYWORDS = setOf("spotlight", "stories")

    fun isRestrictedSubFeature(packageName: String, rootNode: AccessibilityNodeInfo?): Boolean {
        rootNode ?: return false
        return when (packageName) {
            "com.google.android.youtube" ->
                containsRestricted(rootNode, YOUTUBE_SHORTS_IDS, YOUTUBE_SHORTS_KEYWORDS)
            "com.instagram.android" ->
                containsRestricted(rootNode, INSTAGRAM_REELS_IDS, INSTAGRAM_REELS_KEYWORDS)
            "com.snapchat.android" ->
                containsRestricted(rootNode, SNAPCHAT_SPOTLIGHT_IDS, SNAPCHAT_SPOTLIGHT_KEYWORDS)
            else -> false
        }
    }

    private fun containsRestricted(
        node: AccessibilityNodeInfo,
        targetIds: Set<String>,
        keywords: Set<String>,
        depth: Int = 0
    ): Boolean {
        if (depth > MAX_TRAVERSAL_DEPTH) return false

        val viewId = node.viewIdResourceName
        if (viewId != null) {
            val simpleId = viewId.substringAfter(":id/", viewId)
            if (simpleId in targetIds) return true
        }

        val contentDesc = node.contentDescription?.toString()
        if (contentDesc != null && keywords.any { contentDesc.contains(it, ignoreCase = true) }) {
            return true
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (containsRestricted(child, targetIds, keywords, depth + 1)) return true
        }
        return false
    }
}
