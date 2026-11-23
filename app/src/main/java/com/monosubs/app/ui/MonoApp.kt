package com.monosubs.app.ui

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.core.util.Consumer
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import com.monosubs.app.R
import com.monosubs.app.data.MascotEvent
import com.monosubs.app.data.MascotEventBus
import com.monosubs.app.domain.MonoMood
import com.monosubs.app.ui.components.MonoMascot
import com.monosubs.app.ui.navigation.Categories
import com.monosubs.app.ui.navigation.ExchangeRates
import com.monosubs.app.ui.navigation.Home
import com.monosubs.app.ui.navigation.Onboarding
import com.monosubs.app.ui.navigation.Settings
import com.monosubs.app.ui.navigation.Stats
import com.monosubs.app.ui.navigation.SubscriptionDetail
import com.monosubs.app.ui.navigation.SubscriptionEdit
import com.monosubs.app.ui.navigation.Taxes
import com.monosubs.app.ui.navigation.Subscriptions
import com.monosubs.app.ui.navigation.isTab
import com.monosubs.app.ui.navigation.monoEnter
import com.monosubs.app.ui.navigation.monoExit
import com.monosubs.app.ui.navigation.monoPopEnter
import com.monosubs.app.ui.navigation.monoPopExit
import com.monosubs.app.ui.screens.home.HomeScreen
import com.monosubs.app.ui.screens.onboarding.OnboardingScreen
import com.monosubs.app.ui.screens.settings.CategoriesScreen
import com.monosubs.app.ui.screens.settings.ExchangeRatesScreen
import com.monosubs.app.ui.screens.settings.SettingsScreen
import com.monosubs.app.ui.screens.settings.TaxesScreen
import com.monosubs.app.ui.screens.stats.StatsScreen
import com.monosubs.app.ui.screens.subscriptions.SubscriptionDetailScreen
import com.monosubs.app.ui.screens.subscriptions.SubscriptionEditScreen
import com.monosubs.app.ui.screens.subscriptions.SubscriptionsScreen
import com.monosubs.app.work.DEEP_LINK_BASE
import kotlinx.coroutines.delay
import kotlin.reflect.KClass

private data class TopLevel(val route: Any, val routeClass: KClass<*>, val labelRes: Int, val icon: ImageVector)

private val topLevelDestinations = listOf(
    TopLevel(Home, Home::class, R.string.nav_home, Icons.Filled.Home),
    TopLevel(Subscriptions, Subscriptions::class, R.string.nav_subscriptions, Icons.Filled.Autorenew),
    TopLevel(Stats, Stats::class, R.string.nav_stats, Icons.Filled.Insights),
    TopLevel(Settings, Settings::class, R.string.nav_settings, Icons.Filled.Settings),
)

@Composable
fun MonoApp(onboardingDone: Boolean, mascotEvents: MascotEventBus) {
    val navController = rememberNavController()
    // La app ya abierta recibe el toque de una notificación como un intent nuevo (launchMode singleTop).
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(activity, navController) {
        val listener = Consumer<Intent> { navController.handleDeepLink(it) }
        activity?.addOnNewIntentListener(listener)
        onDispose { activity?.removeOnNewIntentListener(listener) }
    }
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination

    val showBar = backStack?.isTab() == true
    // La barra flota sobre el NavHost (no es el bottomBar de un Scaffold) para que el contenido no
    // cambie de tamaño mientras se anima. Las pestañas reservan su alto con este padding.
    val density = LocalDensity.current
    var barHeight by remember { mutableStateOf(0.dp) }

    // Surface (y no un Box con fondo) para que LocalContentColor sea onBackground: las pantallas sin
    // Scaffold propio dibujarían texto negro sobre fondo oscuro en modo oscuro.
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Box(Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = if (onboardingDone) Home else Onboarding,
                enterTransition = { monoEnter() },
                exitTransition = { monoExit() },
                popEnterTransition = { monoPopEnter() },
                popExitTransition = { monoPopExit() },
                // El gesto de back predictivo tiene sus propias transiciones; sin esto usa un zoom-out por defecto.
                predictivePopEnterTransition = { _ -> monoPopEnter() },
                predictivePopExitTransition = { _ -> monoPopExit() },
            ) {
                composable<Onboarding> {
                    OnboardingScreen(onFinished = {
                        navController.navigate(Home) { popUpTo<Onboarding> { inclusive = true } }
                    })
                }
                composable<Home> {
                    Box(Modifier.padding(bottom = barHeight)) {
                        HomeScreen(
                            onOpenSubscription = { navController.navigate(SubscriptionDetail(it)) },
                            onAddSubscription = { navController.navigate(SubscriptionEdit()) },
                            onOpenRates = { navController.navigate(ExchangeRates) },
                        )
                    }
                }
                composable<ExchangeRates> { ExchangeRatesScreen(onBack = { navController.popBackStack() }) }
                composable<Subscriptions> {
                    Box(Modifier.padding(bottom = barHeight)) {
                        SubscriptionsScreen(
                            onOpen = { navController.navigate(SubscriptionDetail(it)) },
                            onAdd = { navController.navigate(SubscriptionEdit()) },
                        )
                    }
                }
                composable<SubscriptionEdit> { SubscriptionEditScreen(onClose = { navController.popBackStack() }) }
                composable<SubscriptionDetail>(
                    deepLinks = listOf(navDeepLink<SubscriptionDetail>(basePath = DEEP_LINK_BASE)),
                ) {
                    SubscriptionDetailScreen(
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(SubscriptionEdit(id = it)) },
                    )
                }
                composable<Stats> {
                    Box(Modifier.padding(bottom = barHeight)) {
                        StatsScreen(onOpenRates = { navController.navigate(ExchangeRates) })
                    }
                }
                composable<Settings> {
                    Box(Modifier.padding(bottom = barHeight)) {
                        SettingsScreen(
                            onOpenRates = { navController.navigate(ExchangeRates) },
                            onOpenCategories = { navController.navigate(Categories) },
                            onOpenTaxes = { navController.navigate(Taxes) },
                        )
                    }
                }
                composable<Categories> { CategoriesScreen(onBack = { navController.popBackStack() }) }
                composable<Taxes> { TaxesScreen(onBack = { navController.popBackStack() }) }
            }

            AnimatedVisibility(
                visible = showBar,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
            ) {
                NavigationBar(Modifier.onSizeChanged { barHeight = with(density) { it.height.toDp() } }) {
                    topLevelDestinations.forEach { item ->
                        val label = stringResource(item.labelRes)
                        NavigationBarItem(
                            selected = destination?.hierarchy?.any { it.hasRoute(item.routeClass) } == true,
                            onClick = { navController.navigateTopLevel(item.route) },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(selectedTextColor = MaterialTheme.colorScheme.onSurface),
                        )
                    }
                }
            }
            MascotToast(mascotEvents, Modifier.align(Alignment.BottomCenter).padding(bottom = if (showBar) barHeight else 0.dp))
        }
    }
}

private fun NavHostController.navigateTopLevel(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** El mono aparece unos segundos reaccionando a lo que acaba de pasar (suscripción agregada, cancelada...). */
@Composable
private fun MascotToast(bus: MascotEventBus, modifier: Modifier = Modifier) {
    var current by remember { mutableStateOf<MascotEvent?>(null) }
    LaunchedEffect(bus) {
        bus.events.collect { event ->
            current = event
            delay(2600)
            current = null
        }
    }
    AnimatedVisibility(
        visible = current != null,
        modifier = modifier.padding(bottom = 16.dp),
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        val event = current
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shadowElevation = 6.dp,
        ) {
            Row(
                Modifier.padding(start = 8.dp, end = 20.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (event != null) {
                    MonoMascot(event.mood, size = 64.dp, bounce = false)
                    Text(stringResource(event.message), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}
