@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.stylePropertyOf
import androidx.compose.foundation.style.styleResolver
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.extensions.glyphBounds
import com.xbot.kotogram.core.designsystem.extensions.isDark
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.designsystem.style.rememberStyleResolver
import com.xbot.kotogram.core.designsystem.style.theme
import com.xbot.kotogram.core.designsystem.theme.platformRoundedFontFamily
import kotlin.math.floor

enum class AvatarShape { Circle, RoundedRect }

enum class AvatarIcon { SavedMessages, Replies, MyNotes, HiddenAuthor, Archive, HiddenArchive, Deleted }

@Composable
fun Avatar(
    photo: Any?,
    letters: String,
    colorIndex: Int,
    modifier: Modifier = Modifier,
    thumbnail: Any? = null,
    shape: AvatarShape = AvatarShape.Circle,
    contentDescription: String? = null,
    blur: ImageBlur? = null,
    style: AvatarStyle = AvatarStyle,
) {
    if (photo != null || thumbnail != null) {
        NetworkImage(
            model = photo,
            contentDescription = contentDescription,
            thumbnail = thumbnail,
            blur = blur,
            modifier = modifier.clip(shape.toShape()),
        )
        return
    }
    val resolver = rememberStyleResolver(AvatarStyle.Default, style, ::AvatarStyleScopeImpl)
    val measurer = rememberTextMeasurer()
    val blurred = blur != null
    Box(
        modifier = modifier
            .clip(shape.toShape())
            .styleResolver(resolver)
            .drawWithCache {
                val gradients = resolver.resolve { Gradients.value }
                val gradient = Brush.linearGradient(
                    colors = gradients[colorIndex.mod(gradients.size)].toList(),
                    start = Offset.Zero,
                    end = Offset(0f, size.height),
                )
                if (letters.isEmpty() || blurred || size.minDimension < 1f) {
                    return@drawWithCache onDrawBehind { drawRect(gradient) }
                }
                val text = measurer.measure(
                    text = letters,
                    style = resolver.resolve {
                        LettersTextStyle.value
                    }.copy(fontSize = (size.width * LETTERS_SCALE).toSp()),
                )
                val ink = text.glyphBounds()
                // Hack: as Telegram for iOS's AvatarNode, a lone B moves a point right to look centred.
                val nudge = if (letters == "B") 1.dp.toPx() else 0f
                val baseline = size.height - floor(ink.bottom + (size.height - ink.height) / 2)
                val topLeft = Offset(
                    floor((size.width - ink.width) / 2 - ink.left) + nudge,
                    baseline - text.firstBaseline,
                )
                onDrawBehind {
                    drawRect(gradient)
                    drawText(text, topLeft = topLeft)
                }
            },
    )
}

@Composable
fun Avatar(
    icon: AvatarIcon,
    modifier: Modifier = Modifier,
    shape: AvatarShape = AvatarShape.Circle,
    contentDescription: String? = null,
    blur: ImageBlur? = null,
    style: AvatarStyle = AvatarStyle,
) {
    val resolver = rememberStyleResolver(AvatarStyle.Default, style, ::AvatarStyleScopeImpl)
    val painter = rememberVectorPainter(icon.vector())
    val blurred = blur != null
    Box(
        modifier = modifier
            .clip(shape.toShape())
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
            .styleResolver(resolver)
            .drawWithCache {
                val colors = resolver.resolve {
                    when (icon) {
                        Deleted -> GrayGradient.value
                        HiddenArchive -> HiddenArchiveGradient.value
                        else -> IconGradient.value
                    }
                }
                val tint = resolver.resolve {
                    if (icon ==
                        HiddenArchive
                    ) HiddenArchiveIconColor.value else IconColor.value
                }
                val gradient = Brush.linearGradient(colors.toList(), Offset.Zero, Offset(0f, size.height))
                val factor = size.width / IconAvatarSide.toPx()
                val iconSize = painter.intrinsicSize * factor
                val topLeft =
                    Offset(floor((size.width - iconSize.width) / 2), floor((size.height - iconSize.height) / 2))
                val filter = ColorFilter.tint(tint)
                onDrawBehind {
                    drawRect(gradient)
                    if (!blurred) {
                        translate(topLeft.x, topLeft.y) {
                            with(painter) { draw(iconSize, colorFilter = filter) }
                        }
                    }
                }
            },
    )
}

private fun AvatarIcon.vector(): ImageVector = when (this) {
    SavedMessages -> KotogramIcons.AvatarSavedMessages
    Replies -> KotogramIcons.AvatarReplies
    MyNotes -> KotogramIcons.AvatarMyNotes
    HiddenAuthor -> KotogramIcons.AvatarAnonymous
    Archive, HiddenArchive -> KotogramIcons.AvatarArchive
    Deleted -> KotogramIcons.AvatarDeleted
}

internal fun AvatarShape.toShape(): Shape = when (this) {
    Circle -> CircleShape
    RoundedRect -> ForumShape
}

fun interface AvatarStyle : CustomStyle<AvatarStyleScope> {
    companion object : AvatarStyle {
        override fun AvatarStyleScope.applyStyle() {}

        @Suppress("MagicNumber")
        val Default = AvatarStyle {
            gradients(
                [
                    Color(0xFFFF885E) to Color(0xFFFF516A),
                    Color(0xFFFFCD6A) to Color(0xFFFFA85C),
                    Color(0xFF82B1FF) to Color(0xFF665FFF),
                    Color(0xFFA0DE7E) to Color(0xFF54CB68),
                    Color(0xFF00FCFD) to Color(0xFF4ACCCD),
                    Color(0xFF72D5FD) to Color(0xFF2A9EF1),
                    Color(0xFFE0A2F3) to Color(0xFFD669ED),
                ],
            )
            iconGradient(Color(0xFF72D5FD) to Color(0xFF2A9EF1))
            iconColor(Color.White)
            if (theme.colors.surface.isDark()) {
                grayGradient(Color.White.copy(alpha = 0.18f) to Color.White.copy(alpha = 0.22f))
                hiddenArchiveGradient(Color(0xFF666666) to Color(0xFF666666))
                hiddenArchiveIconColor(Color.Black)
            } else {
                grayGradient(Color(0xFFCDCDCD) to Color(0xFFB1B1B1))
                hiddenArchiveGradient(Color(0xFFDEDEE5) to Color(0xFFC5C6CC))
                hiddenArchiveIconColor(Color.White)
            }
            val rounded = platformRoundedFontFamily
            lettersTextStyle(
                TextStyle(
                    color = Color.White,
                    fontFamily = rounded ?: theme.typography.bodyLarge.fontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (rounded != null) RoundedLettersTracking else TextUnit.Unspecified,
                ),
            )
        }
    }
}

interface AvatarStyleScope : StyleScope {
    fun gradients(value: List<Pair<Color, Color>>) = Gradients.provide(value)

    fun iconGradient(value: Pair<Color, Color>) = IconGradient.provide(value)

    fun iconColor(value: Color) = IconColor.provide(value)

    fun grayGradient(value: Pair<Color, Color>) = GrayGradient.provide(value)

    fun hiddenArchiveGradient(value: Pair<Color, Color>) = HiddenArchiveGradient.provide(value)

    fun hiddenArchiveIconColor(value: Color) = HiddenArchiveIconColor.provide(value)

    fun lettersTextStyle(value: TextStyle) = LettersTextStyle.provide(value)
}

private class AvatarStyleScopeImpl(
    style: StyleScope,
) : StyleScope by style,
    AvatarStyleScope

private val Gradients = stylePropertyOf<List<Pair<Color, Color>>>("Avatar.Gradients") {
    [
        Color.Unspecified to
            Color.Unspecified,
    ]
}
private val IconGradient = stylePropertyOf("Avatar.IconGradient") { Color.Unspecified to Color.Unspecified }
private val IconColor = stylePropertyOf("Avatar.IconColor", ::lerp) { Color.Unspecified }
private val GrayGradient = stylePropertyOf("Avatar.GrayGradient") { Color.Unspecified to Color.Unspecified }
private val HiddenArchiveGradient = stylePropertyOf("Avatar.HiddenArchiveGradient") {
    Color.Unspecified to
        Color.Unspecified
}
private val HiddenArchiveIconColor = stylePropertyOf("Avatar.HiddenArchiveIconColor", ::lerp) { Color.Unspecified }
private val LettersTextStyle = stylePropertyOf("Avatar.LettersTextStyle") { TextStyle.Default }

private const val LETTERS_SCALE = 26f / 60f
private val IconAvatarSide = 60.dp
private val ForumShape = RoundedCornerShape(percent = 25)

// Workaround: Skia tracks SF Pro Rounded as at 12 pt, CoreText by size (28 of 92 units at 26 pt).
private val RoundedLettersTracking = (-64f / 2048).em
