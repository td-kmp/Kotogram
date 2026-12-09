package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountDirectories
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.resources.DefaultFileRepository
import com.xbot.kotogram.core.telegram.resources.FileRepository
import com.xbot.kotogram.core.telegram.resources.GeneratedFiles
import com.xbot.kotogram.core.telegram.resources.InputFiles
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope

@ContributesTo(AccountScope::class)
@BindingContainer
object ResourcesBindings {
    @Provides
    @SingleIn(AccountScope::class)
    fun inputFiles(generated: GeneratedFiles): InputFiles = platformInputFiles(generated)

    @Provides
    @SingleIn(AccountScope::class)
    fun fileRepository(
        files: DefaultFileRepository,
        accountId: AccountRecordId,
        directories: AccountDirectories,
        client: AccountClient,
        @ForScope(AccountScope::class) scope: CoroutineScope,
    ): FileRepository = platformFileRepository(files, accountId, directories, client, scope)
}
