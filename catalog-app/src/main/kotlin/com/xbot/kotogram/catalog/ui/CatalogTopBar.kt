package com.xbot.kotogram.catalog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.Switch
import com.xbot.kotogram.core.designsystem.component.Text
import com.xbot.kotogram.core.designsystem.component.TopAppBar
import com.xbot.kotogram.core.designsystem.component.TopAppBarItem
import com.xbot.kotogram.core.designsystem.component.TopAppBarStyle
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons

@Composable
fun CatalogTopBar(
    title: String,
    onBack: (() -> Unit)?,
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    laptop: Boolean,
    onLaptopChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        title = {
            // Hack: the catalog's switches are no bar items, so they end a title that fills the row.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KotogramTheme.spacing.large),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                LabeledSwitch(label = "Mobile", checked = !laptop, onCheckedChange = { onLaptopChange(!it) })
                LabeledSwitch(label = "Dark theme", checked = darkTheme, onCheckedChange = onDarkThemeChange)
            }
        },
        modifier = modifier.fillMaxWidth(),
        navigationIcon = onBack?.let { TopAppBarItem("Back", KotogramIcons.Back, onClick = it) },
        style = CatalogTopBarStyle,
    )
}

@Composable
private fun LabeledSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(KotogramTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = KotogramTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private val CatalogTopBarStyle = TopAppBarStyle {
    centeredTitle(false)
    containerColor(theme.colors.surfaceDim)
    horizontalPadding(theme.spacing.large)
}
