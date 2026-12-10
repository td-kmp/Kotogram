package com.xbot.kotogram

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.xbot.kotogram.shared.KotogramApp
import com.xbot.kotogram.shared.KotogramAppState
import com.xbot.kotogram.shared.di.AppGraphOwner
import com.xbot.kotogram.shared.openUri

class MainActivity : ComponentActivity() {
    private val appGraph get() = (application as AppGraphOwner).appGraph

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { appGraph.appState.state.value is KotogramAppState.Loading }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            KotogramApp(appGraph)
        }
        if (savedInstanceState == null) openLink(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openLink(intent)
    }

    private fun openLink(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) intent.dataString?.let(::openUri)
    }
}
