package com.xbot.kotogram

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.shared.di.AndroidAppGraph
import com.xbot.kotogram.shared.di.AppGraphOwner
import com.xbot.kotogram.shared.di.createAppGraph
import com.xbot.kotogram.shared.webproxy.AndroidWebProxyCarrierHost
import kotlinx.coroutines.flow.map

class KotogramApplication :
    Application(),
    AppGraphOwner {
    override lateinit var appGraph: AndroidAppGraph

    override fun onCreate() {
        super.onCreate()
        appGraph = createAppGraph(
            context = this,
            bindings = ApplicationBindings(
                // Adapted from Telegram X's BaseActivity: in the foreground while an activity is resumed.
                applicationInForeground = ProcessLifecycleOwner.get().lifecycle.currentStateFlow.map {
                    it.isAtLeast(Lifecycle.State.RESUMED)
                },
                webProxyCarrierHost = AndroidWebProxyCarrierHost(this),
                isDebuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0,
            ),
        )
    }
}
