package org.navgurukul.geometry.g38

import org.navgurukul.geometry.core.geo.V3
import kotlin.math.asin
import kotlin.math.atan2

// The Earth, coarse and drawn by hand: enough to know where one is.

internal object Earth { const val KM = 40030.0 / 360
    class City(val name: String, val lat: Double, val lon: Double) { val at = spot(lat, lon) }
    val DELHI = City("Delhi", 28.6, 77.2); val FRISCO = City("San Francisco", 37.6, -122.4); val BEIJING = City("Beijing", 39.9, 116.4); val MADRID = City("Madrid", 40.4, -3.7)
    /** North is up along y; longitude grows to the right for someone looking at the ball from outside. */
    fun spot(lat: Double, lon: Double) = V3(cosd(lat) * sind(lon), sind(lat), cosd(lat) * cosd(lon))
    fun lat(v: V3) = asin(v.y.coerceIn(-1.0, 1.0)) / RAD
    fun lon(v: V3) = atan2(v.x, v.z) / RAD
    fun long(ps: List<V3>): Double { var s = 0.0; for (i in 1 until ps.size) s += Ball.gap(ps[i - 1], ps[i]); return s * KM }
    /** Looking at a place with north up. */
    fun over(lat: Double, lon: Double): Aim { val o = spot(lat, lon); val r = spot(0.0, lon + 90); return Aim(r, o cross r, o) }
    private fun land(s: String) = s.trim().split(' ').map { val (x, y) = it.split(','); x.toDouble() to y.toDouble() }
    /** Coasts as longitude, latitude. */
    val LANDS: List<List<Pair<Double, Double>>> = listOf(
        "-9,37 -9,43 -2,43.5 -1,46 -5,48.5 2,51 8,54 8,57 10.5,57.5 10,55 14,54 19,54.5 21,57 24,59 30,60 25,60.5 21.5,61 25,65.5 22,65.8 17.5,62 18.5,60 16.5,57 13,55.5 11,59 6,58.5 5,62 12,66 17,69 25,71 31,70 41,67 38,64 44,66 54,68.5 68,69 68,73 73,71.5 80,73 87,75 104,77.5 113,74 128,73 140,72.5 160,70 170,70 180,69 190,66 180,65 178,62.5 170,60 164,60 162,55 157,51 156,57 160,61 155,59.5 142,59 135,55 141,53 140,48 135,43.5 130,42.5 127.5,40 129.5,36 126.5,34.5 126.5,38 122,40 118,39 122,37 119.5,35 122,31 120,26 114,22 109,21.5 106,20 109,13 105,9 100.5,13.5 99,10 103.5,1.5 98.5,8 97,17 94,16 91,22.5 87,21.5 80,15 80,11 77.5,8 73,17 72.5,21 67,25 57,25.5 51,28 48,30 51,25 56.5,26 60,22 52,16 43.5,12.7 39,21 35,28 34,31.5 36,36 27,37 27,40 33,42 41.5,41.5 37,45 33,46 28,43.5 26,40.5 23,40 23,36.5 19.5,41 13,45.5 18.5,40 16,38 10,44 3,43 0,39.5 -5,36",
        "-6,35.5 10,37 11,33.5 20,31 33,31 37,21 43,12 51,12 41,-2 40,-15 35,-20 32,-28 26,-34 18.5,-34 12,-17 13,-6 9,1 9,4.5 -4,5 -8,4.5 -17,14.5 -16,22 -10,30",
        "-168,66 -162,70 -141,70 -125,70 -110,68 -95,69 -94,60 -92,57 -82,55 -79,51.5 -77,57 -77,62 -65,59.5 -56,52 -66,50 -65,45 -70,43 -74,40 -76,35 -81,31 -80,25.5 -83,29.5 -90,29.5 -97,27 -97,20 -91,18.5 -87,21.5 -88,16 -83,14 -81,9 -77.5,8.5 -80,7 -86,11 -94,16 -105,20 -110,27 -114,31.5 -110,23 -117,32.5 -122,37 -124,43 -124,48 -133,56 -145,60.5 -152,59 -163,55 -157,59 -165,62",
        "-45,60 -53,66 -55,70 -68,76 -60,82 -30,83.5 -19,80 -20,74 -25,70 -38,65.5", "-62,66 -72,71 -85,73.5 -79,68 -72,64", "-62,82 -90,81 -88,76.5 -78,76", "-117,72.5 -102,72 -103,69 -116,69.5",
        "-77.5,8 -72,12 -62,10.5 -51,4 -50,0 -35,-6 -39,-14 -41,-22 -48.5,-27 -57,-36 -62,-39 -65,-45 -69,-52 -73,-52 -73,-42 -71.5,-30 -70,-18 -76,-14 -81,-5 -80,1",
        "114,-22 122,-18 131,-12 136.5,-12 136,-15 140.5,-17.5 142,-11 146,-19 153,-26 150,-37 144,-38.5 138,-33.5 131,-31.5 118,-35 115,-33.5",
        "130,32 136,34 140.5,36 142,40 145,43.5 141.5,45 140,41 137,37 131,34", "-5,50 1,51 0,53.5 -2,57.5 -5,58.5 -4.5,54 -5,52", "109,1 114,4.5 117,7 118.5,1 116,-4 110,-3", "95,5.5 104,-2 105.5,-6 100,-1", "131,-1 141,-2.7 150,-10 143,-9 138,-7",
        "49,-12 50,-16 47,-25 44,-22", "173,-35 178,-38 175,-41.5 167,-46.5 172,-41", "-24,65.5 -15,66.3 -14,64.5 -20,63.4", "80,9.7 82,7 80,6").map(::land)
    val COASTS: List<List<V3>> = LANDS.map { l -> l.map { (x, y) -> spot(y, x) } }
    /** Points along the straight way over the ground. */
    fun straight(a: V3, b: V3, n: Int = 60): List<V3> { val h = Ball.ahead(a, b) ?: return listOf(a, b); val g = Ball.gap(a, b); return (0..n).map { Ball.on(a, h, g * it / n) } }
    /** The way that bends evenly from [a] by [m] to [b]: a piece of the circle through all three. */
    fun by(a: V3, m: V3, b: V3, n: Int = 80): List<V3> { val pole = ((m - a) cross (b - a)).let { if (it.len < 1e-9) return straight(a, b, n) else it.unit }; val o = pole * (a dot pole); val u = (a - o); val r = u.len; val x = u * (1 / r); val y = pole cross x; fun way(v: V3) = ((atan2((v - o) dot y, (v - o) dot x) / RAD) % 360 + 360) % 360;
        val w = way(b); val s = if (way(m) <= w) w else w - 360; return (0..n).map { val t = s * it / n; o + x * (r * cosd(t)) + y * (r * sind(t)) } }
}
