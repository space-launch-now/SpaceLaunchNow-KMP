package me.calebjones.spacelaunchnow.domain.stats

/** The five country groups of the charts, bottom of the stack first. [tone] picks the chart colour (1 to 5). */
enum class CountryGroup(val tone: Int) {
    UNITED_STATES(1),
    RUSSIA_USSR(2),
    CHINA(3),
    EUROPE(4),
    REST_OF_WORLD(5)
}

/** Country rules of the statistics, as in Tycho `components/stats/build.ts`. */
object StatsCountries {
    private val UNKNOWN = setOf("??", "XX")

    /** Launch sites on another country's soil: Baikonur counts as Russia and USSR, Kourou as France. */
    private val SITE_OF = mapOf("KZ" to "RU", "GF" to "FR")

    private val EUROPE = setOf("FR", "IT", "NO", "DE", "ES", "GB", "SE", "PT", "SM")

    /** The country a launch-site code counts for, or null when the site's country is unknown. */
    fun countryOf(code: String?): String? {
        if (code.isNullOrBlank() || code in UNKNOWN) return null
        return SITE_OF[code] ?: code
    }

    fun groupOf(code: String?): CountryGroup = when (val country = countryOf(code)) {
        "US" -> CountryGroup.UNITED_STATES
        "RU" -> CountryGroup.RUSSIA_USSR
        "CN" -> CountryGroup.CHINA
        else -> if (country != null && country in EUROPE) CountryGroup.EUROPE else CountryGroup.REST_OF_WORLD
    }

    fun toneOf(code: String?): Int = groupOf(code).tone

    /** Counts folded to countries (Kazakhstan into Russia, French Guiana into France); unknown sites are left out. */
    fun fold(counts: Map<String, Int>): Map<String, Int> {
        val out = LinkedHashMap<String, Int>()
        for ((code, n) in counts) {
            val country = countryOf(code) ?: continue
            if (n > 0) out[country] = (out[country] ?: 0) + n
        }
        return out
    }
}
