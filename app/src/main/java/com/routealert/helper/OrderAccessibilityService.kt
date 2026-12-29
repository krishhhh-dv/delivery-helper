package com.routealert.helper

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * STRICTLY READ-ONLY AccessibilityService.
 * - canPerformGestures="false" in accessibility_service_config.xml
 * - Never calls dispatchGesture(), performAction(ACTION_CLICK), or touches UI elements.
 * - Only reads visible text on delivery offer screens to show a visual route-match banner.
 */
class OrderAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastAlertFingerprint = ""
    private var lastAlertTimeMs = 0L

    private val monitoredKeywords = listOf(
        "zomato",
        "rapido",
        "porter"
    )

    private val offerKeywords = listOf(
        "accept",
        "new order",
        "pickup",
        "drop",
        "delivery",
        "ride request",
        "trip",
        "km"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString()?.lowercase(Locale.US) ?: return

        val appLabel = detectDeliveryApp(pkg) ?: return
        val root = rootInActiveWindow ?: return

        val lines = mutableListOf<String>()
        collectTextLines(root, lines, maxLines = 45)
        if (lines.isEmpty()) return

        val joinedLower = lines.joinToString(" ").lowercase(Locale.US)
        val looksLikeOffer = offerKeywords.count { joinedLower.contains(it) } >= 2
        if (!looksLikeOffer) return

        val candidateDrop = extractLikelyDropArea(lines)
        val fingerprint = "$appLabel|${candidateDrop ?: lines.take(4).joinToString(",")}"
        val now = System.currentTimeMillis()
        if (fingerprint == lastAlertFingerprint && (now - lastAlertTimeMs) < DEBOUNCE_MS) {
            return
        }
        lastAlertFingerprint = fingerprint
        lastAlertTimeMs = now

        val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(now))
        val sample = lines.take(5).joinToString(" · ").take(140)
        Prefs.addLog(applicationContext, "[$timeStr] $appLabel → Drop? '${candidateDrop ?: "unknown"}' | $sample")

        serviceScope.launch {
            val result = RouteMatcher.evaluateCandidate(
                context = applicationContext,
                appName = appLabel,
                candidateText = candidateDrop
            )
            OverlayBannerService.show(
                context = applicationContext,
                title = result.title,
                subtitle = result.subtitle,
                colorHex = result.colorHex
            )
        }
    }

    private fun detectDeliveryApp(packageName: String): String? {
        return when {
            packageName.contains("zomato") -> "Zomato"
            packageName.contains("rapido") -> "Rapido"
            packageName.contains("porter") || packageName.contains("resfeber") -> "Porter"
            monitoredKeywords.any { packageName.contains(it) } -> packageName
            else -> null
        }
    }

    private fun collectTextLines(
        node: AccessibilityNodeInfo?,
        out: MutableList<String>,
        maxLines: Int
    ) {
        if (node == null || out.size >= maxLines) return
        val txt = node.text?.toString()?.trim()
        if (!txt.isNullOrBlank() && txt.length in 2..120) {
            if (out.isEmpty() || out.last() != txt) {
                out.add(txt)
            }
        }
        for (i in 0 until node.childCount) {
            if (out.size >= maxLines) break
            collectTextLines(node.getChild(i), out, maxLines)
        }
    }

    private fun extractLikelyDropArea(lines: List<String>): String? {
        // Strategy 1: look for a line immediately following "Drop" / "Drop-off" / "Deliver to"
        for (i in lines.indices) {
            val lower = lines[i].lowercase(Locale.US)
            if (lower.startsWith("drop") || lower.contains("deliver to") || lower.contains("drop location")) {
                val afterColon = lines[i].substringAfter(":", "").trim()
                if (afterColon.length >= 4) return afterColon
                if (i + 1 < lines.size && lines[i + 1].length >= 4) return lines[i + 1]
            }
        }
        // Strategy 2: fallback to the first address-like line containing a comma
        return lines.firstOrNull { line ->
            line.contains(",") &&
                !line.lowercase(Locale.US).contains("accept") &&
                !line.lowercase(Locale.US).contains("km") &&
                line.length in 6..90
        }
    }

    override fun onInterrupt() {
        // Nothing to interrupt (no gestures performed).
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val DEBOUNCE_MS = 12_000L
    }
}
