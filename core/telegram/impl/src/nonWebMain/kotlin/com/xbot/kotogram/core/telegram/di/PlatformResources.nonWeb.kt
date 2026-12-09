package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountDirectories
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.resources.DefaultFileRepository
import com.xbot.kotogram.core.telegram.resources.FileRepository
import com.xbot.kotogram.core.telegram.store.AccountClient
import kotlinx.coroutines.CoroutineScope

internal actual fun platformFileRepository(
    files: DefaultFileRepository,
    accountId: AccountRecordId,
    directories: AccountDirectories,
    client: AccountClient,
    scope: CoroutineScope,
): FileRepository = files
