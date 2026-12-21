package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.HisabDatabase
import com.example.data.local.UserPreferencesStore
import com.example.domain.astronomy.EphemerisEngine
import com.example.domain.astronomy.HisabCalculationConfig
import com.example.domain.astronomy.ObserverLocation
import com.example.domain.astronomy.TimeScale
import com.example.domain.astronomy.WorshipAndCalendarEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Calendar
import java.util.Locale

/**
 * Offline Home Screen Widget showing Hijri date, active location,
 * live Moon phase & illumination, and next prayer time.
 */
class HisabSummaryWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { appWidgetId ->
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, HisabSummaryWidget::class.java))
            ids.forEach { updateAppWidget(context, manager, it) }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_hisab_summary)

            val snapshot = runCatching {
                runBlocking(Dispatchers.IO) {
                    val prefs = UserPreferencesStore(context).preferences.first()
                    val db = HisabDatabase.getInstance(context)
                    val locs = db.savedLocationDao().getAll().first()
                    val activeLoc = locs.firstOrNull { it.id == prefs.activeLocationId }?.toDomain()
                        ?: locs.firstOrNull()?.toDomain()
                        ?: ObserverLocation.DEFAULT_JAKARTA
                    Triple(activeLoc, prefs, prefs.prayerMethod)
                }
            }.getOrNull()

            val loc = snapshot?.first ?: ObserverLocation.DEFAULT_JAKARTA
            val prefs = snapshot?.second
            val cal = Calendar.getInstance()
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            val d = cal.get(Calendar.DAY_OF_MONTH)
            val nowHour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0

            val hijri = WorshipAndCalendarEngine.gregorianToHijri(y, m, d, prefs?.hijriOffsetDays ?: 0)
            val nowJd = TimeScale.fromEpochMillisToJd(System.currentTimeMillis())
            val sunsetJd = EphemerisEngine.findSunsetJdUt(y, m, d, loc)
            val config = HisabCalculationConfig(
                useRefraction = prefs?.useRefraction ?: true,
                useTopocentricForMabims = prefs?.useTopocentricForMabims ?: true,
                pressureMbar = prefs?.pressureMbar ?: 1010.0,
                temperatureC = prefs?.temperatureC ?: 27.0,
            )
            val metrics = EphemerisEngine.computeMetricsAt(nowJd, sunsetJd, loc, config)
            val prayers = WorshipAndCalendarEngine.calculatePrayerTimes(
                y, m, d, loc, prefs?.prayerMethod ?: com.example.domain.astronomy.PrayerMethod.KEMENAG,
                prefs?.isHanafiAsr ?: false,
            )

            val prayerList = listOfNotNull(
                prayers.fajr?.let { "Subuh" to it },
                prayers.dhuhr?.let { "Dzuhur" to it },
                prayers.asr?.let { "Ashar" to it },
                prayers.maghrib?.let { "Maghrib" to it },
                prayers.isha?.let { "Isya" to it },
            )
            val nextPrayer = prayerList.firstOrNull { it.second >= nowHour }
                ?: ("Subuh" to (prayers.fajr ?: 4.5))

            views.setTextViewText(R.id.widget_hijri_date, "${hijri.formatted()} (Est.)")
            views.setTextViewText(R.id.widget_location, loc.name.substringBefore(" ("))
            views.setTextViewText(R.id.widget_moon_phase, metrics.phaseNameId)
            views.setTextViewText(
                R.id.widget_moon_illum,
                String.format(Locale.US, "Iluminasi %.1f%% • h %.1f°", metrics.illuminationPercent, metrics.moon.topocentricApparentAltDeg),
            )
            views.setTextViewText(R.id.widget_next_prayer_label, "Berikutnya: ${nextPrayer.first}")
            views.setTextViewText(
                R.id.widget_next_prayer_time,
                WorshipAndCalendarEngine.formatDecimalHour(nextPrayer.second),
            )

            val launchIntent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pi)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
