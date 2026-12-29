package spike

/** Hard-coded 40-point ascent path (lat, lon pairs) from LC-39A, great circle at 50 degrees, 0 to 1800 km. Not the SimPath model. */
object FlightPath {
    val LAT_LON = doubleArrayOf(
        28.6084, -80.6043, 28.638, -80.5641, 28.6981, -80.4823, 28.78, -80.3707, 28.8801, -80.2339,
        28.9963, -80.0743, 29.1273, -79.8939, 29.2717, -79.6939, 29.4288, -79.4754, 29.5977, -79.239,
        29.7779, -78.9854, 29.9686, -78.7151, 30.1695, -78.4285, 30.38, -78.126, 30.5997, -77.8077,
        30.8282, -77.474, 31.0651, -77.125, 31.3101, -76.7608, 31.5627, -76.3814, 31.8228, -75.9871,
        32.0899, -75.5778, 32.3638, -75.1535, 32.6441, -74.7142, 32.9306, -74.2599, 33.2229, -73.7905,
        33.5208, -73.306, 33.824, -72.8062, 34.1321, -72.2912, 34.4449, -71.7606, 34.7621, -71.2145,
        35.0834, -70.6526, 35.4085, -70.0748, 35.7371, -69.4809, 36.0689, -68.8707, 36.4036, -68.244,
        36.7408, -67.6006, 37.0803, -66.9404, 37.4217, -66.2629, 37.7647, -65.5681, 38.109, -64.8556,
    )
    const val COUNT = 40
    fun lat(i: Int) = LAT_LON[i * 2]
    fun lon(i: Int) = LAT_LON[i * 2 + 1]

    /** Camera for both globes: the globe turns at 30 degrees a second, so one turn is 12 s. */
    const val DEG_PER_SECOND = 30.0
    const val CAMERA_LAT = 22.0
    fun cameraLon(seconds: Double): Double {
        val l = (-80.0 + seconds * DEG_PER_SECOND) % 360.0
        return if (l > 180.0) l - 360.0 else l
    }
}
