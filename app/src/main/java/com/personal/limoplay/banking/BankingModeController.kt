package com.personal.limoplay.banking

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.widget.Toast
import com.personal.limoplay.diagnostics.CrashLogger
import com.personal.limoplay.diagnostics.EnvironmentInspector
import net.prototux.aare.privileged.Privileged

enum class BankingTransitionResult {
    ALREADY_SAFE,
    AUTO_DISABLED_DEV_OPTIONS,
    OPENED_DEV_SETTINGS_MANUAL
}

/**
 * Coordinates 1-tap switching to Banking/VNeID Safe Mode (Thông tư 77/2025/TT-NHNN)
 * and quick return to Shizuku FULL_MODE setup.
 */
object BankingModeController {

    fun evaluateBankingTransition(
        devOptionsOn: Boolean,
        hasWriteSecureSettings: Boolean
    ): BankingTransitionResult = when {
        !devOptionsOn -> BankingTransitionResult.ALREADY_SAFE
        hasWriteSecureSettings -> BankingTransitionResult.AUTO_DISABLED_DEV_OPTIONS
        else -> BankingTransitionResult.OPENED_DEV_SETTINGS_MANUAL
    }

    fun hasWriteSecureSettings(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun developerSettingsIntent(): Intent =
        Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun fullModeSetupIntent(context: Context): Intent =
        context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: developerSettingsIntent()

    fun enterBankingSafeMode(context: Context, launchSettingsIfManual: Boolean = true): BankingTransitionResult {
        val env = EnvironmentInspector.inspect(context)
        val granted = hasWriteSecureSettings(context)

        if (!env.developerOptionsEnabled && !env.adbEnabled) {
            Toast.makeText(context, "Máy đang ở Chế độ An toàn (Ngân hàng / VNeID)", Toast.LENGTH_SHORT).show()
            return BankingTransitionResult.ALREADY_SAFE
        }

        if (granted) {
            val disabled = runCatching {
                val cr = context.contentResolver
                Settings.Global.putInt(cr, "adb_wifi_enabled", 0)
                Settings.Global.putInt(cr, Settings.Global.ADB_ENABLED, 0)
                Settings.Global.putInt(cr, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0)
                true
            }.onFailure { ex ->
                CrashLogger.recordError("BankingMode", "WRITE_SECURE_SETTINGS blocked by ROM", ex)
            }.getOrDefault(false)

            if (disabled) {
                Privileged.refresh(context)
                Toast.makeText(context, "Đã tắt Chế độ nhà phát triển (An toàn Ngân hàng)", Toast.LENGTH_SHORT).show()
                return BankingTransitionResult.AUTO_DISABLED_DEV_OPTIONS
            }
        }

        if (launchSettingsIfManual) {
            openDeveloperSettings(context, "Gạt tắt Tùy chọn nhà phát triển để mở Ngân hàng / VNeID")
        }
        return BankingTransitionResult.OPENED_DEV_SETTINGS_MANUAL
    }

    fun openFullModeSetup(context: Context) {
        val intent = fullModeSetupIntent(context)
        runCatching { context.startActivity(intent) }
            .onFailure { openDeveloperSettings(context, "Bật Wireless Debugging rồi khởi chạy Shizuku") }
    }

    private fun openDeveloperSettings(context: Context, toastMsg: String) {
        Toast.makeText(context, toastMsg, Toast.LENGTH_LONG).show()
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(fallback) }
        }
    }
}
