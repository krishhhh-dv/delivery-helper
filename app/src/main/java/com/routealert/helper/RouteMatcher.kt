package com.routealert.helper

import android.content.Context
import android.location.Geocoder
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object RouteMatcher {

    sealed class MatchResult(
        val status: String,
        val title: String,
        val subtitle: String,
        val colorHex: String
    ) {
        class OnRoute(appName: String, distanceKm: Double, candidate: String) : MatchResult(
            status = "GREEN",
            title = "ON YOUR ROUTE ($appName)",
            subtitle = "${formatKm(distanceKm)} km from active drop · $candidate",
            colorHex = "#1B8A5A"
        )

        class OffRoute(appName: String, distanceKm: Double, candidate: String) : MatchResult(
            status = "RED",
            title = "OFF ROUTE ($appName)",
            subtitle = "${formatKm(distanceKm)} km away from active drop · $candidate",
            colorHex = "#C62828"
        )

        class CheckManually(appName: String, note: String) : MatchResult(
            status = "AMBER",
            title = "CHECK DROP ($appName)",
            subtitle = note,
            colorHex = "#D97706"
        )
    }

    private fun formatKm(km: Double): String = String.format(Locale.US, "%.1f", km)

    @Suppress("DEPRECATION")
    fun geocodeLocation(context: Context, query: String): Pair<Double, Double>? {
        if (!Geocoder.isPresent()) return null
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val results = geocoder.getFromLocationName(query, 1)
            val first = results?.firstOrNull() ?: return null
            Pair(first.latitude, first.longitude)
        } catch (_: Exception) {
            null
        }
    }

    fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2).pow(2.0)
        val c = 2 * asin(sqrt(a))
        return r * c
    }

    fun evaluateCandidate(
        context: Context,
        appName: String,
        candidateText: String?,
        cityHint: String = "Ahmedabad"
    ): MatchResult {
        val active = Prefs.getActiveDrop(context)
            ?: return MatchResult.CheckManually(appName, "Set your active drop-off in RouteAlert first")

        if (candidateText.isNullOrBlank()) {
            return MatchResult.CheckManually(appName, "Offer detected, but drop area text wasn't clear")
        }

        val query = if (candidateText.contains(cityHint, ignoreCase = true)) {
            candidateText
        } else {
            "$candidateText, $cityHint"
        }

        val coords = geocodeLocation(context, query)
            ?: return MatchResult.CheckManually(appName, "Couldn't map '$candidateText' — check manually")

        val distKm = haversineKm(active.lat, active.lng, coords.first, coords.second)
        val maxKm = Prefs.getMaxRadiusKm(context)

        return if (distKm <= maxKm) {
            MatchResult.OnRoute(appName, distKm, candidateText)
        } else {
            MatchResult.OffRoute(appName, distKm, candidateText)
        }
    }
}
