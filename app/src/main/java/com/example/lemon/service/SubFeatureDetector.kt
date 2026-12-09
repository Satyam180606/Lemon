package com.example.lemon.service

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Detects when the user is INSIDE a short-form feed (Reels / Shorts / Spotlight).
 *
 * Important: the app's bottom-nav tab ("Reels", "Shorts", "Spotlight") exists on every
 * screen, so its mere presence must never count. We only match:
 *   1. a visible full-screen viewer container by resource id, or
 *   2. a nav tab that is currently SELECTED (user is on that tab).
 */
object SubFeatureDetector {

    private const val MAX_DEPTH = 25

    private class Rule(val viewerIds: Set<String>, val selectedTabKeywords: Set<String>)

    private val RULES = mapOf(
        "com.google.android.youtube" to Rule(
            viewerIds = setOf(
                "reel_recycler_view", "shorts_container", "shorts_player",
                "reel_player", "shorts_video_player"
            ),
            selectedTabKeywords = setOf("shorts")
        ),
        "com.instagram.android" to Rule(
            viewerIds = setOf(
                "reels_viewer_container", "clips_video_container", "reels_video_view",
                "clips_viewer", "ig_reel_chaining_unit_container"
            ),
            selectedTabKeywords = setOf("reels")
        ),
        "com.snapchat.android" to Rule(
            viewerIds = setOf("spotlight_container", "spotlight_player"),
            selectedTabKeywords = setOf("spotlight")
        )
    )

    fun isRestrictedSubFeature(packageName: String, rootNode: AccessibilityNodeInfo?): Boolean {
        rootNode ?: return false
        val rule = RULES[packageName] ?: return false
        return matches(rootNode, rule, 0)
    }

    @Suppress("DEPRECATION")
    private fun matches(node: AccessibilityNodeInfo, rule: Rule, depth: Int): Boolean {
        if (depth > MAX_DEPTH) return false

        val simpleId = node.viewIdResourceName?.substringAfter(":id/")
        if (simpleId != null && simpleId in rule.viewerIds && node.isVisibleToUser) return true

        if (node.isSelected) {
            val label = (node.contentDescription ?: node.text)?.toString()
            if (label != null && rule.selectedTabKeywords.any { label.contains(it, ignoreCase = true) }) {
                return true
            }
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = matches(child, rule, depth + 1)
            child.recycle()
            if (found) return true
        }
        return false
    }
}
