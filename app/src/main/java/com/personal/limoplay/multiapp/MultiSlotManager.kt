package com.personal.limoplay.multiapp

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.Surface
import com.personal.limoplay.diagnostics.CrashLogger
import com.personal.limoplay.spike.OperatingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.prototux.aare.launch.ILaunchHost
import net.prototux.aare.launch.LaunchHostService
import net.prototux.aare.privileged.HelperBinding
import net.prototux.aare.privileged.Privileged
import net.prototux.aare.privileged.ShizukuHelper
import java.util.concurrent.Executors

/**
 * Pure state machine deciding whether LimoPlay runs in SAFE_MODE or FULL_MODE
 * and handling graceful fallback if Shizuku dies mid-session.
 */
class MultiSlotModeController {
    private val _mode = MutableStateFlow(OperatingMode.SAFE_MODE)
    val mode: StateFlow<OperatingMode> = _mode.asStateFlow()

    private val _fallbackNotice = MutableStateFlow<String?>(null)
    val fallbackNotice: StateFlow<String?> = _fallbackNotice.asStateFlow()

    fun onPrivilegedChanged(shizukuReady: Boolean): OperatingMode {
        val next = if (shizukuReady) OperatingMode.FULL_MODE else OperatingMode.SAFE_MODE
        if (_mode.value == OperatingMode.FULL_MODE && next == OperatingMode.SAFE_MODE) {
            _fallbackNotice.value = "Shizuku đã ngắt — tự chuyển về Chế độ Sạch (SAFE_MODE)"
        }
        _mode.value = next
        return next
    }

    fun onBinderDied(): OperatingMode {
        if (_mode.value == OperatingMode.FULL_MODE) {
            _fallbackNotice.value = "Kết nối Shizuku bị gián đoạn — đã hạ về SAFE_MODE an toàn"
        }
        _mode.value = OperatingMode.SAFE_MODE
        return OperatingMode.SAFE_MODE
    }

    fun clearNotice() {
        _fallbackNotice.value = null
    }
}

/**
 * Manages 1..4 VirtualDisplays inside a single Shizuku [LaunchHostService] user-service process.
 */
class MultiSlotManager(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "LimoPlay-MultiSlot").apply { isDaemon = true }
    }
    private val modeController = MultiSlotModeController()
    val mode: StateFlow<OperatingMode> = modeController.mode
    val fallbackNotice: StateFlow<String?> = modeController.fallbackNotice

    @Volatile
    private var binding: HelperBinding<ILaunchHost>? = null

    @Volatile
    private var lastFocusedSlotId: Int = 0

    private val activeDisplayIds = java.util.concurrent.ConcurrentHashMap<Int, Int>()

    fun refreshPrivilegedState(): OperatingMode {
        val ready = Privileged.now(appContext).shizukuReady
        val next = modeController.onPrivilegedChanged(ready)
        if (next == OperatingMode.SAFE_MODE) {
            stopAll()
        }
        return next
    }

    fun clearNotice() = modeController.clearNotice()

    fun startAppInSlot(
        slotId: Int,
        surface: Surface,
        width: Int,
        height: Int,
        dpi: Int,
        packageName: String,
        keepAwake: Boolean = true,
        onResult: (Int) -> Unit = {}
    ) {
        lastFocusedSlotId = slotId
        executor.execute {
            val host = ensureHost()
            if (host == null) {
                modeController.onBinderDied()
                mainHandler.post { onResult(-3) }
                return@execute
            }
            val vdId = runCatching {
                host.startSlot(slotId, surface, width, height, dpi, packageName, keepAwake)
            }.onFailure { ex ->
                CrashLogger.recordError("MultiSlot", "startSlot($slotId, $packageName) failed", ex)
            }.getOrDefault(-1)

            if (vdId >= 0) {
                activeDisplayIds[slotId] = vdId
            } else {
                activeDisplayIds.remove(slotId)
            }
            mainHandler.post { onResult(vdId) }
        }
    }

    fun resizeSlot(slotId: Int, surface: Surface, width: Int, height: Int, dpi: Int) {
        executor.execute {
            runCatching {
                binding?.current?.resizeSlot(slotId, surface, width, height, dpi)
            }.onFailure { ex ->
                CrashLogger.recordError("MultiSlot", "resizeSlot($slotId) failed", ex)
            }
        }
    }

    fun sendTouch(
        slotId: Int,
        downTime: Long,
        eventTime: Long,
        action: Int,
        pointerCount: Int,
        pointerIds: IntArray,
        xs: FloatArray,
        ys: FloatArray
    ) {
        lastFocusedSlotId = slotId
        val host = binding?.current ?: return
        executor.execute {
            runCatching {
                host.touchSlot(slotId, downTime, eventTime, action, pointerCount, pointerIds, xs, ys)
            }.onFailure { ex ->
                CrashLogger.recordError("MultiSlot", "touchSlot($slotId) failed", ex)
            }
        }
    }

    fun sendBackToFocusedSlot() {
        val host = binding?.current ?: return
        val slotId = lastFocusedSlotId
        executor.execute {
            val now = System.currentTimeMillis()
            runCatching {
                host.keySlot(slotId, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK)
                host.keySlot(slotId, now + 20L, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK)
            }.onFailure { ex ->
                CrashLogger.recordError("MultiSlot", "keySlot BACK($slotId) failed", ex)
            }
        }
    }

    fun stopSlot(slotId: Int) {
        activeDisplayIds.remove(slotId)
        executor.execute {
            runCatching { binding?.current?.stopSlot(slotId) }
        }
    }

    fun stopAll() {
        activeDisplayIds.clear()
        executor.execute {
            runCatching { binding?.current?.stopAllSlots() }
            runCatching { binding?.release() }
            binding = null
        }
    }

    private fun ensureHost(): ILaunchHost? {
        val existing = binding
        if (existing?.current != null && existing.currentState == HelperBinding.State.BOUND) {
            return existing.current
        }
        existing?.release()

        if (!Privileged.now(appContext).shizukuReady) return null

        val args = ShizukuHelper.args(
            context = appContext,
            service = LaunchHostService::class.java,
            suffix = "limoplay_slots",
            tag = "limoplay-multislot"
        )
        val transport = ShizukuHelper(args, ILaunchHost.Stub::asInterface, remove = false)
        val newBinding = HelperBinding(transport) {
            activeDisplayIds.clear()
            modeController.onBinderDied()
            CrashLogger.recordError("MultiSlot", "Shizuku LaunchHost binder died -> fallback SAFE_MODE")
        }
        binding = newBinding
        return newBinding.connect(timeoutMs = 5_000L)
    }
}
