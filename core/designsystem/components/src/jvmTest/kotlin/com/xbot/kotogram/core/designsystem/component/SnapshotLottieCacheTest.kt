package com.xbot.kotogram.core.designsystem.component

import androidx.compose.runtime.remember
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.alexzhirkevich.compottie.LottieComposition
import io.github.alexzhirkevich.compottie.LottieCompositionResult
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.compottie.rememberLottieComposition
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

@OptIn(ExperimentalTestApi::class)
class SnapshotLottieCacheTest {
    @Test
    fun aCompositionWaitsForAnAnimationParsedWhileItRuns() = runComposeUiTest {
        val cache = SnapshotLottieCache(LIMIT)
        lateinit var result: LottieCompositionResult
        setContent {
            remember { thread { runBlocking { cache.getOrPut(Animation.key) { parse() } } }.join() }
            result = rememberLottieComposition(Animation, cache)
            rememberLottiePainter(result.value)
        }
        waitUntil { result.isSuccess }
    }

    @Test
    fun aCompositionGetsAnAnimationParsedBeforeItAtOnce() = runComposeUiTest {
        val cache = SnapshotLottieCache(LIMIT)
        val parsed = runBlocking { cache.getOrPut(Animation.key) { parse() } }
        val seen = mutableListOf<LottieComposition?>()
        setContent {
            val result = rememberLottieComposition(Animation, cache)
            seen += result.value
            rememberLottiePainter(result.value)
        }
        assertSame(parsed, seen.first())
    }

    @Test
    fun keepsTheLastAnimations() = runTest {
        val cache = SnapshotLottieCache(LIMIT)
        repeat(LIMIT + 1) { cache.getOrPut(it) { parse() } }
        assertNull(cache.get(0))
        assertNotNull(cache.get(LIMIT))
    }
}

private val Animation = object : LottieCompositionSpec {
    override val key = "animation"

    override suspend fun load() = parse()
}

private fun parse() = LottieComposition.parse("""{"fr":30,"w":10,"h":10,"ip":0,"op":30}""")

private const val LIMIT = 10
