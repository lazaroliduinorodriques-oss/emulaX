package com.emulax.app.ui.launcher

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.Choreographer
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

data class SystemStats(val uiFps: Int = 0, val tempC: Float = 0f, val battery: Int = 0, val charging: Boolean = false)

/** FPS da própria UI + temperatura/bateria. Durante o jogo, o FPS deve vir do motor (DXVK HUD / frame stats). */
@Composable
fun rememberSystemStats(): State<SystemStats> {
    val ctx = LocalContext.current
    val frames = remember { IntArray(1) }
    DisposableEffect(Unit) {
        val cb = object : Choreographer.FrameCallback {
            override fun doFrame(t: Long) { frames[0]++; Choreographer.getInstance().postFrameCallback(this) }
        }
        Choreographer.getInstance().postFrameCallback(cb)
        onDispose { Choreographer.getInstance().removeFrameCallback(cb) }
    }
    return produceState(SystemStats()) {
        while (true) {
            delay(1000)
            val fps = frames[0]; frames[0] = 0
            val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
            val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val temp = (i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
            val st = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            value = SystemStats(fps, temp, level * 100 / scale,
                st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL)
        }
    }
}
