package com.personal.limoplay.banking

import android.app.PendingIntent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.personal.limoplay.diagnostics.EnvironmentInspector

/**
 * HyperOS 4 Control Center Quick Settings Tile for 1-tap switching between
 * Banking Safe Mode (Dev OFF) and LimoPlay Full Mode setup.
 */
class BankingModeTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val env = EnvironmentInspector.inspect(this)
        if (env.developerOptionsEnabled || env.adbEnabled) {
            val res = BankingModeController.enterBankingSafeMode(this, launchSettingsIfManual = false)
            if (res == BankingTransitionResult.OPENED_DEV_SETTINGS_MANUAL) {
                launchAndCollapse(BankingModeController.developerSettingsIntent())
            }
        } else {
            launchAndCollapse(BankingModeController.fullModeSetupIntent(this))
        }
        refreshTile()
        BankingModeWidgetProvider.refreshAll(this)
    }

    private fun launchAndCollapse(intent: android.content.Intent) {
        if (Build.VERSION.SDK_INT >= 34) {
            val pi = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated")
            startActivityAndCollapse(intent)
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val env = EnvironmentInspector.inspect(this)
        val devOn = env.developerOptionsEnabled || env.adbEnabled
        tile.state = if (devOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (devOn) "LimoPlay Full (Dev ON)" else "An toàn NH (Dev OFF)"
        tile.updateTile()
    }
}
