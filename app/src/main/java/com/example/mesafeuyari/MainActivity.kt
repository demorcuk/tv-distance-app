package com.example.mesafeuyari

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private lateinit var rootLayout: FrameLayout
    private lateinit var statusText: TextView
    private lateinit var distanceText: TextView
    private lateinit var warningText: TextView
    private lateinit var endpointText: TextView
    private lateinit var settingsPanel: LinearLayout
    private lateinit var ipAddressInput: EditText
    private lateinit var saveButton: Button

    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("mesafe_uyari", Context.MODE_PRIVATE) }

    private var espAddress = ""
    private var settingsVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        rootLayout = findViewById(R.id.rootLayout)
        statusText = findViewById(R.id.statusText)
        distanceText = findViewById(R.id.distanceText)
        warningText = findViewById(R.id.warningText)
        endpointText = findViewById(R.id.endpointText)
        settingsPanel = findViewById(R.id.settingsPanel)
        ipAddressInput = findViewById(R.id.ipAddressInput)
        saveButton = findViewById(R.id.saveButton)

        espAddress = prefs.getString("esp_address", "") ?: ""
        ipAddressInput.setText(espAddress)
        updateEndpointLabel()

        saveButton.setOnClickListener { saveAddress() }
        ipAddressInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                saveAddress()
                true
            } else {
                false
            }
        }

        mainHandler.post(pollRunnable)
    }

    private val pollRunnable = object : Runnable {
        override fun run() {
            fetchDistance()
            mainHandler.postDelayed(this, 500)
        }
    }

    private fun fetchDistance() {
        if (espAddress.isBlank()) {
            showOffline("AYAR GEREKİYOR")
            return
        }

        executor.execute {
            var connection: HttpURLConnection? = null
            try {
                val address = espAddress.trim()
                val urlText = if (address.startsWith("http://") || address.startsWith("https://")) address else "http://$address"
                connection = (URL(urlText).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 1400
                    readTimeout = 1400
                    requestMethod = "GET"
                }
                val response = connection.inputStream.bufferedReader().use { it.readText() }.trim()
                val distance = Regex("""(\d+(?:[.,]\d+)?)""").find(response)?.groupValues?.get(1)
                    ?.replace(',', '.')?.toDoubleOrNull()

                mainHandler.post {
                    if (distance == null) {
                        showOffline("VERİ OKUNAMADI")
                    } else {
                        showDistance(distance)
                    }
                }
            } catch (_: Exception) {
                mainHandler.post { showOffline("ESP32 BAĞLANTISIZ") }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun showDistance(distance: Double) {
        val rounded = distance.toInt()
        distanceText.text = rounded.toString()
        statusText.text = "BAĞLI"
        statusText.setBackgroundColor(Color.parseColor("#15803D"))

        if (distance < 60.0) {
            rootLayout.setBackgroundColor(Color.parseColor("#A31515"))
            warningText.text = "LÜTFEN UZAKLAŞIN!"
            warningText.setTextColor(Color.WHITE)
        } else {
            rootLayout.setBackgroundColor(Color.parseColor("#07111F"))
            warningText.text = "MESAFE GÜVENLİ"
            warningText.setTextColor(Color.parseColor("#4ADE80"))
        }
    }

    private fun showOffline(label: String) {
        distanceText.text = "--"
        warningText.text = "ESP32 BAĞLANTISI BEKLENİYOR"
        warningText.setTextColor(Color.parseColor("#FDBA74"))
        statusText.text = label
        statusText.setBackgroundColor(Color.parseColor("#475569"))
        rootLayout.setBackgroundColor(Color.parseColor("#07111F"))
    }

    private fun updateEndpointLabel() {
        endpointText.text = if (espAddress.isBlank()) {
            "ESP32: ayarlanmadı - uzak kumandanın merkez tuşuna basın"
        } else {
            "ESP32: $espAddress"
        }
    }

    private fun saveAddress() {
        val address = ipAddressInput.text.toString().trim()
        if (address.isBlank()) return
        espAddress = address
        prefs.edit().putString("esp_address", address).apply()
        updateEndpointLabel()
        hideSettings()
    }

    private fun showSettings() {
        settingsVisible = true
        ipAddressInput.setText(espAddress)
        settingsPanel.visibility = View.VISIBLE
        ipAddressInput.requestFocus()
    }

    private fun hideSettings() {
        settingsVisible = false
        settingsPanel.visibility = View.GONE
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (settingsVisible) {
            if (keyCode == KeyEvent.KEYCODE_BACK) {
                hideSettings()
                return true
            }
        } else if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
            keyCode == KeyEvent.KEYCODE_ENTER ||
            keyCode == KeyEvent.KEYCODE_MENU
        ) {
            showSettings()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(pollRunnable)
        executor.shutdownNow()
        super.onDestroy()
    }
}
