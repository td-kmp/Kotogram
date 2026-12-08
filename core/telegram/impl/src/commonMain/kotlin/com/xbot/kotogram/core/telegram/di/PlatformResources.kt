package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountDirectories
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.resources.DefaultFileRepository
import com.xbot.kotogram.core.telegram.resources.FileRepository
import com.xbot.kotogram.core.telegram.resources.GeneratedFiles
import com.xbot.kotogram.core.telegram.resources.InputFiles
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope

internal expect fun platformFileRepository(
    files: DefaultFileRepository,
    accountId: AccountRecordId,
    directories: AccountDirectories,
    client: TdClient,
    scope: CoroutineScope,
): FileRepository

internal expect fun platformInputFiles(generated: GeneratedFiles): InputFiles
