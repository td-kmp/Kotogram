@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.styleResolver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

// Adapted from Material 3's Icon, tinted with the colour of the nearest styled ancestor (M3's StyleLocals, aosp/4348773, in review).
@Composable
fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    Icon(rememberVectorPainter(imageVector), contentDescription, modifier, tint)
}

@Composable
fun Icon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    val resolver = rememberContentResolver()
    TintedIcon(painter, contentDescription, rememberContentColor(resolver, tint), modifier.styleResolver(resolver))
}

@Composable
internal fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: ColorProducer,
    modifier: Modifier = Modifier,
) {
    TintedIcon(rememberVectorPainter(imageVector), contentDescription, tint, modifier)
}

@Composable
private fun TintedIcon(
    painter: Painter,
    contentDescription: String?,
    tint: ColorProducer,
    modifier: Modifier = Modifier,
) {
    val tinted = remember(painter, tint) { TintedPainter(painter, tint) }
    val semantics = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            role = Role.Image
        }
    } else {
        Modifier
    }
    Box(
        modifier
            .then(if (painter.intrinsicSize.isUnknown()) Modifier.size(DefaultIconSize) else Modifier)
            .paint(tinted, contentScale = ContentScale.Fit)
            .then(semantics),
    )
}

private class TintedPainter(
    private val painter: Painter,
    private val color: ColorProducer,
) : Painter() {
    private var filterColor = Color.Unspecified
    private var filter: ColorFilter? = null

    override val intrinsicSize: Size get() = painter.intrinsicSize

    override fun DrawScope.onDraw() {
        val tint = color()
        if (tint != filterColor) {
            filterColor = tint
            filter = if (tint.isSpecified) ColorFilter.tint(tint) else null
        }
        with(painter) { draw(size, colorFilter = filter) }
    }
}

private fun Size.isUnknown(): Boolean = this == Size.Unspecified || (width.isInfinite() && height.isInfinite())

private val DefaultIconSize = 24.dp
