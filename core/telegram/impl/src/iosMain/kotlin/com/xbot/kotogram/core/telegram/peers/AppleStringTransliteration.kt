package com.xbot.kotogram.core.telegram.peers

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.cinterop.BetaInteropApi
import platform.Foundation.NSString
import platform.Foundation.NSStringTransformStripCombiningMarks
import platform.Foundation.NSStringTransformToLatin
import platform.Foundation.create
import platform.Foundation.stringByApplyingTransform

// Adapted from Telegram iOS's postboxTransformedString, over Foundation's string transforms.
@OptIn(BetaInteropApi::class)
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class AppleStringTransliteration : StringTransliteration {
    override fun stripCombiningMarks(string: String): String =
        NSString.create(string = string).stringByApplyingTransform(NSStringTransformStripCombiningMarks, false)
            ?: string

    override fun toLatin(string: String): String =
        NSString.create(string = string).stringByApplyingTransform(NSStringTransformToLatin, false) ?: string
}
