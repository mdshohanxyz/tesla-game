package com.teslaflyingsim.app.platform

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.teslaflyingsim.app.model.GraphicsQuality

data class DeviceRenderProfile(
    val isSamsungDevice: Boolean,
    val deviceLabel: String,
    val totalRamGb: Float,
    val renderScale: Float,
    val drawDistance: Float,
    val targetFps: Int,
)

object SamsungOptimizer {

    fun buildRenderProfile(
        context: Context,
        quality: GraphicsQuality,
        batterySaver: Boolean,
    ): DeviceRenderProfile {
        val isSamsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true)
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamGb = if (memInfo.totalMem > 0L) {
            memInfo.totalMem / (1024f * 1024f * 1024f)
        } else {
            6.0f
        }

        val baseScale = when (quality) {
            GraphicsQuality.LOW -> 0.72f
            GraphicsQuality.MEDIUM -> 0.85f
            GraphicsQuality.HIGH -> 1.0f
            GraphicsQuality.ULTRA -> 1.0f
        }

        // Samsung Galaxy thermal/RAM tuning for sustained 60fps without Exynos/Snapdragon throttling
        val samsungScaleAdjust = if (isSamsung && totalRamGb < 5.5f && quality != GraphicsQuality.LOW) {
            0.85f
        } else {
            baseScale
        }
        val finalScale = if (batterySaver) (samsungScaleAdjust * 0.82f).coerceAtLeast(0.65f) else samsungScaleAdjust

        val drawDist = when (quality) {
            GraphicsQuality.LOW -> 650f
            GraphicsQuality.MEDIUM -> 900f
            GraphicsQuality.HIGH -> 1250f
            GraphicsQuality.ULTRA -> 1650f
        }

        val targetFps = if (batterySaver) 45 else 60
        val label = if (isSamsung) {
            "Samsung ${Build.MODEL} (${"%.1f".format(totalRamGb)} GB)"
        } else {
            "${Build.MANUFACTURER} ${Build.MODEL}"
        }

        return DeviceRenderProfile(
            isSamsungDevice = isSamsung,
            deviceLabel = label,
            totalRamGb = totalRamGb,
            renderScale = finalScale,
            drawDistance = drawDist,
            targetFps = targetFps,
        )
    }

    fun applyImmersiveFullscreen(activity: Activity) {
        WindowCompat.setDecorFitsSystemWindows(activity.window, false)
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val attrs = activity.window.attributes
            attrs.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            activity.window.attributes = attrs
        }
        val controller = WindowInsetsControllerCompat(activity.window, activity.window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    fun requestSmoothRefreshRate(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val display = activity.display ?: return
            val preferred = display.supportedModes
                .filter { it.physicalWidth == display.mode.physicalWidth && it.physicalHeight == display.mode.physicalHeight }
                .minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }
            if (preferred != null) {
                val attrs = activity.window.attributes
                attrs.preferredDisplayModeId = preferred.modeId
                activity.window.attributes = attrs
            }
        }
    }
}
