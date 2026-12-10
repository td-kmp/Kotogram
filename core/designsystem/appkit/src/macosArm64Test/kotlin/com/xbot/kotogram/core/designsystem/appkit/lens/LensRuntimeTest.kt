package com.xbot.kotogram.core.designsystem.appkit.lens

import kotlinx.cinterop.BetaInteropApi
import platform.Foundation.NSClassFromString
import kotlin.test.Test
import kotlin.test.assertNotNull

@OptIn(BetaInteropApi::class)
class LensRuntimeTest {
    @Test
    fun theLensBuildsWhereTheSystemHasGlass() {
        if (NSClassFromString("NSGlassEffectView") == null) return
        val runtime = assertNotNull(LensRuntime.shared)
        assertNotNull(LensSurface.create(runtime))
    }
}
