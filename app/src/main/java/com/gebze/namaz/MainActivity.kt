package com.gebze.namaz

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var wv: WebView
    private var lastTry = 0L

    inner class Bridge {
        @JavascriptInterface
        fun getLoc(): String {
            val l = LocationStore.load(this@MainActivity)
            return JSONObject().put("lat", l.lat).put("lng", l.lng).put("name", l.name).toString()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wv = WebView(this)
        wv.settings.javaScriptEnabled = true
        wv.settings.domStorageEnabled = true
        wv.addJavascriptInterface(Bridge(), "Native")
        setContentView(wv)
        wv.loadUrl("file:///android_asset/index.html")
        if (!hasPermission()) {
            requestPermissions(
                arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION),
                1
            )
        }
    }

    override fun onResume() {
        super.onResume()
        updateLocation()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        updateLocation()
    }

    private fun hasPermission(): Boolean =
        Build.VERSION.SDK_INT < 23 ||
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun updateLocation() {
        val now = System.currentTimeMillis()
        if (!hasPermission() || now - lastTry < 10000L) return
        lastTry = now
        LocationFetcher.fetch(this) { lat, lng ->
            Thread {
                val old = LocationStore.load(this)
                val moved = distKm(old.lat, old.lng, lat, lng)
                val name = if (moved < 3.0) old.name else PlaceNamer.name(this, lat, lng)
                LocationStore.save(this, Loc(lat, lng, name))
                CountdownWidget.refreshAll(this)
                runOnUiThread { wv.evaluateJavascript("window.setLoc && window.setLoc()", null) }
            }.start()
        }
    }
}
