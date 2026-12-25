package com.ayab.app.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ayab.app.AppContainer
import com.ayab.app.R
import com.ayab.app.ui.activity.ActivityScreen
import com.ayab.app.ui.files.FilesScreen
import com.ayab.app.ui.home.HomeScreen
import com.ayab.app.ui.order.OrderScreen

enum class Tab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    HOME(R.string.tab_home, R.drawable.ic_home),
    ORDER(R.string.tab_order, R.drawable.ic_order),
    FILES(R.string.tab_files, R.drawable.ic_folder),
    ACTIVITY(R.string.tab_activity, R.drawable.ic_activity),
}

@Composable
fun AyabApp(container: AppContainer) {
    val requisitions = viewModel { RequisitionsViewModel(container.requisitions) }
    val order = viewModel {
        OrderViewModel(container.catalog, container.favourites, container.drafts, container.requisitions, container.clock)
    }
    val files = viewModel { FilesViewModel(container.files) }

    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var tracked by rememberSaveable { mutableStateOf<String?>(null) }
    val track = { number: String -> tracked = number; tab = Tab.ACTIVITY }

    val snackbar = remember { SnackbarHostState() }
    val message by requisitions.message.collectAsStateWithLifecycle()
    val text = message?.let { stringResource(it) }
    LaunchedEffect(text) {
        if (text != null) {
            requisitions.messageShown()
            snackbar.showSnackbar(text)
        }
    }

    BackHandler(tab != Tab.HOME) { tab = Tab.HOME }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { BottomBar(tab) { tab = it } },
    ) { padding ->
        val saved = rememberSaveableStateHolder()
        AnimatedContent(
            tab, Modifier.padding(padding).consumeWindowInsets(padding),
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(90)) }, label = "tab",
        ) { shown ->
            saved.SaveableStateProvider(shown.name) {
                Box(Modifier.fillMaxSize()) {
                    when (shown) {
                        Tab.HOME -> HomeScreen(
                            requisitions, order,
                            onOrder = { tab = Tab.ORDER }, onFiles = { tab = Tab.FILES }, onTrack = track,
                        )
                        Tab.ORDER -> OrderScreen(order, onHome = { tab = Tab.HOME }, onTrack = track)
                        Tab.FILES -> FilesScreen(files)
                        Tab.ACTIVITY -> ActivityScreen(requisitions, tracked) { tracked = it }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomBar(current: Tab, onSelect: (Tab) -> Unit) {
    val haptics = LocalHapticFeedback.current
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == current,
                onClick = {
                    if (tab != current) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onSelect(tab)
                },
                icon = { Icon(painterResource(tab.icon), null) },
                label = { Text(stringResource(tab.label), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
