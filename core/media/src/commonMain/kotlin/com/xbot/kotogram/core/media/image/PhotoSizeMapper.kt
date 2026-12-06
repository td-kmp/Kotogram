package com.xbot.kotogram.core.media.image

import coil3.map.Mapper
import coil3.request.Options
import coil3.size.pxOrElse
import com.xbot.kotogram.core.media.extensions.fitting
import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.Photo

// Adapted from PhotoResources' representation choice: the smallest size that covers the view, or the largest.
internal class PhotoSizeMapper : Mapper<Photo, File> {
    override fun map(
        data: Photo,
        options: Options,
    ): File? = data.fitting(
        width = options.size.width.pxOrElse { Int.MAX_VALUE },
        height = options.size.height.pxOrElse { Int.MAX_VALUE },
    )?.photo
}
