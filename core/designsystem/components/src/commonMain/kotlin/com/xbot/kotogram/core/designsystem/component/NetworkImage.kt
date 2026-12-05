@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.StyleResolver
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.stylePropertyOf
import androidx.compose.foundation.style.styleResolver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import com.xbot.kotogram.core.designsystem.style.rememberStyleResolver
import com.xbot.kotogram.core.designsystem.style.theme

val LocalImageLoader = staticCompositionLocalOf<ImageLoader?> { null }

@Composable
fun NetworkImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    thumbnail: Any? = null,
    contentScale: ContentScale = ContentScale.Crop,
    blur: ImageBlur? = null,
    style: NetworkImageStyle = NetworkImageStyle,
) {
    val resolver = rememberStyleResolver(NetworkImageStyle.Default, style, ::NetworkImageStyleScopeImpl)
    val context = LocalPlatformContext.current
    val imageLoader = rememberImageLoader()
    val request = remember(model, context, blur) {
        ImageRequest.Builder(context)
            .data(model)
            .crossfade(FADE_IN_MILLIS)
            .apply { if (blur != null) transformations(BlurTransformation(blur)).size(blur.decodeSize) }
            .build()
    }
    val placeholder = if (thumbnail != null) {
        val thumbnailRequest = remember(thumbnail, context, blur) {
            ImageRequest.Builder(context)
                .data(thumbnail)
                .memoryCacheKey((thumbnail as? ByteArray)?.let { "thumbnail:${it.size}:${it.contentHashCode()}" })
                .transformations(BlurTransformation(blur ?: ImageBlur.Placeholder))
                .build()
        }
        rememberAsyncImagePainter(thumbnailRequest, imageLoader)
    } else {
        remember(resolver) { PlaceholderPainter(resolver) }
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        imageLoader = imageLoader,
        modifier = modifier.styleResolver(resolver),
        placeholder = placeholder,
        error = placeholder,
        contentScale = contentScale,
    )
}

@Composable
internal fun rememberImageLoader(): ImageLoader {
    val context = LocalPlatformContext.current
    return LocalImageLoader.current ?: remember(context) { ImageLoader(context) }
}

private class PlaceholderPainter(
    private val resolver: StyleResolver,
) : Painter() {
    override val intrinsicSize: Size get() = Size.Unspecified

    override fun DrawScope.onDraw() {
        drawRect(resolver.resolve { PlaceholderColor.value })
    }
}

fun interface NetworkImageStyle : CustomStyle<NetworkImageStyleScope> {
    companion object : NetworkImageStyle {
        override fun NetworkImageStyleScope.applyStyle() {}

        val Default = NetworkImageStyle {
            placeholderColor(theme.colors.surfaceContainerHighest)
        }
    }
}

interface NetworkImageStyleScope : StyleScope {
    fun placeholderColor(value: Color) = PlaceholderColor.provide(value)
}

private class NetworkImageStyleScopeImpl(
    style: StyleScope,
) : StyleScope by style,
    NetworkImageStyleScope

private val PlaceholderColor = stylePropertyOf("NetworkImage.PlaceholderColor", ::lerp) { Color.Unspecified }
private const val FADE_IN_MILLIS = 200
