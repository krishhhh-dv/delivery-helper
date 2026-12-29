package com.routealert.helper

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.slider.Slider
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvOverlayStatus: TextView
    private lateinit var tvAccessStatus: TextView
    private lateinit var tvActiveRoute: TextView
    private lateinit var tvDetourLabel: TextView
    private lateinit var tvOrderLogs: TextView
    private lateinit var etActiveDrop: TextInputEditText
    private lateinit var sliderDetour: Slider

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvOverlayStatus = findViewById(R.id.tvOverlayStatus)
        tvAccessStatus = findViewById(R.id.tvAccessStatus)
        tvActiveRoute = findViewById(R.id.tvActiveRoute)
        tvDetourLabel = findViewById(R.id.tvDetourLabel)
        tvOrderLogs = findViewById(R.id.tvOrderLogs)
        etActiveDrop = findViewById(R.id.etActiveDrop)
        sliderDetour = findViewById(R.id.sliderDetour)

        findViewById<Button>(R.id.btnOverlayPerm).setOnClickListener {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }

        findViewById<Button>(R.id.btnAccessPerm).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btnSetDrop).setOnClickListener {
            val input = etActiveDrop.text?.toString()?.trim().orEmpty()
            if (input.isBlank()) {
                Toast.makeText(this, "Enter an area or landmark first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            findViewById<Button>(R.id.btnSetDrop).isEnabled = false
            lifecycleScope.launch(Dispatchers.IO) {
                val coords = RouteMatcher.geocodeLocation(this@MainActivity, input)
                withContext(Dispatchers.Main) {
                    findViewById<Button>(R.id.btnSetDrop).isEnabled = true
                    if (coords != null) {
                        Prefs.setActiveDrop(this@MainActivity, input, coords.first, coords.second)
                        Toast.makeText(this@MainActivity, "Active drop-off saved!", Toast.LENGTH_SHORT).show()
                        refreshUi()
                    } else {
                        Toast.makeText(
                            this@MainActivity,
                            "Couldn't locate '$input'. Add city name (e.g., Ahmedabad).",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }

        findViewById<Button>(R.id.btnClearDrop).setOnClickListener {
            Prefs.clearActiveDrop(this)
            etActiveDrop.setText("")
            refreshUi()
        }

        sliderDetour.value = Prefs.getMaxRadiusKm(this).toFloat().coerceIn(1.0f, 10.0f)
        updateDetourLabel(sliderDetour.value.toDouble())
        sliderDetour.addOnChangeListener { _, value, _ ->
            Prefs.setMaxRadiusKm(this, value.toDouble())
            updateDetourLabel(value.toDouble())
        }

        findViewById<Button>(R.id.btnTestGreen).setOnClickListener {
            if (!ensureOverlayReady()) return@setOnClickListener
            OverlayBannerService.show(
                this,
                "ON YOUR ROUTE (Zomato)",
                "1.2 km from active drop · Sample Area",
                "#1B8A5A"
            )
        }

        findViewById<Button>(R.id.btnTestRed).setOnClickListener {
            if (!ensureOverlayReady()) return@setOnClickListener
            OverlayBannerService.show(
                this,
                "OFF ROUTE (Porter)",
                "6.8 km away from active drop · Sample Area",
                "#C62828"
            )
        }

        findViewById<Button>(R.id.btnClearLogs).setOnClickListener {
            Prefs.clearLogs(this)
            refreshUi()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshUi()
    }

    private fun ensureOverlayReady(): Boolean {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Grant 'Display Over Other Apps' first", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    private fun updateDetourLabel(km: Double) {
        tvDetourLabel.text = String.format(Locale.US, "Match radius: %.1f km", km)
    }

    private fun refreshUi() {
        val overlayOk = Settings.canDrawOverlays(this)
        tvOverlayStatus.text = if (overlayOk) "Overlay Banner: Ready ✓" else "Overlay Banner: Not granted"

        val accessOk = isAccessibilityEnabled()
        tvAccessStatus.text = if (accessOk) "Read-Only Scanner: Active ✓" else "Read-Only Scanner: Not enabled"

        val active = Prefs.getActiveDrop(this)
        tvActiveRoute.text = if (active != null) {
            String.format(Locale.US, "Active: %s (%.4f, %.4f)", active.name, active.lat, active.lng)
        } else {
            "No active drop-off set yet."
        }

        val logs = Prefs.getLogs(this)
        tvOrderLogs.text = if (logs.isEmpty()) {
            "No delivery pop-ups captured yet. Open Rapido, Porter, or Zomato while the scanner is enabled."
        } else {
            logs.joinToString("

")
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.contains(packageName) &&
            enabled.contains(OrderAccessibilityService::class.java.simpleName)
    }
}
