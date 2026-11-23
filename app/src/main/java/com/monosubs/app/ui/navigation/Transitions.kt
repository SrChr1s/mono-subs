package com.monosubs.app.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute

/**
 * Transiciones de navegación estilo Material:
 *  - entre pestañas de la barra (o al salir del onboarding): fundido cruzado corto, sin zoom;
 *  - hacia/desde pantallas de detalle: push horizontal (el detalle entra por la derecha y la
 *    pantalla de abajo se corre un poco a la izquierda); al volver, a la inversa.
 */
private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

private const val PUSH_MS = 300
private const val CROSSFADE_MS = 150
private const val PARALLAX_DIVISOR = 4   // la pantalla de abajo se mueve 1/4 de su ancho
private const val UNDERLAY_ALPHA = 0.5f

/** Pestañas de la barra inferior. */
fun NavBackStackEntry.isTab(): Boolean = destination.run {
    hasRoute(Home::class) || hasRoute(Subscriptions::class) || hasRoute(Stats::class) || hasRoute(Settings::class)
}

private fun NavBackStackEntry.isDetail(): Boolean = !isTab() && !destination.hasRoute(Onboarding::class)

private val AnimatedContentTransitionScope<NavBackStackEntry>.isPush: Boolean
    get() = initialState.isDetail() || targetState.isDetail()

private val crossfadeIn: EnterTransition = fadeIn(tween(CROSSFADE_MS))
private val crossfadeOut: ExitTransition = fadeOut(tween(CROSSFADE_MS))

/** Pantalla que entra al navegar hacia adelante. */
fun AnimatedContentTransitionScope<NavBackStackEntry>.monoEnter(): EnterTransition =
    if (isPush) slideIntoContainer(SlideDirection.Start, tween(PUSH_MS, easing = EmphasizedDecelerate))
    else crossfadeIn

/** Pantalla que queda debajo al navegar hacia adelante. */
fun AnimatedContentTransitionScope<NavBackStackEntry>.monoExit(): ExitTransition =
    if (isPush) slideOutOfContainer(
        SlideDirection.Start, tween(PUSH_MS, easing = EmphasizedDecelerate), targetOffset = { it / PARALLAX_DIVISOR },
    ) + fadeOut(tween(PUSH_MS), targetAlpha = UNDERLAY_ALPHA)
    else crossfadeOut

/** Pantalla que reaparece al volver. */
fun AnimatedContentTransitionScope<NavBackStackEntry>.monoPopEnter(): EnterTransition =
    if (isPush) slideIntoContainer(
        SlideDirection.End, tween(PUSH_MS, easing = EmphasizedDecelerate), initialOffset = { it / PARALLAX_DIVISOR },
    ) + fadeIn(tween(PUSH_MS), initialAlpha = UNDERLAY_ALPHA)
    else crossfadeIn

/** Pantalla que se va al volver. */
fun AnimatedContentTransitionScope<NavBackStackEntry>.monoPopExit(): ExitTransition =
    if (isPush) slideOutOfContainer(SlideDirection.End, tween(PUSH_MS, easing = EmphasizedAccelerate))
    else crossfadeOut
