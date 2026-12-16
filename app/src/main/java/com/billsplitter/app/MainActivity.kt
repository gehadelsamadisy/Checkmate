package com.billsplitter.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import com.billsplitter.app.ui.BillViewModel
import com.billsplitter.app.ui.Screen
import com.billsplitter.app.ui.screens.EditorScreen
import com.billsplitter.app.ui.screens.HistoryScreen
import com.billsplitter.app.ui.screens.SetupScreen
import com.billsplitter.app.ui.screens.SummaryScreen
import com.billsplitter.app.ui.theme.BillTheme

class MainActivity : ComponentActivity() {

    private val vm: BillViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val dark = when (vm.themeMode) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                )
                onDispose {}
            }
            BillTheme(dark) {
                App(vm)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        vm.flushNow()
    }
}

@Composable
private fun App(vm: BillViewModel) {
    BackHandler(enabled = vm.screen != Screen.History) { vm.back() }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Crossfade(targetState = vm.screen, label = "screen") { screen ->
            when (screen) {
                Screen.History -> HistoryScreen(vm)
                Screen.Setup -> SetupScreen(vm)
                is Screen.Editor -> EditorScreen(vm, screen.billId)
                is Screen.Summary -> SummaryScreen(vm, screen.billId)
            }
        }
    }
}
