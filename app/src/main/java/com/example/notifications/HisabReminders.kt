package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.astronomy.EphemerisEngine
import com.example.domain.astronomy.ObserverLocation
import com.example.domain.astronomy.PrayerMethod
import com.example.domain.astronomy.TimeScale
import com.example.domain.astronomy.WorshipAndCalendarEngine
import java.util.Calendar

/**
 * BroadcastReceiver firing scheduled local reminders for Prayer Times,
 * upcoming Ijtimak (H-1 hour), and Rashdul Qiblat events.
 */
class HisabReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "HISAB Mobile"
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Pengingat astronomi & ibadah."
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 1001)

        HisabReminderScheduler.ensureChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPending = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "hisab_reminders"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }
}

/**
 * Offline AlarmManager scheduler using setAndAllowWhileIdle (no SCHEDULE_EXACT_ALARM
 * restricted permission required).
 */
object HisabReminderScheduler {

    private const val RC_FAJR = 2001
    private const val RC_DHUHR = 2002
    private const val RC_ASR = 2003
    private const val RC_MAGHRIB = 2004
    private const val RC_ISHA = 2005
    private const val RC_IJTIMAK = 2010
    private const val RC_RASHDUL = 2020

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(HisabReminderReceiver.CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    HisabReminderReceiver.CHANNEL_ID,
                    "Pengingat Hisab & Salat",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Notifikasi jadwal salat, H-1 jam ijtimak, dan Rashdul Qiblat."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun syncAllReminders(
        context: Context,
        location: ObserverLocation,
        prayerMethod: PrayerMethod,
        isHanafiAsr: Boolean,
        remindPrayers: Boolean,
        remindIjtimak: Boolean,
        remindRashdul: Boolean,
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Cancel existing first so toggling or location change stays clean
        listOf(RC_FAJR, RC_DHUHR, RC_ASR, RC_MAGHRIB, RC_ISHA, RC_IJTIMAK, RC_RASHDUL).forEach {
            cancelAlarm(context, alarmManager, it)
        }

        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val month = now.get(Calendar.MONTH) + 1
        val day = now.get(Calendar.DAY_OF_MONTH)
        val tzShort = location.timezoneLabel.substringBefore(" ")

        if (remindPrayers) {
            val p = WorshipAndCalendarEngine.calculatePrayerTimes(
                year, month, day, location, prayerMethod, isHanafiAsr,
            )
            val targets = listOf(
                Triple(RC_FAJR, "Waktu Subuh — ${location.name}", p.fajr),
                Triple(RC_DHUHR, "Waktu Dzuhur — ${location.name}", p.dhuhr),
                Triple(RC_ASR, "Waktu Ashar — ${location.name}", p.asr),
                Triple(RC_MAGHRIB, "Waktu Maghrib / Ghurub — ${location.name}", p.maghrib),
                Triple(RC_ISHA, "Waktu Isya — ${location.name}", p.isha),
            )
            targets.forEach { (rc, title, decimalHour) ->
                if (decimalHour != null) {
                    val triggerMillis = nextOccurrenceMillis(decimalHour)
                    scheduleAlarm(
                        context = context,
                        alarmManager = alarmManager,
                        requestCode = rc,
                        triggerAtMillis = triggerMillis,
                        title = title,
                        message = "Telah masuk ${title.substringBefore(" —")} (${WorshipAndCalendarEngine.formatDecimalHour(decimalHour)} $tzShort).",
                    )
                }
            }
        }

        if (remindIjtimak) {
            val nowJd = TimeScale.fromEpochMillisToJd(System.currentTimeMillis())
            val nextIj = EphemerisEngine.findNextIjtimak(nowJd)
            val triggerMillis = nextIj.epochMillisUtc - 3_600_000L // H-1 hour
            if (triggerMillis > System.currentTimeMillis() + 5_000L) {
                val ijLabel = WorshipAndCalendarEngine.formatJdToLocalTime(
                    nextIj.jdUt, location.utcOffsetHours, includeDate = true,
                )
                scheduleAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = RC_IJTIMAK,
                    triggerAtMillis = triggerMillis,
                    title = "Pengingat Ijtimak (H-1 Jam)",
                    message = "Konjungsi geosentrik berikutnya terjadi sekitar $ijLabel $tzShort.",
                )
            }
        }

        if (remindRashdul) {
            val dailyHour = WorshipAndCalendarEngine.findRashdulQiblatLocalHour(year, month, day, location)
            val todayMs = dailyHour?.let { todayOccurrenceMillisOrNull(it) }
            val triggerMillis = todayMs ?: nextAnnualRashdulMillis()
            val msg = if (todayMs != null && dailyHour != null) {
                "Matahari sejajar arah Kiblat di ${location.name} sekitar ${WorshipAndCalendarEngine.formatDecimalHour(dailyHour)} $tzShort."
            } else {
                "Hari ini Istiwa A'zam (Rashdul Qiblat Kubro) — verifikasi arah Kiblat dengan bayangan benda tegak."
            }
            scheduleAlarm(
                context = context,
                alarmManager = alarmManager,
                requestCode = RC_RASHDUL,
                triggerAtMillis = triggerMillis,
                title = "Pengingat Rashdul Qiblat",
                message = msg,
            )
        }
    }

    private fun nextOccurrenceMillis(decimalHour: Double): Long {
        val norm = ((decimalHour % 24.0) + 24.0) % 24.0
        val hh = norm.toInt()
        val mm = ((norm - hh) * 60.0).toInt().coerceIn(0, 59)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hh)
            set(Calendar.MINUTE, mm)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis() + 5_000L) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.timeInMillis
    }

    private fun todayOccurrenceMillisOrNull(decimalHour: Double): Long? {
        val norm = ((decimalHour % 24.0) + 24.0) % 24.0
        val hh = norm.toInt()
        val mm = ((norm - hh) * 60.0).toInt().coerceIn(0, 59)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hh)
            set(Calendar.MINUTE, mm)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return if (cal.timeInMillis > System.currentTimeMillis() + 5_000L) cal.timeInMillis else null
    }

    private fun nextAnnualRashdulMillis(): Long {
        val nowMs = System.currentTimeMillis()
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val candidates = listOf(
            Triple(year, Calendar.MAY, 27),
            Triple(year, Calendar.JULY, 15),
            Triple(year + 1, Calendar.MAY, 27),
        ).map { (y, m, d) ->
            Calendar.getInstance().apply {
                set(y, m, d, 16, 15, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        return candidates.firstOrNull { it > nowMs + 5_000L } ?: candidates.last()
    }

    private fun scheduleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        message: String,
    ) {
        val intent = Intent(context, HisabReminderReceiver::class.java).apply {
            putExtra(HisabReminderReceiver.EXTRA_TITLE, title)
            putExtra(HisabReminderReceiver.EXTRA_MESSAGE, message)
            putExtra(HisabReminderReceiver.EXTRA_NOTIF_ID, requestCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, HisabReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }
}
