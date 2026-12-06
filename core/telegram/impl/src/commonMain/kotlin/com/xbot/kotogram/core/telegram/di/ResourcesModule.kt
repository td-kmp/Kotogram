package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.resources.DefaultDownloadsRepository
import com.xbot.kotogram.core.telegram.resources.DefaultFileRepository
import com.xbot.kotogram.core.telegram.resources.DownloadsRepository
import com.xbot.kotogram.core.telegram.resources.FileDownloads
import com.xbot.kotogram.core.telegram.resources.FileRepository
import com.xbot.kotogram.core.telegram.resources.GeneratedFiles
import com.xbot.kotogram.core.telegram.resources.InputFiles
import com.xbot.kotogram.core.telegram.stickers.CustomEmojiRepository
import com.xbot.kotogram.core.telegram.stickers.DefaultCustomEmojiRepository
import com.xbot.kotogram.core.telegram.stickers.DefaultStickersRepository
import com.xbot.kotogram.core.telegram.stickers.StickersRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val resourcesModule = module {
    scope(AccountScope) {
        scopedOf(::FileDownloads) { bind<ManagedOperation>() }
        scopedOf(::GeneratedFiles) { bind<ManagedOperation>() }
        scoped<InputFiles> { platformInputFiles() }
        scopedOf(::DefaultFileRepository)
        scoped<FileRepository> { platformFileRepository(get()) }
        scopedOf(::DefaultDownloadsRepository) { bind<DownloadsRepository>() }
        scopedOf(::DefaultCustomEmojiRepository) { bind<CustomEmojiRepository>() }
        scopedOf(::DefaultStickersRepository) { bind<StickersRepository>() }
    }
}
