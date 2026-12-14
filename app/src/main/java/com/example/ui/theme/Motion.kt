package com.example.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.local.AnimationPreferences
import com.example.data.local.AnimationStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * App-wide AnimationPreferences state holder exposed via CompositionLocal.
 * Every transition, spring, tween, scroll reveal, and micro-interaction reads from here.
 */
val LocalAnimationPreferences = staticCompositionLocalOf { AnimationPreferences() }

/**
 * Centralized, preference-driven motion tokens (GPU graphicsLayer-only for silky 60–120fps).
 * Respects master Animations On/Off, Transition Style (Fade / Slide / Glass Morph),
 * Animation Speed (Slow / Normal / Fast), and Reduce Motion mode.
 */
object KhataMotion {
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 1.0f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val AmountRollEasing = CubicBezierEasing(0.16f, 1.0f, 0.3f, 1.0f)

    const val DURATION_TAB_MS = 320
    const val DURATION_DETAIL_ENTER_MS = 360
    const val DURATION_DETAIL_EXIT_MS = 300
    const val DURATION_AMOUNT_MS = 820
    const val DURATION_SPARKLINE_MS = 700
    const val DURATION_SHIMMER_MS = 1150

    // Base default specs (kept for backwards compatibility; prefer preference-aware helpers below)
    val pressSpring = spring<Float>(dampingRatio = 0.48f, stiffness = 420f)
    val tabBounceSpring = spring<Float>(dampingRatio = 0.44f, stiffness = 380f)
    val revealSpring = spring<Float>(dampingRatio = 0.70f, stiffness = 240f)
    val bouncySpring = spring<Float>(dampingRatio = 0.56f, stiffness = 320f)
    val modalEnterSpring = spring<Float>(dampingRatio = 0.68f, stiffness = 320f)
    val contentSizeSpring = spring<IntSize>(dampingRatio = 0.76f, stiffness = 300f)
    val navSlideSpring = spring<IntOffset>(dampingRatio = 0.78f, stiffness = 290f)
    val bottomBarSpring = spring<IntOffset>(dampingRatio = 0.74f, stiffness = 340f)
    val navScaleSpring = spring<Float>(dampingRatio = 0.76f, stiffness = 310f)
    val listPlacementSpring = spring<IntOffset>(dampingRatio = 0.72f, stiffness = 260f)

    fun <T> emphasizedTween(durationMillis: Int = DURATION_DETAIL_ENTER_MS) =
        tween<T>(durationMillis = durationMillis, easing = EmphasizedDecelerate)

    // -------------------------------------------------------------------------
    // Preference-aware FiniteAnimationSpec builders
    // -------------------------------------------------------------------------

    fun <T> tweenSpec(
        prefs: AnimationPreferences,
        baseMs: Int,
        easing: Easing = EmphasizedDecelerate,
        essential: Boolean = true
    ): FiniteAnimationSpec<T> {
        val ms = prefs.duration(baseMs, essential = essential)
        return if (ms <= 0) snap() else tween(durationMillis = ms, easing = easing)
    }

    fun pressSpring(prefs: AnimationPreferences): FiniteAnimationSpec<Float> =
        if (!prefs.allowEssentialMotion) snap()
        else spring(
            dampingRatio = prefs.damping(0.52f),
            stiffness = prefs.stiffness(420f)
        )

    fun tabBounceSpring(prefs: AnimationPreferences): FiniteAnimationSpec<Float> =
        if (!prefs.allowDecorativeMotion) snap()
        else spring(
            dampingRatio = prefs.damping(0.46f),
            stiffness = prefs.stiffness(380f)
        )

    fun revealSpring(prefs: AnimationPreferences): FiniteAnimationSpec<Float> =
        if (!prefs.allowDecorativeMotion) snap()
        else spring(
            dampingRatio = prefs.damping(0.70f),
            stiffness = prefs.stiffness(240f)
        )

    fun modalEnterSpring(prefs: AnimationPreferences): FiniteAnimationSpec<Float> =
        if (!prefs.allowDecorativeMotion) snap()
        else spring(
            dampingRatio = prefs.damping(0.68f),
            stiffness = prefs.stiffness(320f)
        )

    fun contentSizeSpec(prefs: AnimationPreferences): FiniteAnimationSpec<IntSize> =
        if (!prefs.allowEssentialMotion) snap()
        else if (prefs.reduceMotion) tweenSpec(prefs, 140, StandardEasing, essential = true)
        else spring(
            dampingRatio = prefs.damping(0.76f),
            stiffness = prefs.stiffness(300f)
        )

    fun navSlideSpring(prefs: AnimationPreferences): FiniteAnimationSpec<IntOffset> =
        if (!prefs.allowDecorativeMotion) snap()
        else spring(
            dampingRatio = prefs.damping(0.78f),
            stiffness = prefs.stiffness(290f)
        )

    fun navScaleSpring(prefs: AnimationPreferences): FiniteAnimationSpec<Float> =
        if (!prefs.allowDecorativeMotion) snap()
        else spring(
            dampingRatio = prefs.damping(0.76f),
            stiffness = prefs.stiffness(310f)
        )

    fun bottomBarSpring(prefs: AnimationPreferences): FiniteAnimationSpec<IntOffset> =
        if (!prefs.allowEssentialMotion) snap()
        else if (prefs.reduceMotion) tweenSpec(prefs, 120, StandardEasing, essential = true)
        else spring(
            dampingRatio = prefs.damping(0.74f),
            stiffness = prefs.stiffness(340f)
        )

    fun listPlacementSpec(prefs: AnimationPreferences): FiniteAnimationSpec<IntOffset>? =
        if (!prefs.allowDecorativeMotion) null
        else spring(
            dampingRatio = prefs.damping(0.74f),
            stiffness = prefs.stiffness(260f)
        )

    fun listFadeInSpec(prefs: AnimationPreferences): FiniteAnimationSpec<Float>? =
        if (!prefs.allowDecorativeMotion) null
        else tweenSpec(prefs, 220, EmphasizedDecelerate, essential = false)

    fun listFadeOutSpec(prefs: AnimationPreferences): FiniteAnimationSpec<Float>? =
        if (!prefs.allowDecorativeMotion) null
        else tweenSpec(prefs, 150, StandardEasing, essential = false)

    // -------------------------------------------------------------------------
    // Preference-aware Navigation & Container Transitions
    // -------------------------------------------------------------------------

    fun navEnterTransition(
        prefs: AnimationPreferences,
        isDetail: Boolean = false
    ): EnterTransition {
        if (!prefs.allowEssentialMotion) return EnterTransition.None
        val fadeMs = if (isDetail) 260 else 220
        val fadeSpec = tweenSpec<Float>(prefs, fadeMs, EmphasizedDecelerate, essential = true)
        if (prefs.reduceMotion) return fadeIn(animationSpec = fadeSpec)

        return when (prefs.style) {
            AnimationStyle.FADE -> fadeIn(animationSpec = fadeSpec)
            AnimationStyle.SLIDE -> {
                val fraction = if (isDetail) 4 else 14
                slideInHorizontally(animationSpec = navSlideSpring(prefs)) { it / fraction } +
                    fadeIn(animationSpec = fadeSpec)
            }
            AnimationStyle.GLASS_MORPH -> {
                val initialScale = if (isDetail) 0.91f else 0.95f
                scaleIn(initialScale = initialScale, animationSpec = navScaleSpring(prefs)) +
                    fadeIn(animationSpec = fadeSpec)
            }
        }
    }

    fun navExitTransition(
        prefs: AnimationPreferences,
        isDetail: Boolean = false
    ): ExitTransition {
        if (!prefs.allowEssentialMotion) return ExitTransition.None
        val fadeMs = if (isDetail) 200 else 180
        val fadeSpec = tweenSpec<Float>(prefs, fadeMs, StandardEasing, essential = true)
        if (prefs.reduceMotion) return fadeOut(animationSpec = fadeSpec)

        return when (prefs.style) {
            AnimationStyle.FADE -> fadeOut(animationSpec = fadeSpec)
            AnimationStyle.SLIDE -> {
                val fraction = if (isDetail) -10 else -20
                slideOutHorizontally(animationSpec = navSlideSpring(prefs)) { it / fraction } +
                    fadeOut(animationSpec = fadeSpec)
            }
            AnimationStyle.GLASS_MORPH -> {
                val targetScale = if (isDetail) 1.04f else 0.97f
                scaleOut(targetScale = targetScale, animationSpec = navScaleSpring(prefs)) +
                    fadeOut(animationSpec = fadeSpec)
            }
        }
    }

    fun navPopEnterTransition(
        prefs: AnimationPreferences,
        isDetail: Boolean = false
    ): EnterTransition {
        if (!prefs.allowEssentialMotion) return EnterTransition.None
        val fadeSpec = tweenSpec<Float>(prefs, 240, EmphasizedDecelerate, essential = true)
        if (prefs.reduceMotion) return fadeIn(animationSpec = fadeSpec)

        return when (prefs.style) {
            AnimationStyle.FADE -> fadeIn(animationSpec = fadeSpec)
            AnimationStyle.SLIDE -> {
                val fraction = if (isDetail) -6 else -14
                slideInHorizontally(animationSpec = navSlideSpring(prefs)) { it / fraction } +
                    fadeIn(animationSpec = fadeSpec)
            }
            AnimationStyle.GLASS_MORPH -> {
                scaleIn(initialScale = 1.04f, animationSpec = navScaleSpring(prefs)) +
                    fadeIn(animationSpec = fadeSpec)
            }
        }
    }

    fun navPopExitTransition(
        prefs: AnimationPreferences,
        isDetail: Boolean = false
    ): ExitTransition {
        if (!prefs.allowEssentialMotion) return ExitTransition.None
        val fadeSpec = tweenSpec<Float>(prefs, 210, EmphasizedAccelerate, essential = true)
        if (prefs.reduceMotion) return fadeOut(animationSpec = fadeSpec)

        return when (prefs.style) {
            AnimationStyle.FADE -> fadeOut(animationSpec = fadeSpec)
            AnimationStyle.SLIDE -> {
                val fraction = if (isDetail) 4 else 14
                slideOutHorizontally(animationSpec = navSlideSpring(prefs)) { it / fraction } +
                    fadeOut(animationSpec = fadeSpec)
            }
            AnimationStyle.GLASS_MORPH -> {
                scaleOut(targetScale = 0.92f, animationSpec = navScaleSpring(prefs)) +
                    fadeOut(animationSpec = fadeSpec)
            }
        }
    }

    fun contentTransform(prefs: AnimationPreferences): ContentTransform {
        if (!prefs.allowEssentialMotion) {
            return EnterTransition.None togetherWith ExitTransition.None
        }
        val enterFade = fadeIn(tweenSpec(prefs, 200, EmphasizedDecelerate, essential = true))
        val exitFade = fadeOut(tweenSpec(prefs, 140, StandardEasing, essential = true))
        if (prefs.reduceMotion || prefs.style == AnimationStyle.FADE) {
            return enterFade togetherWith exitFade
        }
        return when (prefs.style) {
            AnimationStyle.SLIDE -> enterFade togetherWith exitFade
            AnimationStyle.GLASS_MORPH ->
                (enterFade + scaleIn(initialScale = 0.97f, animationSpec = navScaleSpring(prefs))) togetherWith
                    (exitFade + scaleOut(targetScale = 0.98f, animationSpec = navScaleSpring(prefs)))
            AnimationStyle.FADE -> enterFade togetherWith exitFade
        }
    }

    fun expandFadeEnter(prefs: AnimationPreferences): EnterTransition {
        if (!prefs.allowEssentialMotion) return EnterTransition.None
        val fade = fadeIn(tweenSpec(prefs, 200, EmphasizedDecelerate, essential = true))
        if (prefs.reduceMotion) return fade
        return expandVertically(animationSpec = contentSizeSpec(prefs)) + fade
    }

    fun shrinkFadeExit(prefs: AnimationPreferences): ExitTransition {
        if (!prefs.allowEssentialMotion) return ExitTransition.None
        val fade = fadeOut(tweenSpec(prefs, 150, StandardEasing, essential = true))
        if (prefs.reduceMotion) return fade
        return shrinkVertically(animationSpec = contentSizeSpec(prefs)) + fade
    }

    fun bottomBarEnter(prefs: AnimationPreferences): EnterTransition {
        if (!prefs.allowEssentialMotion) return EnterTransition.None
        val fade = fadeIn(tweenSpec(prefs, 180, EmphasizedDecelerate, essential = true))
        if (prefs.reduceMotion) return fade
        return slideInVertically(animationSpec = bottomBarSpring(prefs)) { it } + fade
    }

    fun bottomBarExit(prefs: AnimationPreferences): ExitTransition {
        if (!prefs.allowEssentialMotion) return ExitTransition.None
        val fade = fadeOut(tweenSpec(prefs, 140, StandardEasing, essential = true))
        if (prefs.reduceMotion) return fade
        return slideOutVertically(animationSpec = bottomBarSpring(prefs)) { it } + fade
    }

    fun fabEnter(prefs: AnimationPreferences): EnterTransition {
        if (!prefs.allowEssentialMotion) return EnterTransition.None
        val fade = fadeIn(tweenSpec(prefs, 180, EmphasizedDecelerate, essential = true))
        if (prefs.reduceMotion) return fade
        return scaleIn(initialScale = 0.85f, animationSpec = navScaleSpring(prefs)) + fade
    }

    fun fabExit(prefs: AnimationPreferences): ExitTransition {
        if (!prefs.allowEssentialMotion) return ExitTransition.None
        val fade = fadeOut(tweenSpec(prefs, 140, StandardEasing, essential = true))
        if (prefs.reduceMotion) return fade
        return scaleOut(targetScale = 0.85f, animationSpec = navScaleSpring(prefs)) + fade
    }
}

/**
 * Preference-aware tactile press feedback for cards, buttons, and interactive rows.
 * Instantly disables when Animations are OFF; keeps subtle press feedback in Reduce Motion.
 */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val prefs = LocalAnimationPreferences.current
    if (!prefs.allowEssentialMotion) return@composed this
    val isPressed by interactionSource.collectIsPressedAsState()
    val effectivePressedScale = if (prefs.reduceMotion) 0.985f else pressedScale
    val scale by animateFloatAsState(
        targetValue = if (isPressed) effectivePressedScale else 1f,
        animationSpec = KhataMotion.pressSpring(prefs),
        label = "pressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Preference-aware entrance modifier for AlertDialogs and floating modal containers.
 * Instant when Animations are OFF; short opacity fade in Reduce Motion; spring scale otherwise.
 */
fun Modifier.springScaleEntrance(
    initialScale: Float = 0.91f
): Modifier = composed {
    val prefs = LocalAnimationPreferences.current
    if (!prefs.allowEssentialMotion) return@composed this

    val startScale = if (prefs.allowDecorativeMotion) initialScale else 1f
    val scale = remember(prefs.allowDecorativeMotion) { Animatable(startScale) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(prefs.animationsEnabled, prefs.reduceMotion, prefs.speed) {
        if (prefs.allowDecorativeMotion) {
            launch {
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = KhataMotion.modalEnterSpring(prefs)
                )
            }
        } else {
            scale.snapTo(1f)
        }
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = KhataMotion.tweenSpec(prefs, 190, KhataMotion.EmphasizedDecelerate, essential = true)
            )
        }
    }

    this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        this.alpha = alpha.value
    }
}

/**
 * Preference-aware GPU-accelerated reveal for screen sections.
 * Completely skipped (zero delay, zero Animatable) when Animations are OFF or Reduce Motion is ON.
 */
fun Modifier.staggeredReveal(
    index: Int,
    stepDelayMs: Int = 34,
    slideOffset: Dp = 16.dp
): Modifier = composed {
    val prefs = LocalAnimationPreferences.current
    if (!prefs.allowDecorativeMotion) return@composed this

    val density = LocalDensity.current
    val initialOffsetPx = with(density) { slideOffset.toPx() }
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(initialOffsetPx) }
    val scale = remember { Animatable(0.96f) }

    LaunchedEffect(Unit) {
        val rawDelay = (index.coerceAtLeast(0) * stepDelayMs).coerceAtMost(170)
        val scaledDelay = prefs.duration(rawDelay, essential = false)
        if (scaledDelay > 0) delay(scaledDelay.toLong())
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = KhataMotion.tweenSpec(prefs, 260, KhataMotion.EmphasizedDecelerate, essential = false)
            )
        }
        launch {
            offsetY.animateTo(
                targetValue = 0f,
                animationSpec = KhataMotion.revealSpring(prefs)
            )
        }
        launch {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = KhataMotion.revealSpring(prefs)
            )
        }
    }

    this.graphicsLayer {
        this.alpha = alpha.value
        this.translationY = offsetY.value
        this.scaleX = scale.value
        this.scaleY = scale.value
    }
}

/**
 * Preference-aware scroll-in reveal for LazyColumn items.
 * Completely skipped when Animations are OFF or Reduce Motion is ON.
 */
fun Modifier.springScrollReveal(
    slideOffset: Dp = 14.dp,
    initialScale: Float = 0.965f
): Modifier = composed {
    val prefs = LocalAnimationPreferences.current
    if (!prefs.allowDecorativeMotion) return@composed this

    val density = LocalDensity.current
    val initialOffsetPx = with(density) { slideOffset.toPx() }
    val alpha = remember { Animatable(0.2f) }
    val offsetY = remember { Animatable(initialOffsetPx) }
    val scale = remember { Animatable(initialScale) }

    LaunchedEffect(Unit) {
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = KhataMotion.tweenSpec(prefs, 220, KhataMotion.EmphasizedDecelerate, essential = false)
            )
        }
        launch {
            offsetY.animateTo(
                targetValue = 0f,
                animationSpec = KhataMotion.revealSpring(prefs)
            )
        }
        launch {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = KhataMotion.revealSpring(prefs)
            )
        }
    }

    this.graphicsLayer {
        this.alpha = alpha.value
        this.translationY = offsetY.value
        this.scaleX = scale.value
        this.scaleY = scale.value
    }
}
