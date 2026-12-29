package mm.za.narhtaung.browse

import android.webkit.CookieManager
import android.webkit.WebStorage

/**
 * The sign-in state of the Browse tab's WebView. The app only checks whether the site's session cookies
 * exist; it never reads their values out, logs them, or sends them anywhere.
 */
object WebSession {
    const val HOME_URL = "https://m.youtube.com/"
    private const val SEARCH_URL = "https://m.youtube.com/results?search_query="
    private val sessionCookieNames = listOf("SAPISID=", "LOGIN_INFO=")

    fun isSignedIn(): Boolean {
        val cookies = CookieManager.getInstance().getCookie(HOME_URL) ?: return false
        return sessionCookieNames.any { it in cookies }
    }

    /** Removes every WebView cookie and all site storage. */
    fun signOut() {
        CookieManager.getInstance().apply {
            removeAllCookies(null)
            flush()
        }
        WebStorage.getInstance().deleteAllData()
    }

    /** Turns address-bar input into a URL: a web address is opened as is, anything else is searched for. */
    fun urlFor(input: String): String {
        val text = input.trim()
        return when {
            text.startsWith("http://") || text.startsWith("https://") -> text
            ' ' !in text && '.' in text -> "https://$text"
            else -> SEARCH_URL + java.net.URLEncoder.encode(text, "UTF-8")
        }
    }
}
