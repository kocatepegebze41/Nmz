package com.gebze.namaz

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class Loc(val lat: Double, val lng: Double, val name: String)

// İki nokta arası mesafe (km)
fun distKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    return 2 * 6371.0 * asin(sqrt(h))
}

// Son konumu telefonda saklar (widget de buradan okur)
object LocationStore {
    private const val PREFS = "loc"
    val DEFAULT = Loc(40.80, 29.43, "Kocaeli · Gebze")

    fun load(ctx: Context): Loc {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lat = p.getString("lat", null)?.toDoubleOrNull()
        val lng = p.getString("lng", null)?.toDoubleOrNull()
        val name = p.getString("name", null)
        return if (lat != null && lng != null && !name.isNullOrEmpty()) Loc(lat, lng, name) else DEFAULT
    }

    fun save(ctx: Context, l: Loc) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("lat", l.lat.toString())
            .putString("lng", l.lng.toString())
            .putString("name", l.name)
            .apply()
    }
}

// Konumu bulur: önce son bilinen konum, yoksa tek seferlik güncelleme
object LocationFetcher {
    @SuppressLint("MissingPermission")
    fun fetch(ctx: Context, done: (Double, Double) -> Unit) {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        var best: Location? = null
        for (p in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)) {
            try {
                val l = lm.getLastKnownLocation(p)
                val cur = best
                if (l != null && (cur == null || l.time > cur.time)) best = l
            } catch (e: Exception) {
            }
        }
        val b = best
        if (b != null && System.currentTimeMillis() - b.time < 30 * 60000L) {
            done(b.latitude, b.longitude)
            return
        }
        val provider = when {
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> null
        }
        if (provider == null) {
            if (b != null) done(b.latitude, b.longitude)
            return
        }
        try {
            lm.requestSingleUpdate(provider, object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    done(location.latitude, location.longitude)
                }

                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }, Looper.getMainLooper())
        } catch (e: Exception) {
            if (b != null) done(b.latitude, b.longitude)
        }
    }
}

// Yer adı: önce telefonun adres servisi (İl · İlçe), olmazsa en yakın il
object PlaceNamer {
    private const val PROVINCES = "Adana,37.00,35.32;Adıyaman,37.76,38.28;Afyonkarahisar,38.76,30.54;Ağrı,39.72,43.05;Aksaray,38.37,34.03;Amasya,40.65,35.83;Ankara,39.93,32.86;Antalya,36.90,30.70;Ardahan,41.11,42.70;Artvin,41.18,41.82;Aydın,37.85,27.85;Balıkesir,39.65,27.88;Bartın,41.64,32.34;Batman,37.88,41.13;Bayburt,40.26,40.23;Bilecik,40.14,29.98;Bingöl,38.88,40.50;Bitlis,38.40,42.11;Bolu,40.73,31.61;Burdur,37.72,30.29;Bursa,40.19,29.06;Çanakkale,40.15,26.41;Çankırı,40.60,33.62;Çorum,40.55,34.95;Denizli,37.78,29.09;Diyarbakır,37.91,40.24;Düzce,40.84,31.16;Edirne,41.68,26.56;Elazığ,38.67,39.22;Erzincan,39.75,39.49;Erzurum,39.90,41.27;Eskişehir,39.78,30.52;Gaziantep,37.07,37.38;Giresun,40.91,38.39;Gümüşhane,40.46,39.48;Hakkari,37.58,43.74;Hatay,36.40,36.35;Iğdır,39.92,44.05;Isparta,37.76,30.55;İstanbul,41.01,28.98;İzmir,38.42,27.14;Kahramanmaraş,37.58,36.94;Karabük,41.20,32.63;Karaman,37.18,33.23;Kars,40.60,43.10;Kastamonu,41.39,33.78;Kayseri,38.72,35.49;Kırıkkale,39.85,33.51;Kırklareli,41.74,27.23;Kırşehir,39.15,34.17;Kilis,36.72,37.12;Kocaeli,40.77,29.92;Konya,37.87,32.48;Kütahya,39.42,29.98;Malatya,38.35,38.31;Manisa,38.61,27.43;Mardin,37.31,40.74;Mersin,36.80,34.64;Muğla,37.22,28.36;Muş,38.74,41.49;Nevşehir,38.62,34.71;Niğde,37.97,34.68;Ordu,40.98,37.88;Osmaniye,37.07,36.25;Rize,41.02,40.52;Sakarya,40.69,30.44;Samsun,41.29,36.33;Siirt,37.93,41.94;Sinop,42.03,35.15;Sivas,39.75,37.02;Şanlıurfa,37.16,38.80;Şırnak,37.52,42.46;Tekirdağ,40.98,27.51;Tokat,40.31,36.55;Trabzon,41.00,39.72;Tunceli,39.11,39.55;Uşak,38.68,29.41;Van,38.50,43.38;Yalova,40.65,29.27;Yozgat,39.82,34.81;Zonguldak,41.46,31.80"

    @Suppress("DEPRECATION")
    fun name(ctx: Context, lat: Double, lng: Double): String {
        try {
            if (Geocoder.isPresent()) {
                val a = Geocoder(ctx, Locale("tr", "TR")).getFromLocation(lat, lng, 1)?.firstOrNull()
                if (a != null) {
                    val prov = clean(a.adminArea)
                    val dist = clean(a.subAdminArea ?: a.locality)
                    val n = listOf(prov, dist).filter { it.isNotEmpty() }.distinct().joinToString(" · ")
                    if (n.isNotEmpty()) return n
                }
            }
        } catch (e: Exception) {
        }
        return nearest(lat, lng)
    }

    private fun clean(s: String?): String =
        s?.replace(" Province", "")?.replace(" İli", "")?.trim() ?: ""

    private fun nearest(lat: Double, lng: Double): String {
        var best = ""
        var bd = Double.MAX_VALUE
        for (e in PROVINCES.split(";")) {
            val p = e.split(",")
            val d = distKm(lat, lng, p[1].toDouble(), p[2].toDouble())
            if (d < bd) {
                bd = d
                best = p[0]
            }
        }
        return if (bd > 300) String.format(Locale.US, "%.2f, %.2f", lat, lng) else "$best civarı"
    }
}
