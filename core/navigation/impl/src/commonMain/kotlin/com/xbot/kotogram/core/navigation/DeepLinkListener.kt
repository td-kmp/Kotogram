package com.xbot.kotogram.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher

// Adapted from AnilibriaRefresh's DeepLinkListener: the best match among the features' matchers is navigated to, and a link none of them knows is dropped.
@Composable
fun DeepLinkListener(
    matchers: List<DeepLinkMatcher<NavKey, *>>,
    onDeepLink: (NavKey) -> Unit,
) {
    val currentMatchers by rememberUpdatedState(matchers)
    val currentOnDeepLink by rememberUpdatedState(onDeepLink)
    DisposableEffect(Unit) {
        ExternalUriHandler.listener = { request ->
            currentMatchers.mapNotNull { it.match(request) }.maxOrNull()?.let { currentOnDeepLink(it.key) }
        }
        onDispose { ExternalUriHandler.listener = null }
    }
}
