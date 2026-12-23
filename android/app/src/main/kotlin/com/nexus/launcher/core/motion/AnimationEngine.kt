package com.nexus.launcher.core.motion

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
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
    val durationMs: Int = 240,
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
            durationMs = 240,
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
    /** Exact expo-out easing curve from original demo CSS: `cubic-bezier(0.16, 1, 0.3, 1)`. */
    val DemoEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    /** Crisp Hyprland-inspired deceleration curve: snappy launch with zero rubbery overshoot. */
    val HyprlandEasing = CubicBezierEasing(0.18f, 1f, 0.28f, 1f)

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
        return (config.durationMs * scale).roundToInt().coerceIn(0, 520)
    }

    /** Critically damped, low-latency float spec for interactive dock/widget feedback at 120Hz. */
    fun tileScaleSpec(config: MotionConfig, systemScale: Float): AnimationSpec<Float> {
        val dur = effectiveDurationMs(config, systemScale)
        if (dur == 0 || config.preset == AnimationPreset.PERFORMANCE) return snap()
        val damping = if (config.preset == AnimationPreset.EXPRESSIVE) {
            config.dampingRatio.coerceIn(0.72f, 1.0f)
        } else {
            config.dampingRatio.coerceIn(0.86f, 1.0f)
        }
        return spring(
            dampingRatio = damping,
            stiffness = config.stiffness.coerceIn(480f, 1600f)
        )
    }

    /** Snappy toggle/switch translation spec (no overshoot). */
    fun switchSpec(config: MotionConfig, systemScale: Float): AnimationSpec<Float> {
        val dur = (effectiveDurationMs(config, systemScale) * 0.65f).roundToInt().coerceIn(0, 180)
        if (dur == 0 || config.preset == AnimationPreset.PERFORMANCE) return snap()
        return tween(durationMillis = dur, easing = HyprlandEasing)
    }

    fun floatSpec(config: MotionConfig, systemScale: Float): AnimationSpec<Float> {
        val dur = effectiveDurationMs(config, systemScale)
        if (dur == 0 || config.preset == AnimationPreset.PERFORMANCE) return snap()
        return if (config.preset == AnimationPreset.MINIMAL) {
            tween(durationMillis = dur, easing = HyprlandEasing)
        } else {
            spring(
                dampingRatio = config.dampingRatio.coerceIn(0.72f, 1.0f),
                stiffness = config.stiffness.coerceIn(240f, 1800f)
            )
        }
    }

    /** Cohesive Hyprland window transition (fade + subtle directional glide + gentle scale). */
    fun overlayEnter(config: MotionConfig, systemScale: Float): EnterTransition {
        val dur = effectiveDurationMs(config, systemScale)
        if (dur == 0) return fadeIn(tween(0))
        val intensity = config.intensity.coerceIn(0.1f, 1.25f)
        return when (config.transitionType) {
            TransitionType.SLIDE_FADE -> fadeIn(tween(dur, easing = HyprlandEasing)) +
                slideInVertically(
                    animationSpec = tween(dur, easing = HyprlandEasing),
                    initialOffsetY = { (it * 0.06f * intensity).roundToInt() }
                ) +
                scaleIn(
                    animationSpec = tween(dur, easing = HyprlandEasing),
                    initialScale = (1f - 0.025f * intensity).coerceIn(0.95f, 0.995f)
                )
            TransitionType.SCALE_FADE -> fadeIn(tween(dur, easing = HyprlandEasing)) + scaleIn(
                animationSpec = spring(
                    dampingRatio = config.dampingRatio.coerceIn(0.78f, 1f),
                    stiffness = config.stiffness.coerceIn(320f, 1500f)
                ),
                initialScale = (1f - 0.045f * intensity).coerceIn(0.92f, 0.99f)
            )
            TransitionType.CROSSFADE -> fadeIn(tween(dur, easing = HyprlandEasing))
            TransitionType.SNAPPY -> fadeIn(tween(dur.coerceAtMost(110), easing = HyprlandEasing))
        }
    }

    fun overlayExit(config: MotionConfig, systemScale: Float): ExitTransition {
        val dur = (effectiveDurationMs(config, systemScale) * 0.86f).roundToInt().coerceIn(0, 420)
        if (dur == 0) return fadeOut(tween(0))
        val intensity = config.intensity.coerceIn(0.1f, 1.25f)
        return when (config.transitionType) {
            TransitionType.SLIDE_FADE -> fadeOut(tween(dur, easing = HyprlandEasing)) +
                slideOutVertically(
                    animationSpec = tween(dur, easing = HyprlandEasing),
                    targetOffsetY = { (it * 0.05f * intensity).roundToInt() }
                ) +
                scaleOut(
                    animationSpec = tween(dur, easing = HyprlandEasing),
                    targetScale = (1f - 0.02f * intensity).coerceIn(0.96f, 0.995f)
                )
            TransitionType.SCALE_FADE -> fadeOut(tween(dur, easing = HyprlandEasing)) + scaleOut(
                animationSpec = tween(dur, easing = HyprlandEasing),
                targetScale = (1f - 0.035f * intensity).coerceIn(0.93f, 0.99f)
            )
            TransitionType.CROSSFADE -> fadeOut(tween(dur, easing = HyprlandEasing))
            TransitionType.SNAPPY -> fadeOut(tween(dur.coerceAtMost(95), easing = HyprlandEasing))
        }
    }

    /** Top-anchored Control Center / Notifications slide down with subtle compositor scale. */
    fun panelEnter(config: MotionConfig, systemScale: Float): EnterTransition {
        val dur = (effectiveDurationMs(config, systemScale) * 0.90f).roundToInt().coerceIn(0, 380)
        if (dur == 0) return fadeIn(tween(0))
        val intensity = config.intensity.coerceIn(0.1f, 1.25f)
        return fadeIn(tween(dur, easing = HyprlandEasing)) +
            slideInVertically(
                animationSpec = tween(dur, easing = HyprlandEasing),
                initialOffsetY = { (-it * 0.07f * intensity).roundToInt() }
            ) +
            scaleIn(
                animationSpec = tween(dur, easing = HyprlandEasing),
                initialScale = (1f - 0.02f * intensity).coerceIn(0.96f, 0.995f)
            )
    }

    fun panelExit(config: MotionConfig, systemScale: Float): ExitTransition {
        val dur = (effectiveDurationMs(config, systemScale) * 0.78f).roundToInt().coerceIn(0, 320)
        if (dur == 0) return fadeOut(tween(0))
        val intensity = config.intensity.coerceIn(0.1f, 1.25f)
        return fadeOut(tween(dur, easing = HyprlandEasing)) +
            slideOutVertically(
                animationSpec = tween(dur, easing = HyprlandEasing),
                targetOffsetY = { (-it * 0.05f * intensity).roundToInt() }
            ) +
            scaleOut(
                animationSpec = tween(dur, easing = HyprlandEasing),
                targetScale = (1f - 0.015f * intensity).coerceIn(0.97f, 0.995f)
            )
    }

    /** App Drawer bottom rise with crisp deceleration and gentle scale settle. */
    fun drawerEnter(config: MotionConfig, systemScale: Float): EnterTransition {
        val dur = (effectiveDurationMs(config, systemScale) * 0.98f).roundToInt().coerceIn(0, 400)
        if (dur == 0) return fadeIn(tween(0))
        val intensity = config.intensity.coerceIn(0.1f, 1.25f)
        return fadeIn(tween(dur, easing = HyprlandEasing)) +
            slideInVertically(
                animationSpec = tween(dur, easing = HyprlandEasing),
                initialOffsetY = { (it * 0.11f * intensity).roundToInt() }
            ) +
            scaleIn(
                animationSpec = tween(dur, easing = HyprlandEasing),
                initialScale = (1f - 0.025f * intensity).coerceIn(0.95f, 0.995f)
            )
    }

    fun drawerExit(config: MotionConfig, systemScale: Float): ExitTransition {
        val dur = (effectiveDurationMs(config, systemScale) * 0.82f).roundToInt().coerceIn(0, 340)
        if (dur == 0) return fadeOut(tween(0))
        val intensity = config.intensity.coerceIn(0.1f, 1.25f)
        return fadeOut(tween(dur, easing = HyprlandEasing)) +
            slideOutVertically(
                animationSpec = tween(dur, easing = HyprlandEasing),
                targetOffsetY = { (it * 0.09f * intensity).roundToInt() }
            )
    }
}

@Immutable
data class ResolvedMotion(
    val config: MotionConfig = MotionConfig(),
    val systemScale: Float = 1f
)

val LocalNexusMotion = staticCompositionLocalOf { ResolvedMotion() }
