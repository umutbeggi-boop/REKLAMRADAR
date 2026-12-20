package com.musteriradari.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.text.Html
import android.util.Xml
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL

object Feeds {
    data class Entry(val id: String, val title: String, val link: String)

    const val PREFIX = "https://www.google.com/alerts/feeds/"

    fun allowed(u: String) = u.startsWith(PREFIX)

    private const val OVERPASS = "https://overpass-api.de/api/interpreter?data="

    fun fetchOk(u: String) = allowed(u) || u.startsWith(OVERPASS)

    fun list(sp: SharedPreferences): List<String> =
        (sp.getString("feeds", "") ?: "").split("\n").map { it.trim() }.filter { allowed(it) }

    fun fetch(u: String): String {
        require(fetchOk(u))
        val c = URL(u).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = if (allowed(u)) 15000 else 70000
        c.setRequestProperty("User-Agent", "MusteriRadari/1.0 (Android)")
        try {
            return c.inputStream.bufferedReader().readText()
        } finally {
            c.disconnect()
        }
    }

    private fun clean(t: String): String =
        Html.fromHtml(t, Html.FROM_HTML_MODE_LEGACY).toString().trim()

    private fun realLink(l: String): String =
        try { Uri.parse(l).getQueryParameter("url") ?: l } catch (e: Exception) { l }

    fun parse(xml: String): List<Entry> {
        val out = mutableListOf<Entry>()
        val p = Xml.newPullParser()
        p.setInput(StringReader(xml))
        var ev = p.eventType
        var inEntry = false
        var id = ""
        var title = ""
        var link = ""
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG) {
                when (p.name) {
                    "entry" -> { inEntry = true; id = ""; title = ""; link = "" }
                    "id" -> if (inEntry) id = p.nextText()
                    "title" -> if (inEntry) title = p.nextText()
                    "link" -> if (inEntry) link = p.getAttributeValue(null, "href") ?: ""
                }
            } else if (ev == XmlPullParser.END_TAG && p.name == "entry") {
                inEntry = false
                val l = realLink(link)
                out.add(Entry(if (id.isBlank()) l else id, clean(title), l))
            }
            ev = p.next()
        }
        return out
    }

    fun seen(sp: SharedPreferences): LinkedHashSet<String> =
        LinkedHashSet((sp.getString("seen", "") ?: "").split("\n").filter { it.isNotBlank() })

    fun saveSeen(sp: SharedPreferences, s: LinkedHashSet<String>) {
        sp.edit().putString("seen", s.toList().takeLast(2000).joinToString("\n")).apply()
    }

    fun baseKey(u: String) = "base_" + u.hashCode()

    fun markSeen(sp: SharedPreferences, url: String, ids: List<String>) {
        val s = seen(sp)
        s.addAll(ids)
        saveSeen(sp, s)
        sp.edit().putBoolean(baseKey(url), true).apply()
    }
}

object Notifier {
    private const val CH = "talep"

    fun show(ctx: Context, items: List<Feeds.Entry>) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CH, "Yeni talepler", NotificationManager.IMPORTANCE_HIGH))
        val pi = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        for (e in items.take(5)) {
            val n = NotificationCompat.Builder(ctx, CH)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("Yeni talep haberi")
                .setContentText(e.title)
                .setStyle(NotificationCompat.BigTextStyle().bigText(e.title))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            nm.notify(e.id.hashCode(), n)
        }
        if (items.size > 5) {
            val n = NotificationCompat.Builder(ctx, CH)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("Müşteri Radarı")
                .setContentText("+" + (items.size - 5) + " yeni haber daha")
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            nm.notify(1, n)
        }
    }
}
