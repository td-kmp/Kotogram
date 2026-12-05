@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.StyleResolver
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.contentColor
import androidx.compose.foundation.style.size
import androidx.compose.foundation.style.stylePropertyOf
import androidx.compose.foundation.style.styleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.PreviewKotogram
import com.xbot.kotogram.core.designsystem.style.rememberStyleResolver
import com.xbot.kotogram.core.designsystem.style.theme
import com.xbot.kotogram.core.resources.Res
import io.github.alexzhirkevich.compottie.Compottie
import io.github.alexzhirkevich.compottie.DotLottie
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.compottie.rememberLottieComposition
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import io.github.alexzhirkevich.qrose.options.QrBrush
import io.github.alexzhirkevich.qrose.options.QrLogoPadding
import io.github.alexzhirkevich.qrose.options.solid
import io.github.alexzhirkevich.qrose.rememberQrCodePainter
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

@Composable
fun QrCode(
    data: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    style: QrCodeStyle = QrCodeStyle,
) {
    val resolver = rememberStyleResolver(QrCodeStyle.Default, style, ::QrCodeStyleScopeImpl)
    val revealed = rememberRevealedData(data)
    Box(modifier.styleable(resolver)) {
        AnimatedContent(
            targetState = revealed,
            transitionSpec = { fadeIn(RevealSpec) togetherWith ExitTransition.KeepUntilTransitionsFinished },
            contentKey = { it != null },
            label = "QrCode",
        ) { shown ->
            if (shown == null) {
                QrPlaceholder(resolver, Modifier.fillMaxSize())
            } else {
                AnimatedContent(
                    targetState = shown,
                    transitionSpec = { fadeIn(RefreshSpec) togetherWith ExitTransition.KeepUntilTransitionsFinished },
                    label = "QrCodeRefresh",
                ) { code ->
                    QrImage(code, contentDescription, resolver, Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun rememberRevealedData(data: String?): String? {
    var shown by remember { mutableStateOf<String?>(null) }
    var placeholderSince by remember { mutableStateOf(TimeSource.Monotonic.markNow()) }
    LaunchedEffect(data) {
        when {
            data == null -> {
                if (shown != null) placeholderSince = TimeSource.Monotonic.markNow()
                shown = null
            }

            shown == null -> {
                val wait = PLACEHOLDER_MILLIS.milliseconds - placeholderSince.elapsedNow()
                delay(maxOf(MIN_WAIT_MILLIS.milliseconds, wait))
                shown = data
            }

            else -> shown = data
        }
    }
    return shown
}

@Composable
private fun QrPlaceholder(
    resolver: StyleResolver,
    modifier: Modifier = Modifier,
) {
    val composition by rememberLottieComposition {
        LottieCompositionSpec.DotLottie(Res.readBytes(PLACEHOLDER_PATH))
    }
    val painter = rememberLottiePainter(composition = composition, iterations = Compottie.IterateForever)
    Spacer(
        modifier
            .drawBehind { drawRect(resolver.resolve { ContainerColor.value }) }
            .layoutOnQrGrid(PLACEHOLDER_MODULES, GridInset)
            .drawTinted(painter, resolver),
    )
}

@Composable
private fun QrImage(
    data: String,
    contentDescription: String?,
    resolver: StyleResolver,
    modifier: Modifier = Modifier,
) {
    val spec = remember(data) { qrCodeSpec(data, PLACEHOLDER_MODULES) }
    val cutout = remember { EmptyPainter() }
    val painter = rememberQrCodePainter(data, spec) {
        errorCorrectionLevel = spec.level
        shapes {
            darkPixel = TelegramPixelShape
            frame = TelegramFrameShape
            ball = TelegramBallShape
        }
        colors {
            dark = QrBrush.solid(Color.Black)
        }
        logo {
            painter = cutout
            size = spec.cutoutShare
            padding = QrLogoPadding.Natural(0f)
        }
    }
    Spacer(
        modifier
            .then(
                if (contentDescription == null) {
                    Modifier
                } else {
                    Modifier.semantics {
                        this.contentDescription = contentDescription
                        role = Role.Image
                    }
                },
            )
            .drawBehind { drawRect(resolver.resolve { ContainerColor.value }) }
            .layoutOnQrGrid(spec.modules, GridInset)
            .drawTinted(painter, resolver),
    )
}

private fun Modifier.drawTinted(
    painter: Painter,
    resolver: StyleResolver,
): Modifier = drawBehind {
    with(painter) { draw(size, colorFilter = ColorFilter.tint(resolver.resolve { contentColor })) }
}

private class EmptyPainter : Painter() {
    override val intrinsicSize: Size = Size(1f, 1f)

    override fun DrawScope.onDraw() = Unit
}

private const val PLACEHOLDER_PATH = "files/qr_placeholder.lottie"
private const val PLACEHOLDER_MODULES = 37
private const val PLACEHOLDER_MILLIS = 3_000L
private const val MIN_WAIT_MILLIS = 1_000L

@PreviewKotogram
@Composable
private fun QrCodePreview() {
    QrCode(
        data = "tg://login?token=AQFJjO1qHocdoolqLtckd6dPS98k1HhnVDFilU_N_v6psw",
        contentDescription = null,
    )
}

fun interface QrCodeStyle : CustomStyle<QrCodeStyleScope> {
    companion object : QrCodeStyle {
        override fun QrCodeStyleScope.applyStyle() {}

        val Default = QrCodeStyle {
            size(210.dp)
            shape(theme.shapes.medium)
            clip()
            containerColor(Color.White)
            contentColor(Color.Black)
        }
    }
}

interface QrCodeStyleScope : StyleScope {
    fun containerColor(value: Color) {
        background(value)
        ContainerColor.provide(value)
    }
}

private class QrCodeStyleScopeImpl(
    style: StyleScope,
) : StyleScope by style,
    QrCodeStyleScope

private val ContainerColor = stylePropertyOf("QrCode.ContainerColor", ::lerp) { Color.Unspecified }
private val GridInset = 12.dp
private val RevealSpec = tween<Float>(1_200, easing = FastOutSlowInEasing)
private val RefreshSpec = tween<Float>(200, easing = LinearEasing)
