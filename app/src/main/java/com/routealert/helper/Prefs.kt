package com.routealert.helper

import android.content.Context
import org.json.JSONArray

object Prefs {
    private const val PREF_NAME = "route_alert_prefs"
    private const val KEY_DROP_NAME = "active_drop_name"
    private const val KEY_DROP_LAT = "active_drop_lat"
    private const val KEY_DROP_LNG = "active_drop_lng"
    private const val KEY_MAX_KM = "max_detour_km"
    private const val KEY_LOGS = "captured_order_logs"
    private const val MAX_LOG_ITEMS = 15

    fun setActiveDrop(context: Context, name: String, lat: Double, lng: Double) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_DROP_NAME, name)
            .putLong(KEY_DROP_LAT, java.lang.Double.doubleToRawLongBits(lat))
            .putLong(KEY_DROP_LNG, java.lang.Double.doubleToRawLongBits(lng))
            .apply()
    }

    fun clearActiveDrop(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .remove(KEY_DROP_NAME)
            .remove(KEY_DROP_LAT)
            .remove(KEY_DROP_LNG)
            .apply()
    }

    fun getActiveDrop(context: Context): ActiveDrop? {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val name = sp.getString(KEY_DROP_NAME, null) ?: return null
        if (!sp.contains(KEY_DROP_LAT) || !sp.contains(KEY_DROP_LNG)) return null
        val lat = java.lang.Double.longBitsToDouble(sp.getLong(KEY_DROP_LAT, 0L))
        val lng = java.lang.Double.longBitsToDouble(sp.getLong(KEY_DROP_LNG, 0L))
        return ActiveDrop(name, lat, lng)
    }

    fun setMaxRadiusKm(context: Context, km: Double) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_MAX_KM, km.toFloat())
            .apply()
    }

    fun getMaxRadiusKm(context: Context): Double {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getFloat(KEY_MAX_KM, 3.0f).toDouble()
    }

    fun addLog(context: Context, entry: String) {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val existing = getLogs(context).toMutableList()
        existing.add(0, entry)
        val trimmed = existing.take(MAX_LOG_ITEMS)
        val json = JSONArray()
        trimmed.forEach { json.put(it) }
        sp.edit().putString(KEY_LOGS, json.toString()).apply()
    }

    fun getLogs(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LOGS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clearLogs(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .remove(KEY_LOGS)
            .apply()
    }
}

data class ActiveDrop(
    val name: String,
    val lat: Double,
    val lng: Double
)
