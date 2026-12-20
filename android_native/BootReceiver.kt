package et.mezmur.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * ስልኩ ጠፍቶ ሲበራ (BOOT_COMPLETED) የተቀመጡ አላርሞችን በራሱ የሚመልስ Receiver።
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ExactAlarmHelper.restoreAllAlarms(context, AlarmReceiver::class.java)
        }
    }
}
