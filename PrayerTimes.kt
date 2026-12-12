package com.gebze.namaz

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

object PrayerTimes {
    val NAMES = listOf("İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı")
    private const val LAT = 40.80
    private const val LNG = 29.43
    private const val TZ = 3
    private const val TRMS = TZ * 3600000L

    // Diyanet verisi (Gebze), 8 Aralık 2026 - 8 Ocak 2027
    private val RAW = mapOf(
        "2026-12-08" to "06:35 08:06 12:59 15:20 17:41 19:07",
        "2026-12-09" to "06:36 08:07 12:59 15:20 17:41 19:07",
        "2026-12-10" to "06:37 08:08 13:00 15:21 17:41 19:07",
        "2026-12-11" to "06:38 08:09 13:00 15:21 17:42 19:08",
        "2026-12-12" to "06:38 08:10 13:01 15:21 17:42 19:08",
        "2026-12-13" to "06:39 08:11 13:01 15:21 17:42 19:08",
        "2026-12-14" to "06:40 08:11 13:02 15:21 17:42 19:08",
        "2026-12-15" to "06:40 08:12 13:02 15:22 17:42 19:09",
        "2026-12-16" to "06:41 08:13 13:03 15:22 17:43 19:09",
        "2026-12-17" to "06:42 08:13 13:03 15:22 17:43 19:09",
        "2026-12-18" to "06:42 08:14 13:04 15:23 17:43 19:10",
        "2026-12-19" to "06:43 08:15 13:04 15:23 17:44 19:10",
        "2026-12-20" to "06:43 08:15 13:05 15:23 17:44 19:10",
        "2026-12-21" to "06:44 08:16 13:05 15:24 17:44 19:11",
        "2026-12-22" to "06:44 08:16 13:06 15:24 17:45 19:11",
        "2026-12-23" to "06:45 08:17 13:06 15:25 17:45 19:12",
        "2026-12-24" to "06:45 08:17 13:07 15:25 17:46 19:12",
        "2026-12-25" to "06:46 08:18 13:07 15:26 17:47 19:13",
        "2026-12-26" to "06:46 08:18 13:08 15:27 17:47 19:14",
        "2026-12-27" to "06:47 08:18 13:08 15:27 17:48 19:14",
        "2026-12-28" to "06:47 08:19 13:09 15:28 17:48 19:15",
        "2026-12-29" to "06:47 08:19 13:09 15:29 17:49 19:15",
        "2026-12-30" to "06:47 08:19 13:10 15:29 17:50 19:16",
        "2026-12-31" to "06:48 08:19 13:10 15:30 17:51 19:17",
        "2027-01-01" to "06:48 08:20 13:10 15:31 17:52 19:18",
        "2027-01-02" to "06:48 08:20 13:11 15:32 17:52 19:18",
        "2027-01-03" to "06:48 08:20 13:11 15:32 17:53 19:19",
        "2027-01-04" to "06:48 08:20 13:12 15:33 17:54 19:20",
        "2027-01-05" to "06:49 08:20 13:12 15:34 17:55 19:21",
        "2027-01-06" to "06:49 08:20 13:13 15:35 17:56 19:22",
        "2027-01-07" to "06:49 08:20 13:13 15:36 17:57 19:22",
        "2027-01-08" to "06:49 08:20 13:14 15:37 17:58 19:23"
    )

    private fun sinD(x: Double) = sin(Math.toRadians(x))
    private fun cosD(x: Double) = cos(Math.toRadians(x))
    private fun tanD(x: Double) = tan(Math.toRadians(x))
    private fun fix(x: Double, m: Double) = ((x % m) + m) % m

    private fun utc(): Calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))

    // Tablo dışındaki günler için Diyanet'e göre ayarlanmış hesaplama
    private fun calc(y: Int, mo: Int, da: Int): List<Int> {
        val c = utc()
        c.clear()
        c.set(y, mo, da)
        val d = c.timeInMillis / 86400000.0 + 2440587.5 - 2451545.0
        val g = fix(357.529 + 0.98560028 * d, 360.0)
        val q = fix(280.459 + 0.98564736 * d, 360.0)
        val l = fix(q + 1.915 * sinD(g) + 0.02 * sinD(2 * g), 360.0)
        val e = 23.439 - 3.6e-7 * d
        val ra = fix(Math.toDegrees(atan2(cosD(e) * sinD(l), cosD(l))), 360.0) / 15.0
        val dec = Math.toDegrees(asin(sinD(e) * sinD(l)))
        val eq = q / 15.0 - ra
        val noon = 12.0 + TZ - LNG / 15.0 - (((eq + 12.0) % 24.0 + 24.0) % 24.0 - 12.0)
        fun t(a: Double) =
            Math.toDegrees(acos((-sinD(a) - sinD(dec) * sinD(LAT)) / (cosD(dec) * cosD(LAT)))) / 15.0
        val asr = -Math.toDegrees(atan(1.0 / (1.0 + tanD(abs(LAT - dec)))))
        val h = listOf(noon - t(18.0), noon - t(0.833), noon, noon + t(asr), noon + t(0.833), noon + t(17.0))
        val off = listOf(0.0, -7.0, 5.0, 4.0, 7.0, 0.0)
        return h.mapIndexed { i, x -> (x * 60.0 + off[i]).roundToInt() }
    }

    fun dayTimes(k: Int, now: Long): LongArray {
        val c = utc()
        c.timeInMillis = now + TRMS + k * 86400000L
        val y = c.get(Calendar.YEAR)
        val m = c.get(Calendar.MONTH)
        val d = c.get(Calendar.DAY_OF_MONTH)
        val key = "$y-${(m + 1).toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
        val mins = RAW[key]?.split(" ")?.map {
            val p = it.split(":")
            p[0].toInt() * 60 + p[1].toInt()
        } ?: calc(y, m, d)
        c.clear()
        c.set(y, m, d)
        val base = c.timeInMillis - TRMS
        return LongArray(6) { base + mins[it] * 60000L }
    }

    // Sıradaki vaktin sırası ve zamanı
    fun next(now: Long): Pair<Int, Long> {
        val t = dayTimes(0, now)
        val i = t.indexOfFirst { it > now }
        return if (i >= 0) Pair(i, t[i]) else Pair(0, dayTimes(1, now)[0])
    }
}
