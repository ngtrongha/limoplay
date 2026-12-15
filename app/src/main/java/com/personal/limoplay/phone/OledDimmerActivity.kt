package com.personal.limoplay.phone

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Pure-black OLED dimmer activity that keeps the phone awake (`FLAG_KEEP_SCREEN_ON`)
 * so Android 17 / HyperOS 4 does not freeze VirtualDisplays while preventing accidental touches.
 * Double-tap anywhere to unlock/close and restore normal screen brightness.
 */
class OledDimmerActivity : ComponentActivity() {

    private var closeReceiver: BroadcastReceiver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val lp = window.attributes
        lp.screenBrightness = 0.01f
        window.attributes = lp

        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == ACTION_CLOSE_DIMMER) {
                    finish()
                }
            }
        }
        val filter = IntentFilter(ACTION_CLOSE_DIMMER)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(receiver, filter)
        }
        closeReceiver = receiver

        setContent {
            var lastTapMs by remember { mutableLongStateOf(0L) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                val now = SystemClock.elapsedRealtime()
                                if (now - lastTapMs <= 350L) {
                                    finish()
                                } else {
                                    lastTapMs = now
                                }
                            },
                            onDoubleTap = { finish() }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "LimoPlay đang chiếu lên màn hình xe",
                        color = Color(0xFF2B2B2E),
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Chạm đúp 2 lần để mở sáng màn hình",
                        color = Color(0xFF202024),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        closeReceiver?.let { runCatching { unregisterReceiver(it) } }
        closeReceiver = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_CLOSE_DIMMER = "com.personal.limoplay.CLOSE_OLED_DIMMER"
    }
}
