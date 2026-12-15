package com.personal.limoplay.banking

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
            BankingModeController.enterBankingSafeMode(this)
        } else {
            BankingModeController.openFullModeSetup(this)
        }
        refreshTile()
        BankingModeWidgetProvider.refreshAll(this)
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
