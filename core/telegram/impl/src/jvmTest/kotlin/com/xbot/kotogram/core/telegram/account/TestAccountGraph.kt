package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.auth.UnauthorizedAuthRepository
import com.xbot.kotogram.core.telegram.calls.CallListRepository
import com.xbot.kotogram.core.telegram.calls.CallRepository
import com.xbot.kotogram.core.telegram.calls.GroupCallRepository
import com.xbot.kotogram.core.telegram.contacts.ContactsRepository
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.localization.CountryRepository
import com.xbot.kotogram.core.telegram.localization.SuggestedLanguagePack
import com.xbot.kotogram.core.telegram.localization.SuggestedLocalizationRepository
import com.xbot.kotogram.core.telegram.messages.AiComposeRepository
import com.xbot.kotogram.core.telegram.messages.AppSecureStorage
import com.xbot.kotogram.core.telegram.messages.BotStorageRepository
import com.xbot.kotogram.core.telegram.messages.ChatListRepository
import com.xbot.kotogram.core.telegram.messages.ChatSearchRepository
import com.xbot.kotogram.core.telegram.messages.HistoryImportRepository
import com.xbot.kotogram.core.telegram.messages.InlineBotRepository
import com.xbot.kotogram.core.telegram.messages.LiveLocationRepository
import com.xbot.kotogram.core.telegram.messages.MessageHistoryRepository
import com.xbot.kotogram.core.telegram.messages.MessagesRepository
import com.xbot.kotogram.core.telegram.messages.PollRepository
import com.xbot.kotogram.core.telegram.messages.ReactionRepository
import com.xbot.kotogram.core.telegram.messages.ScheduledMessageRepository
import com.xbot.kotogram.core.telegram.messages.SponsoredMessageRepository
import com.xbot.kotogram.core.telegram.messages.StoryInteractionRepository
import com.xbot.kotogram.core.telegram.messages.StoryListRepository
import com.xbot.kotogram.core.telegram.messages.StoryRepository
import com.xbot.kotogram.core.telegram.messages.TranscriptionRepository
import com.xbot.kotogram.core.telegram.messages.WebAppRepository
import com.xbot.kotogram.core.telegram.network.NetworkRepository
import com.xbot.kotogram.core.telegram.notices.NoticesRepository
import com.xbot.kotogram.core.telegram.notifications.NotificationRepository
import com.xbot.kotogram.core.telegram.payments.AffiliateProgramRepository
import com.xbot.kotogram.core.telegram.payments.PremiumRepository
import com.xbot.kotogram.core.telegram.payments.StarGiftAuctionRepository
import com.xbot.kotogram.core.telegram.payments.StarGiftCollectionRepository
import com.xbot.kotogram.core.telegram.payments.StarGiftRepository
import com.xbot.kotogram.core.telegram.payments.StarsRepository
import com.xbot.kotogram.core.telegram.peers.BotInfoRepository
import com.xbot.kotogram.core.telegram.peers.ChatFolderRepository
import com.xbot.kotogram.core.telegram.peers.ChatMemberRepository
import com.xbot.kotogram.core.telegram.peers.ChatSettingsRepository
import com.xbot.kotogram.core.telegram.peers.InviteLinkRepository
import com.xbot.kotogram.core.telegram.peers.NotificationSettingsRepository
import com.xbot.kotogram.core.telegram.peers.PeerRepository
import com.xbot.kotogram.core.telegram.peers.SecretChatRepository
import com.xbot.kotogram.core.telegram.privacy.ActiveSessionsRepository
import com.xbot.kotogram.core.telegram.privacy.BlockedPeersRepository
import com.xbot.kotogram.core.telegram.privacy.PrivacyRepository
import com.xbot.kotogram.core.telegram.privacy.WebSessionsRepository
import com.xbot.kotogram.core.telegram.resolve.ResolveRepository
import com.xbot.kotogram.core.telegram.resources.DownloadsRepository
import com.xbot.kotogram.core.telegram.resources.FileRepository
import com.xbot.kotogram.core.telegram.resources.GeneratedFiles
import com.xbot.kotogram.core.telegram.secureid.SecureIdRepository
import com.xbot.kotogram.core.telegram.stickers.StickersRepository
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.themes.ThemesRepository
import com.xbot.kotogram.core.telegram.wallet.TonConnectRepository
import com.xbot.kotogram.core.telegram.wallet.WalletRepository
import dev.zacsweers.metro.ContributesTo

@ContributesTo(AccountScope::class)
internal interface TestAccountGraph {
    val suggestedLanguagePack: SuggestedLanguagePack
    val accountDataRepository: AccountDataRepository
    val accountStore: AccountStore
    val activeSessionsRepository: ActiveSessionsRepository
    val affiliateProgramRepository: AffiliateProgramRepository
    val aiComposeRepository: AiComposeRepository
    val appSecureStorage: AppSecureStorage
    val blockedPeersRepository: BlockedPeersRepository
    val botInfoRepository: BotInfoRepository
    val botStorageRepository: BotStorageRepository
    val callListRepository: CallListRepository
    val callRepository: CallRepository
    val chatFolderRepository: ChatFolderRepository
    val chatListRepository: ChatListRepository
    val chatMemberRepository: ChatMemberRepository
    val chatSearchRepository: ChatSearchRepository
    val chatSettingsRepository: ChatSettingsRepository
    val contactsRepository: ContactsRepository
    val countryRepository: CountryRepository
    val downloadsRepository: DownloadsRepository
    val fileRepository: FileRepository
    val generatedFiles: GeneratedFiles
    val groupCallRepository: GroupCallRepository
    val historyImportRepository: HistoryImportRepository
    val inlineBotRepository: InlineBotRepository
    val inviteLinkRepository: InviteLinkRepository
    val liveLocationRepository: LiveLocationRepository
    val messageHistoryRepository: MessageHistoryRepository
    val messagesRepository: MessagesRepository
    val networkRepository: NetworkRepository
    val noticesRepository: NoticesRepository
    val notificationRepository: NotificationRepository
    val notificationSettingsRepository: NotificationSettingsRepository
    val peerRepository: PeerRepository
    val pollRepository: PollRepository
    val premiumRepository: PremiumRepository
    val privacyRepository: PrivacyRepository
    val reactionRepository: ReactionRepository
    val resolveRepository: ResolveRepository
    val scheduledMessageRepository: ScheduledMessageRepository
    val secretChatRepository: SecretChatRepository
    val secureIdRepository: SecureIdRepository
    val sponsoredMessageRepository: SponsoredMessageRepository
    val starGiftAuctionRepository: StarGiftAuctionRepository
    val starGiftCollectionRepository: StarGiftCollectionRepository
    val starGiftRepository: StarGiftRepository
    val starsRepository: StarsRepository
    val stickersRepository: StickersRepository
    val storyInteractionRepository: StoryInteractionRepository
    val storyListRepository: StoryListRepository
    val storyRepository: StoryRepository
    val suggestedLocalizationRepository: SuggestedLocalizationRepository
    val themesRepository: ThemesRepository
    val tonConnectRepository: TonConnectRepository
    val transcriptionRepository: TranscriptionRepository
    val unauthorizedAuthRepository: UnauthorizedAuthRepository
    val walletRepository: WalletRepository
    val webAppRepository: WebAppRepository
    val webSessionsRepository: WebSessionsRepository
}

// Workaround: Metro's asContribution takes only a root graph, and the account graph is an extension.
internal val Account.test: TestAccountGraph
    get() = graph as TestAccountGraph

internal val UnauthorizedAccount.test: TestAccountGraph
    get() = graph as TestAccountGraph
