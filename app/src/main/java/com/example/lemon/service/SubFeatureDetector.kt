package com.example.lemon.service

import android.view.accessibility.AccessibilityNodeInfo

object SubFeatureDetector {

    private val YOUTUBE_SHORTS_IDS = setOf(
        "reel_recycler_view",
        "shorts_container",
        "shorts_player",
        "reel_player",
        "shorts_video_player"
    )

    private val INSTAGRAM_REELS_IDS = setOf(
        "reels_viewer_container",
        "clips_video_container",
        "reels_video_view",
        "reels_tab",
        "clips_viewer"
    )

    private val SNAPCHAT_SPOTLIGHT_IDS = setOf(
        "spotlight_container",
        "carousel_story",
        "spotlight",
        "spotlight_player"
    )

    fun isRestrictedSubFeature(packageName: String, rootNode: AccessibilityNodeInfo?): Boolean {
        if (rootNode == null) return false

        return when (packageName) {
            "com.google.android.youtube" -> containsAnyId(rootNode, YOUTUBE_SHORTS_IDS, "Shorts")
            "com.instagram.android" -> containsAnyId(rootNode, INSTAGRAM_REELS_IDS, "Reels")
            "com.snapchat.android" -> containsAnyId(rootNode, SNAPCHAT_SPOTLIGHT_IDS, "Spotlight")
            else -> false
        }
    }

    private fun containsAnyId(
        node: AccessibilityNodeInfo,
        targetIds: Set<String>,
        targetKeyword: String
    ): Boolean {
        val viewId = node.viewIdResourceName
        if (viewId != null) {
            val simpleId = viewId.substringAfter(":id/")
            if (targetIds.contains(simpleId)) {
                return true
            }
        }

        val contentDesc = node.contentDescription
        if (contentDesc != null && contentDesc.contains(targetKeyword, ignoreCase = true)) {
            return true
        }

        val childCount = node.childCount
        for (i in 0 until childCount) {
            val child = node.getChild(i) ?: continue
            if (containsAnyId(child, targetIds, targetKeyword)) {
                return true
            }
        }
        return false
    }
}
