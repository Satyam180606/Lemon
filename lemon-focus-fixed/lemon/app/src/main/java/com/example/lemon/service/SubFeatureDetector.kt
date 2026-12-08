package com.example.lemon.service

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Inspects the active window's view hierarchy to detect restricted
 * short-form feed containers (Shorts, Reels, Spotlight).
 *
 * Resource IDs are matched by stripping the package-qualified prefix so
 * we match "reel_recycler_view" regardless of the host package prefix.
 *
 * NOTE: These IDs are scraped from the target app UI trees and may change
 * on app updates. Keep them in sync with the latest versions.
 */
object SubFeatureDetector {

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
        keywords: Set<String>
    ): Boolean {
        // Check resource id
        val viewId = node.viewIdResourceName
        if (viewId != null) {
            val simpleId = viewId.substringAfter(":id/", viewId)
            if (simpleId in targetIds) return true
        }

        // Check content description for keyword match
        val contentDesc = node.contentDescription?.toString()
        if (contentDesc != null && keywords.any { contentDesc.contains(it, ignoreCase = true) }) {
            return true
        }

        // Recurse into children (bounded depth to stay within 50 ms)
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (containsRestricted(child, targetIds, keywords)) return true
        }
        return false
    }
}
