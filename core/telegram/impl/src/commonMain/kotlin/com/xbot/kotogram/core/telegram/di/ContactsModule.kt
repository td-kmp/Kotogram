package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.contacts.ContactsRepository
import com.xbot.kotogram.core.telegram.contacts.DefaultContactsRepository
import com.xbot.kotogram.core.telegram.contacts.ManagedContacts
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val contactsModule = module {
    scope(AccountScope) {
        scopedOf(::ManagedContacts) { bind<ManagedOperation>() }
        scopedOf(::DefaultContactsRepository) { bind<ContactsRepository>() }
    }
}
