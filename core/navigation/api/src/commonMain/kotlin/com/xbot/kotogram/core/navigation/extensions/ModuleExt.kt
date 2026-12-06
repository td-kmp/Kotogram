package com.xbot.kotogram.core.navigation.extensions

import androidx.compose.runtime.Composable
import org.koin.compose.navigation3.EntryProviderInstaller
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.core.scope.Scope

// Adapted from Koin's org.koin.dsl.navigation3.navigation, which has no content key: keys of one class can share an entry.
@OptIn(KoinExperimentalAPI::class)
inline fun <reified T : Any> Module.navigation(
    noinline contentKey: (T) -> Any,
    metadata: Map<String, Any> = emptyMap(),
    noinline definition: @Composable Scope.(T) -> Unit,
) {
    single<EntryProviderInstaller>(named<T>()) {
        val scope = this
        {
            entry<T>(clazzContentKey = contentKey, metadata = metadata) { key -> definition(scope, key) }
        }
    }
}
