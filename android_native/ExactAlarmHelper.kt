package et.mezmur.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * ስልኩ ተቆልፎም ወይም በ Doze Mode ውስጥ ሆኖ በትክክለኛው ሰዓት የሚቀሰቅስ AlarmManager ረዳት።
 * ስልኩ ጠፍቶ ሲበራ (Reboot) አላርሞቹ እንዲመለሱ በ SharedPreferences ያስቀምጣል።
 */
object ExactAlarmHelper {
    private const val PREFS_NAME = "mezmur_alarm_prefs"
    private const val KEY_ALARMS = "saved_alarms"

    fun scheduleDailyWakeup(
        context: Context,
        requestCode: Int,
        hour24: Int,
        minute: Int,
        feastTitle: String,
        mezmurTitle: String,
        receiverClass: Class<*>,
        saveToPrefs: Boolean = true
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val intent = Intent(context, receiverClass).apply {
            putExtra("feastTitle", feastTitle)
            putExtra("mezmurTitle", mezmurTitle)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val alarmClockInfo = AlarmManager.AlarmClockInfo(cal.timeInMillis, pendingIntent)
        alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)

        if (saveToPrefs) {
            saveAlarm(context, requestCode, hour24, minute, feastTitle, mezmurTitle)
        }
    }

    private fun saveAlarm(
        context: Context,
        day: Int,
        hour24: Int,
        minute: Int,
        feastTitle: String,
        mezmurTitle: String
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString(KEY_ALARMS, "[]"))
        val updated = JSONArray()

        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            if (item.optInt("day") != day) {
                updated.put(item)
            }
        }

        updated.put(JSONObject().apply {
            put("day", day)
            put("hour24", hour24)
            put("minute", minute)
            put("feastTitle", feastTitle)
            put("mezmurTitle", mezmurTitle)
        })

        prefs.edit().putString(KEY_ALARMS, updated.toString()).apply()
    }

    fun restoreAllAlarms(context: Context, receiverClass: Class<*>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString(KEY_ALARMS, "[]"))

        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            scheduleDailyWakeup(
                context = context,
                requestCode = item.getInt("day"),
                hour24 = item.getInt("hour24"),
                minute = item.getInt("minute"),
                feastTitle = item.optString("feastTitle", "የዕለቱ በዓል"),
                mezmurTitle = item.optString("mezmurTitle", "መዝሙር"),
                receiverClass = receiverClass,
                saveToPrefs = false
            )
        }
    }
}
