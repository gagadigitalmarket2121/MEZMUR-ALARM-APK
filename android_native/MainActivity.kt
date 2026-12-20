package et.mezmur.alarm

import android.os.Bundle
import com.getcapacitor.BridgeActivity

class MainActivity : BridgeActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        registerPlugin(MezmurAlarmPlugin::class.java)
        super.onCreate(savedInstanceState)
    }
}
