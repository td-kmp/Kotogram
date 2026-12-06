package com.xbot.kotogram

import android.app.Application
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.shared.di.initKoin
import com.xbot.kotogram.shared.webproxy.AndroidWebProxyCarrierHost
import kotlinx.coroutines.flow.map
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.koinConfiguration

class KotogramApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(
            applicationBindings = ApplicationBindings(
                // Adapted from Telegram X's BaseActivity: in the foreground while an activity is resumed.
                applicationInForeground = ProcessLifecycleOwner.get().lifecycle.currentStateFlow.map {
                    it.isAtLeast(Lifecycle.State.RESUMED)
                },
                webProxyCarrierHost = AndroidWebProxyCarrierHost(this),
            ),
            config = koinConfiguration { androidContext(this@KotogramApplication) },
        )
    }
}
