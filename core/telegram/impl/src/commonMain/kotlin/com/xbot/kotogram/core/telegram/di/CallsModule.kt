package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.calls.CallListRepository
import com.xbot.kotogram.core.telegram.calls.CallRepository
import com.xbot.kotogram.core.telegram.calls.DefaultCallListRepository
import com.xbot.kotogram.core.telegram.calls.DefaultCallRepository
import com.xbot.kotogram.core.telegram.calls.DefaultGroupCallRepository
import com.xbot.kotogram.core.telegram.calls.GroupCallRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val callsModule = module {
    scope(AccountScope) {
        scopedOf(::DefaultCallRepository) {
            bind<CallRepository>()
            bind<ManagedOperation>()
        }
        scopedOf(::DefaultCallListRepository) { bind<CallListRepository>() }
        scopedOf(::DefaultGroupCallRepository) {
            bind<GroupCallRepository>()
            bind<ManagedOperation>()
        }
    }
}
