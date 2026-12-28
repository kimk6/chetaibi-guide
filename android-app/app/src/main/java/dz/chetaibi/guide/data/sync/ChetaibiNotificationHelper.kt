package dz.chetaibi.guide.data.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dz.chetaibi.guide.MainActivity
import dz.chetaibi.guide.R
import dz.chetaibi.guide.data.local.AppDatabase
import dz.chetaibi.guide.data.preferences.AppPreferences
import dz.chetaibi.guide.data.remote.WeatherResponseDto
import dz.chetaibi.guide.ui.util.ChetaibiSeason
import dz.chetaibi.guide.ui.util.resolveAnnouncementHeading
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ChetaibiNotificationHelper {
    const val CHANNEL_ANNOUNCEMENTS = "chetaibi_announcements"
    const val CHANNEL_BMS_ALERTS = "chetaibi_bms_alerts"
    const val EXTRA_OPEN_ROUTE = "open_route"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val annChannel = NotificationChannel(
            CHANNEL_ANNOUNCEMENTS,
            "إعلانات البلدية والفعاليات",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "إشعارات فورية عند نشر إعلانات بلدية شطايبي والملاحظات المهمة"
            enableVibration(true)
        }

        val bmsChannel = NotificationChannel(
            CHANNEL_BMS_ALERTS,
            "التحذيرات الجوية والبحرية (BMS)",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "تنبيهات عاجلة لحالة البحر والنشريات الجوية الخاصة في شطايبي"
            enableVibration(true)
        }

        manager.createNotificationChannel(annChannel)
        manager.createNotificationChannel(bmsChannel)
    }

    fun hasSystemPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return false
            }
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun buildOpenPendingIntent(context: Context, route: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_ROUTE, route)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        route: String = "notifications",
    ) {
        if (!hasSystemPermission(context)) return
        ensureChannels(context)
        val pendingIntent = buildOpenPendingIntent(context, route, notificationId)
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    fun sendTestNotification(context: Context, isArabic: Boolean): Boolean {
        if (!hasSystemPermission(context)) return false
        val title = if (isArabic) "دليل شطايبي · الإشعارات مفعّلة" else "Chétaïbi Guide · Alertes actives"
        val body = if (isArabic) {
            "ستصلك إعلانات بلدية شطايبي والتحذيرات الجوية والبحرية فور نشرها مباشرة على هاتفك."
        } else {
            "Vous recevrez les annonces communales et alertes météo/mer dès leur publication."
        }
        showNotification(
            context = context,
            channelId = CHANNEL_ANNOUNCEMENTS,
            notificationId = 9001,
            title = title,
            body = body,
            route = "notifications",
        )
        return true
    }

    suspend fun checkAndNotifyNewItems(
        context: Context,
        db: AppDatabase,
        prefs: AppPreferences,
        weather: WeatherResponseDto?,
    ) {
        val dao = db.guideDao()
        val announcements = dao.observeAnnouncements().first().filter { it.isPublished }
        val events = dao.observeEvents().first().filter { ChetaibiSeason.isEventCurrentlyActive(it.startsAt, it.endsAt) }

        val currentIds = buildSet {
            announcements.forEach { add("ann:${it.id}") }
            events.forEach { add("evt:${it.id}") }
        }

        if (!prefs.isNotifiedBaselineReady()) {
            prefs.initializeNotifiedIds(currentIds)
            return
        }

        if (!prefs.getPushNotificationsEnabled() || !hasSystemPermission(context)) {
            return
        }

        val isArabic = prefs.language.first() != "fr"
        val alreadyNotified = prefs.getNotifiedIds()
        val newlyNotified = mutableSetOf<String>()

        val newAnnouncements = announcements.filter { !alreadyNotified.contains("ann:${it.id}") }
        for (ann in newAnnouncements.take(3)) {
            val heading = resolveAnnouncementHeading(ann, isArabic).mainTitle
            val title = if (isArabic) "إعلان جديد · بلدية شطايبي" else "Nouvelle annonce · Chétaïbi"
            showNotification(
                context = context,
                channelId = CHANNEL_ANNOUNCEMENTS,
                notificationId = ("ann:${ann.id}").hashCode(),
                title = title,
                body = heading,
                route = "notifications",
            )
            newlyNotified.add("ann:${ann.id}")
        }
        newAnnouncements.drop(3).forEach { newlyNotified.add("ann:${it.id}") }

        val newAlertEvents = events.filter {
            !alreadyNotified.contains("evt:${it.id}") && (
                it.eventType == "alert" ||
                    it.titleAr.contains("BMS", ignoreCase = true) ||
                    it.titleAr.contains("نشرية خاصة") ||
                    it.titleAr.contains("إنذار")
                )
        }
        for (evt in newAlertEvents.take(2)) {
            val title = if (isArabic) "تنبيه عاجل · شطايبي" else "Alerte urgente · Chétaïbi"
            val body = if (isArabic) evt.titleAr else evt.titleFr.ifBlank { evt.titleAr }
            showNotification(
                context = context,
                channelId = CHANNEL_BMS_ALERTS,
                notificationId = ("evt:${evt.id}").hashCode(),
                title = title,
                body = body,
                route = "notifications",
            )
            newlyNotified.add("evt:${evt.id}")
        }

        val cur = weather?.current
        val mar = weather?.marine
        val severeWeather = cur != null && (
            cur.weatherCode >= 95 ||
                cur.windGusts >= 55.0 ||
                (mar?.waveHeight ?: 0.0) >= 2.5
            )
        if (severeWeather) {
            val todayKey = "bms:${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())}"
            if (!alreadyNotified.contains(todayKey)) {
                val title = if (isArabic) "تحذير جوي وبحري (BMS) · شطايبي" else "Alerte Météo / Mer (BMS) · Chétaïbi"
                val waveVal = mar?.waveHeight ?: 0.0
                val windVal = cur?.windGusts ?: 0.0
                val body = if (isArabic) {
                    "اضطراب جوي أو بحري مرتقب في شطايبي (هبات رياح ${windVal.toInt()} كم/سا · موج ${String.format(Locale.US, "%.1f", waveVal)} م). يُرجى توخي الحذر."
                } else {
                    "Conditions météo/mer difficiles à Chétaïbi (rafales ${windVal.toInt()} km/h · vagues ${String.format(Locale.US, "%.1f", waveVal)} m). Soyez prudents."
                }
                showNotification(
                    context = context,
                    channelId = CHANNEL_BMS_ALERTS,
                    notificationId = todayKey.hashCode(),
                    title = title,
                    body = body,
                    route = "weather",
                )
                newlyNotified.add(todayKey)
            }
        }

        if (newlyNotified.isNotEmpty()) {
            prefs.markItemsNotified(newlyNotified)
        }
    }
}
