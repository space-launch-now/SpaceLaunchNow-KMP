package android.text

/**
 * Host-test stand-in: every method of the android.jar stub throws, and the Google Mobile Ads SDK
 * calls [split] to read its own version when `BasicAds` loads.
 */
object TextUtils {
    @JvmStatic
    fun split(text: String, expression: String): Array<String> =
        text.split(Regex(expression)).toTypedArray()
}
