package id.dilzx.cero

import android.app.Application
import id.dilzx.cero.core.ConfigManager
import id.dilzx.cero.core.NotificationHelper
import id.dilzx.cero.core.SecurityGuard

class CeroApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ConfigManager.init(this)
        SecurityGuard.init(this)
        NotificationHelper.createChannels(this)
    }
}
