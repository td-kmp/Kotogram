package com.xbot.kotogram.core.designsystem.component.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import com.xbot.kotogram.core.designsystem.appkit.MacGlassButton
import com.xbot.kotogram.core.designsystem.appkit.MacNavigationBar
import com.xbot.kotogram.core.designsystem.component.AppleTopBarOverride
import com.xbot.kotogram.core.designsystem.component.LocalCheckboxOverride
import com.xbot.kotogram.core.designsystem.component.LocalGlassButtonOverride
import com.xbot.kotogram.core.designsystem.component.LocalGlassIconButtonOverride
import com.xbot.kotogram.core.designsystem.component.LocalMenuOverride
import com.xbot.kotogram.core.designsystem.component.LocalNavigationBarOverride
import com.xbot.kotogram.core.designsystem.component.LocalProgressIndicatorOverride
import com.xbot.kotogram.core.designsystem.component.LocalScrollIndicatorOverride
import com.xbot.kotogram.core.designsystem.component.LocalSwitchOverride
import com.xbot.kotogram.core.designsystem.component.LocalTopBarOverride
import com.xbot.kotogram.core.designsystem.theme.currentPlatform
import dev.nucleusframework.window.tao.LocalTaoWindow

@Composable
internal actual fun platformComponentOverrides(): Array<ProvidedValue<*>> {
    if (!currentPlatform.isApple) return []
    val native = LocalTaoWindow.current != null
    return listOfNotNull(
        LocalTopBarOverride provides AppleTopBarOverride,
        if (native) LocalProgressIndicatorOverride provides MacSpinnerOverride else null,
        if (native) LocalMenuOverride provides MacPopUpMenuOverride else null,
        if (native) LocalSwitchOverride provides MacSwitchOverride else null,
        if (native) LocalCheckboxOverride provides MacCheckboxOverride else null,
        if (native) LocalScrollIndicatorOverride provides MacScrollIndicatorOverride else null,
        if (native && hasGlassButtons) LocalGlassButtonOverride provides MacGlassButtonOverride else null,
        if (native && hasGlassButtons) LocalGlassIconButtonOverride provides MacGlassIconButtonOverride else null,
        if (native && hasGlassBar) LocalNavigationBarOverride provides MacNavigationBarOverride else null,
    ).toTypedArray()
}

private val hasGlassButtons: Boolean by lazy { MacGlassButton.isSupported }

private val hasGlassBar: Boolean by lazy { MacNavigationBar.isSupported }
