package com.xbot.kotogram.shared.extensions

import com.xbot.kotogram.core.resources.Localization
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.resources.background_downloading_files
import com.xbot.kotogram.core.resources.background_sending_media
import com.xbot.kotogram.core.resources.extensions.getString
import com.xbot.kotogram.core.telegram.network.BackgroundWork

internal suspend fun BackgroundWork.Transfers.title(localization: Localization): String = listOfNotNull(
    uploadCount.takeIf { it > 0 }?.let {
        localization.getString(StringResource.Plural(Res.plurals.background_sending_media, it, it))
    },
    downloadCount.takeIf { it > 0 }?.let {
        localization.getString(StringResource.Plural(Res.plurals.background_downloading_files, it, it))
    },
).joinToString(", ")

internal val BackgroundWork.Transfers.percent: String
    get() = "${(progress * PERCENT).toInt()}%"

private const val PERCENT = 100
