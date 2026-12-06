package com.xbot.kotogram.shared.webproxy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier

@Composable
fun WebProxyCarriers(
    host: DesktopWebProxyCarrierHost,
    modifier: Modifier = Modifier,
) {
    val pages by host.pages.collectAsState()
    for (page in pages) {
        key(page) { page.Content(modifier) }
    }
}
