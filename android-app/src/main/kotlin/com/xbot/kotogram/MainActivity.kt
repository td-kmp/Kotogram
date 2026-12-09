package com.xbot.kotogram

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.xbot.kotogram.shared.App
import com.xbot.kotogram.shared.di.AppGraphOwner
import com.xbot.kotogram.shared.root.RootNavState

class MainActivity : ComponentActivity() {
    private val appGraph get() = (application as AppGraphOwner).appGraph

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { appGraph.rootNav.state.value is RootNavState.Splash }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            App(appGraph)
        }
    }
}
