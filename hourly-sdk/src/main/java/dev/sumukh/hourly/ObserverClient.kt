package dev.sumukh.hourly

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Sends check-ins and status to the outside observer. No personal data leaves the phone. */
object ObserverClient {

    private fun get(path: String): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(AppConfig.observerBase + path).openConnection() as HttpURLConnection).apply {
                connectTimeout = 2_000
                readTimeout = 2_000
                requestMethod = "GET"
            }
            conn.responseCode in 200..299
        } catch (t: Throwable) {
            false
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    fun checkin(installId: String, source: String): Boolean =
        get("/checkin?install=${enc(installId)}&source=${enc(source)}")

    fun wake(source: String): Boolean = get("/wake?source=${enc(source)}")

    fun status(state: String, reasons: List<String>): Boolean =
        get("/status?state=${enc(state)}&reasons=${enc(reasons.joinToString("; "))}")

    /** Local push stub: ask the observer to send push broadcasts at this interval. 0 disables. */
    fun configurePush(ms: Long): Boolean = get("/push?ms=$ms")

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
}
