package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.payments.AffiliateProgramRepository
import com.xbot.kotogram.core.telegram.payments.DefaultAffiliateProgramRepository
import com.xbot.kotogram.core.telegram.payments.DefaultOnRampRepository
import com.xbot.kotogram.core.telegram.payments.DefaultPaymentRepository
import com.xbot.kotogram.core.telegram.payments.DefaultPremiumRepository
import com.xbot.kotogram.core.telegram.payments.DefaultStarGiftAuctionRepository
import com.xbot.kotogram.core.telegram.payments.DefaultStarGiftCollectionRepository
import com.xbot.kotogram.core.telegram.payments.DefaultStarGiftOfferRepository
import com.xbot.kotogram.core.telegram.payments.DefaultStarGiftRepository
import com.xbot.kotogram.core.telegram.payments.DefaultStarsRepository
import com.xbot.kotogram.core.telegram.payments.OnRampRepository
import com.xbot.kotogram.core.telegram.payments.PaymentRepository
import com.xbot.kotogram.core.telegram.payments.PremiumRepository
import com.xbot.kotogram.core.telegram.payments.StarGiftAuctionRepository
import com.xbot.kotogram.core.telegram.payments.StarGiftCollectionRepository
import com.xbot.kotogram.core.telegram.payments.StarGiftOfferRepository
import com.xbot.kotogram.core.telegram.payments.StarGiftRepository
import com.xbot.kotogram.core.telegram.payments.StarsRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val paymentsModule = module {
    scope(AccountScope) {
        scopedOf(::DefaultOnRampRepository) { bind<OnRampRepository>() }
        scopedOf(::DefaultPremiumRepository) {
            bind<PremiumRepository>()
            bind<ManagedOperation>()
        }
        scopedOf(::DefaultAffiliateProgramRepository) { bind<AffiliateProgramRepository>() }
        scopedOf(::DefaultStarsRepository) { bind<StarsRepository>() }
        scopedOf(::DefaultStarGiftRepository) { bind<StarGiftRepository>() }
        scopedOf(::DefaultStarGiftCollectionRepository) { bind<StarGiftCollectionRepository>() }
        scopedOf(::DefaultStarGiftAuctionRepository) { bind<StarGiftAuctionRepository>() }
        scopedOf(::DefaultStarGiftOfferRepository) { bind<StarGiftOfferRepository>() }
        scopedOf(::DefaultPaymentRepository) { bind<PaymentRepository>() }
    }
}
