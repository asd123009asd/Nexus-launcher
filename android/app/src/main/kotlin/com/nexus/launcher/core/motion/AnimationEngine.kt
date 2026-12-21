package com.nexus.launcher.core.motion

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.math.roundToInt

enum class AnimationPreset(val label: String, val description: String) {
    MINIMAL("Minimal", "Short low-motion transitions for calm focus"),
    SMOOTH("Smooth", "Balanced spring physics and fluid timing"),
    EXPRESSIVE("Expressive", "Elastic motion and dynamic scaling"),
    PERFORMANCE("Performance", "Minimal animation overhead and snappy response")
}

enum class TransitionType(val label: String) {
    SLIDE_FADE("Slide & Fade"),
    SCALE_FADE("Scale & Fade"),
    CROSSFADE("Crossfade"),
    SNAPPY("Snappy")
}

@Immutable
data class MotionConfig(
    val preset: AnimationPreset = AnimationPreset.SMOOTH,
    val durationMs: Int = 260,
    val stiffness: Float = Spring.StiffnessMediumLow,
    val dampingRatio: Float = 0.78f,
    val intensity: Float = 1.0f, // 0.0f..1.4f
    val transitionType: TransitionType = TransitionType.SLIDE_FADE,
    val respectSystemReducedMotion: Boolean = true
) {
    fun withPreset(next: AnimationPreset): MotionConfig = when (next) {
        AnimationPreset.MINIMAL -> copy(
            preset = next,
            durationMs = 140,
            stiffness = Spring.StiffnessHigh,
            dampingRatio = 0.96f,
            intensity = 0.35f,
            transitionType = TransitionType.CROSSFADE
        )
        AnimationPreset.SMOOTH -> copy(
            preset = next,
            durationMs = 260,
            stiffness = Spring.StiffnessMediumLow,
            dampingRatio = 0.78f,
            intensity = 1.0f,
            transitionType = TransitionType.SLIDE_FADE
        )
        AnimationPreset.EXPRESSIVE -> copy(
            preset = next,
            durationMs = 340,
            stiffness = Spring.StiffnessLow,
            dampingRatio = 0.62f,
            intensity = 1.25f,
            transitionType = TransitionType.SCALE_FADE
        )
        AnimationPreset.PERFORMANCE -> copy(
            preset = next,
            durationMs = 90,
            stiffness = Spring.StiffnessHigh,
            dampingRatio = 1.0f,
            intensity = 0.15f,
            transitionType = TransitionType.SNAPPY
        )
    }
}

object MotionEngine {
    /** Reads Android's accessibility animator duration scale (0f = reduced/disabled motion). */
    fun readSystemAnimatorScale(context: Context): Float = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        )
    }.getOrDefault(1.0f)

    fun effectiveDurationMs(config: MotionConfig, systemScale: Float): Int {
        if (config.respectSystemReducedMotion && systemScale <= 0.05f) return 0
        val scale = if (config.respectSystemReducedMotion) systemScale.coerceIn(0f, 1.5f) else 1f
        return (config.durationMs * scale).roundToInt().coerceIn(0, 650)
    }

    fun floatSpec(config: MotionConfig, systemScale: Float): AnimationSpec<Float> {
        val dur = effectiveDurationMs(config, systemScale)
        if (dur == 0 || config.preset == AnimationPreset.PERFORMANCE) return snap()
        return if (config.preset == AnimationPreset.MINIMAL) {
            tween(durationMillis = dur)
        } else {
            spring(
                dampingRatio = config.dampingRatio.coerceIn(0.45f, 1.0f),
                stiffness = config.stiffness.coerceIn(120f, 1800f)
            )
        }
    }

    fun overlayEnter(config: MotionConfig, systemScale: Float): EnterTransition {
        val dur = effectiveDurationMs(config, systemScale)
        if (dur == 0) return fadeIn(tween(0))
        return when (config.transitionType) {
            TransitionType.SLIDE_FADE -> fadeIn(tween(dur)) + slideInVertically(
                animationSpec = tween(dur),
                initialOffsetY = { (it * 0.18f * config.intensity.coerceIn(0.1f, 1.4f)).roundToInt() }
            )
            TransitionType.SCALE_FADE -> fadeIn(tween(dur)) + scaleIn(
                animationSpec = spring(
                    dampingRatio = config.dampingRatio.coerceIn(0.5f, 1f),
                    stiffness = config.stiffness.coerceIn(150f, 1500f)
                ),
                initialScale = (1f - 0.10f * config.intensity.coerceIn(0.1f, 1.4f)).coerceIn(0.82f, 0.99f)
            )
            TransitionType.CROSSFADE -> fadeIn(tween(dur))
            TransitionType.SNAPPY -> fadeIn(tween(dur.coerceAtMost(120)))
        }
    }

    fun overlayExit(config: MotionConfig, systemScale: Float): ExitTransition {
        val dur = effectiveDurationMs(config, systemScale)
        if (dur == 0) return fadeOut(tween(0))
        return when (config.transitionType) {
            TransitionType.SLIDE_FADE -> fadeOut(tween(dur)) + slideOutVertically(
                animationSpec = tween(dur),
                targetOffsetY = { (it * 0.14f * config.intensity.coerceIn(0.1f, 1.4f)).roundToInt() }
            )
            TransitionType.SCALE_FADE -> fadeOut(tween(dur)) + scaleOut(
                animationSpec = tween(dur),
                targetScale = (1f - 0.08f * config.intensity.coerceIn(0.1f, 1.4f)).coerceIn(0.85f, 0.99f)
            )
            TransitionType.CROSSFADE -> fadeOut(tween(dur))
            TransitionType.SNAPPY -> fadeOut(tween(dur.coerceAtMost(100)))
        }
    }
}

@Immutable
data class ResolvedMotion(
    val config: MotionConfig = MotionConfig(),
    val systemScale: Float = 1f
)

val LocalNexusMotion = staticCompositionLocalOf { ResolvedMotion() }
