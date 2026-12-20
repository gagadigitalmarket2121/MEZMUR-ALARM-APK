package et.mezmur.alarm

import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin

/**
 * Capacitor Bridge Plugin — ከ JavaScript (index.html) ሆኖ
 * Android AlarmManagerን ለመጥራት የሚያገለግል።
 *
 * በ MainActivity.java/kt ውስጥ ይመዝግቡት፡
 *   registerPlugin(MezmurAlarmPlugin::class.java)
 */
@CapacitorPlugin(name = "MezmurAlarm")
class MezmurAlarmPlugin : Plugin() {

    @PluginMethod
    fun scheduleAlarm(call: PluginCall) {
        val day = call.getInt("day") ?: 1
        val hour24 = call.getInt("hour24") ?: 6
        val minute = call.getInt("minute") ?: 0
        val feastTitle = call.getString("feastTitle") ?: "የዕለቱ በዓል"
        val mezmurTitle = call.getString("mezmurTitle") ?: "መዝሙር"

        ExactAlarmHelper.scheduleDailyWakeup(
            context = context,
            requestCode = day,
            hour24 = hour24,
            minute = minute,
            feastTitle = feastTitle,
            mezmurTitle = mezmurTitle,
            receiverClass = AlarmReceiver::class.java
        )
        call.resolve()
    }

    @PluginMethod
    fun stopAlarm(call: PluginCall) {
        AlarmReceiver.stopPlayback()
        call.resolve()
    }
}
