package spike

/** Natural Earth 110m land packed as int16 pairs (lon, lat in 0.01 degrees): u16 ringCount, then per ring u16 count + points. */
class Land(val ringStart: IntArray, val lat: FloatArray, val lon: FloatArray) {
    val rings get() = ringStart.size - 1
    val points get() = lat.size

    companion object {
        fun parse(b: ByteArray): Land {
            var o = 0
            fun u16(): Int { val v = (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8); o += 2; return v }
            fun i16(): Int { val v = u16(); return if (v >= 0x8000) v - 0x10000 else v }
            val ringCount = u16()
            val starts = IntArray(ringCount + 1)
            val lats = ArrayList<Float>(5200)
            val lons = ArrayList<Float>(5200)
            for (r in 0 until ringCount) {
                val n = u16()
                starts[r + 1] = starts[r] + n
                repeat(n) { lons.add(i16() / 100f); lats.add(i16() / 100f) }
            }
            return Land(starts, lats.toFloatArray(), lons.toFloatArray())
        }
    }
}
