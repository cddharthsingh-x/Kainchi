package app.kainchi.data

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.os.Build
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.util.Collections
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Counts how many people use Kainchi. Only the name of what happened is sent, never photos, designs or an ID:
 * whether someone is new, or already counted today, is kept on their own phone.
 * This is the only thing in the app that goes online. Same counts as COUNT in app.js.
 */
object Count {
    /** The GoatCounter account (https://NAME.goatcounter.com). While it is empty, nothing is counted or sent. */
    private const val NAME = "kainchi"

    /** Where the counts go. Tests point it at a server of their own. */
    internal var root = if (NAME.isEmpty()) "" else "https://$NAME.goatcounter.com"
    internal var debug = false
    val on get() = root.isNotEmpty()

    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val busy: MutableSet<String> = Collections.synchronizedSet(HashSet())

    /** The app came to the front. */
    fun opened(ctx: Context): Job? = count(ctx) { p ->
        once(p, ctx, "android: new person", "counted", "1")
        once(p, ctx, "android: used today", "counted-day", LocalDate.now().toString())
    }

    /** Slides were saved or shared. */
    fun saved(ctx: Context): Job? = count(ctx) { send(ctx, "android: post saved") }

    private fun count(ctx: Context, block: (SharedPreferences) -> Unit): Job? {
        val app = ctx.applicationContext
        if (!on || !debug && app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) return null
        return io.launch { block(app.getSharedPreferences("kainchi", Context.MODE_PRIVATE)) }
    }

    /** At most once for each value kept under a key. Offline it is not marked, so it is tried again the next time. */
    private fun once(p: SharedPreferences, ctx: Context, what: String, key: String, v: String) {
        if (p.getString(key, null) == v || !busy.add(key)) return
        try { if (send(ctx, what)) p.edit().putString(key, v).apply() } finally { busy.remove(key) }
    }

    private fun send(ctx: Context, what: String): Boolean = try {
        // e: an event, not a page. ns: count every one, as people on the same mobile network can look alike. rnd: never from a cache
        val c = URL("$root/count?p=${URLEncoder.encode(what, "UTF-8")}&e=true&ns=true&rnd=${UUID.randomUUID()}").openConnection() as HttpURLConnection
        c.connectTimeout = 10_000; c.readTimeout = 10_000; c.useCaches = false
        // the Android and app versions, without the phone's model that is sent by default
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android ${Build.VERSION.RELEASE}) Kainchi/${ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName}")
        try { c.responseCode == 200 } finally { c.disconnect() }
    } catch (e: java.io.IOException) { false }
}
