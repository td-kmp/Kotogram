package com.xbot.kotogram.core.telegram.account

import io.xbot.tdlib.TdLib
import io.xbot.tdlib.TdLogMessageHandler
import io.xbot.tdlib.api.AddProxy
import io.xbot.tdlib.api.AddedProxies
import io.xbot.tdlib.api.AddedProxy
import io.xbot.tdlib.api.Animations
import io.xbot.tdlib.api.AuthorizationState
import io.xbot.tdlib.api.AuthorizationStateClosed
import io.xbot.tdlib.api.AuthorizationStateClosing
import io.xbot.tdlib.api.AuthorizationStateLoggingOut
import io.xbot.tdlib.api.AuthorizationStateReady
import io.xbot.tdlib.api.AuthorizationStateWaitPhoneNumber
import io.xbot.tdlib.api.AuthorizationStateWaitTdlibParameters
import io.xbot.tdlib.api.CancelDownloadFile
import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.ChatListMain
import io.xbot.tdlib.api.Close
import io.xbot.tdlib.api.ConnectionState
import io.xbot.tdlib.api.Countries
import io.xbot.tdlib.api.CountryInfo
import io.xbot.tdlib.api.Data
import io.xbot.tdlib.api.Destroy
import io.xbot.tdlib.api.DeviceTokenFirebaseCloudMessaging
import io.xbot.tdlib.api.DisableProxy
import io.xbot.tdlib.api.DownloadFile
import io.xbot.tdlib.api.DownloadedFileCounts
import io.xbot.tdlib.api.Error
import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.FileDownloadedPrefixSize
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.ForumTopic
import io.xbot.tdlib.api.ForumTopics
import io.xbot.tdlib.api.FoundFileDownloads
import io.xbot.tdlib.api.GetChat
import io.xbot.tdlib.api.GetChatHistory
import io.xbot.tdlib.api.GetContacts
import io.xbot.tdlib.api.GetCountries
import io.xbot.tdlib.api.GetFavoriteStickers
import io.xbot.tdlib.api.GetFile
import io.xbot.tdlib.api.GetFileDownloadedPrefixSize
import io.xbot.tdlib.api.GetForumTopic
import io.xbot.tdlib.api.GetForumTopicHistory
import io.xbot.tdlib.api.GetForumTopics
import io.xbot.tdlib.api.GetInstalledStickerSets
import io.xbot.tdlib.api.GetLanguagePackInfo
import io.xbot.tdlib.api.GetLanguagePackStrings
import io.xbot.tdlib.api.GetLocalizationTargetInfo
import io.xbot.tdlib.api.GetPhoneNumberInfo
import io.xbot.tdlib.api.GetProxies
import io.xbot.tdlib.api.GetPushReceiverId
import io.xbot.tdlib.api.GetRecentStickers
import io.xbot.tdlib.api.GetSavedAnimations
import io.xbot.tdlib.api.GetUser
import io.xbot.tdlib.api.InputMessageText
import io.xbot.tdlib.api.LanguagePackInfo
import io.xbot.tdlib.api.LanguagePackString
import io.xbot.tdlib.api.LanguagePackStrings
import io.xbot.tdlib.api.LoadChats
import io.xbot.tdlib.api.LocalizationTargetInfo
import io.xbot.tdlib.api.LogOut
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.MessageSendingStatePending
import io.xbot.tdlib.api.MessageText
import io.xbot.tdlib.api.MessageTopic
import io.xbot.tdlib.api.MessageTopicForum
import io.xbot.tdlib.api.Messages
import io.xbot.tdlib.api.Ok
import io.xbot.tdlib.api.OptionValueBoolean
import io.xbot.tdlib.api.OptionValueInteger
import io.xbot.tdlib.api.OptionValueString
import io.xbot.tdlib.api.PhoneNumberInfo
import io.xbot.tdlib.api.PingProxy
import io.xbot.tdlib.api.PushReceiverId
import io.xbot.tdlib.api.ReadFilePart
import io.xbot.tdlib.api.RegisterDevice
import io.xbot.tdlib.api.RemoveProxy
import io.xbot.tdlib.api.SearchFileDownloads
import io.xbot.tdlib.api.Seconds
import io.xbot.tdlib.api.SendMessage
import io.xbot.tdlib.api.SetTdlibParameters
import io.xbot.tdlib.api.SetUserPrivacySettingRules
import io.xbot.tdlib.api.StickerSets
import io.xbot.tdlib.api.Stickers
import io.xbot.tdlib.api.TdFunction
import io.xbot.tdlib.api.TdJson
import io.xbot.tdlib.api.TdObject
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAuthorizationState
import io.xbot.tdlib.api.UpdateConnectionState
import io.xbot.tdlib.api.UpdateFile
import io.xbot.tdlib.api.UpdateOption
import io.xbot.tdlib.api.UpdateUserPrivacySettingRules
import io.xbot.tdlib.api.Users
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.reflect.KClass
import kotlin.time.Duration

internal class FakeTdLib : TdLib {
    val sessions = ConcurrentHashMap<String, Session>()

    val unfinishedLogOuts: MutableSet<String> = ConcurrentHashMap.newKeySet()

    val stalledLogOuts: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    // Adapted from TDLib's AuthManager::log_out: LoggingOut comes at once, Closed once the server has answered.
    val pendingLogOuts: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    val openFailures = ConcurrentHashMap<String, ConcurrentLinkedQueue<Error>>()

    val heldDirectories: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val heldClients = ConcurrentHashMap<String, Int>()

    private val requests = mutableListOf<Pair<Int, TdFunction<*>>>()

    private val events = Channel<String>(Channel.UNLIMITED)
    private val lastClientId = AtomicInteger()
    private val databases = ConcurrentHashMap<Int, String>()
    private val states = ConcurrentHashMap<Int, AuthorizationState>()
    private val proxyLists = ConcurrentHashMap<Int, MutableList<AddedProxy>>()
    private val lastProxyId = AtomicInteger()

    val languagePacks = ConcurrentHashMap<String, Pack>()

    @Volatile
    var countries: List<CountryInfo> = emptyList()

    val chatListPages = ConcurrentHashMap<ChatList, Int>()

    val forumTopicPages = ConcurrentHashMap<Long, ArrayDeque<ForumTopics>>()

    val forumTopics = ConcurrentHashMap<Pair<Long, Int>, ForumTopic>()

    val chatHistories = ConcurrentHashMap<Long, List<Message>>()

    @Volatile
    var historyPageLimit = 100

    val takenOverPartDownloads = AtomicInteger()

    val files = ConcurrentHashMap<Int, File>()
    val fileBytes = ConcurrentHashMap<Int, ByteArray>()
    private val downloadedBytes = ConcurrentHashMap<Int, BooleanArray>()

    val pushReceivers = ConcurrentHashMap<String, Long>()

    val results = ConcurrentHashMap<TdFunction<*>, TdObject>()

    // Workaround: a request with a ByteArray never equals its decoded copy, so it is answered by its class.
    val resultsByClass = ConcurrentHashMap<KClass<out TdFunction<*>>, TdObject>()

    private val pendingDownloads = HashMap<Int, MutableList<PendingDownload>>()

    private val lastLocalMessageId = AtomicLong(LOCAL_MESSAGE_IDS)

    fun clientOf(databaseDirectory: String): Int? = databases.entries.firstOrNull { it.value == databaseDirectory }?.key

    fun authorize(
        clientId: Int,
        userId: Long,
        isPremium: Boolean = false,
    ) {
        sessions[checkNotNull(databases[clientId])] = Session(userId, isPremium)
        signIn(clientId, Session(userId, isPremium))
    }

    fun endRemotely(clientId: Int) = logOut(clientId)

    fun finishLogOut(clientId: Int) {
        pendingLogOuts -= clientId
        close(clientId, destroy = true)
    }

    fun release(databaseDirectory: String) {
        heldDirectories -= databaseDirectory
        heldClients.remove(databaseDirectory)?.let { open(it, databaseDirectory) }
    }

    fun setConnectionState(
        clientId: Int,
        state: ConnectionState,
    ) = update(clientId, UpdateConnectionState(state))

    fun sendUpdate(
        clientId: Int,
        update: Update,
    ) {
        if (update is UpdateFile) files[update.file.id] = update.file
        update(clientId, update)
        if (update is UpdateFile && update.file.local.isDownloadingCompleted) {
            finishDownloads(update.file.id, update.file)
        }
    }

    fun requestsOf(clientId: Int): List<TdFunction<*>> =
        synchronized(requests) { requests.filter { it.first == clientId }.map { it.second } }

    fun allRequests(): List<TdFunction<*>> = synchronized(requests) { requests.map { it.second } }

    fun proxiesOf(clientId: Int): List<AddedProxy> = proxyList(clientId).let { synchronized(it) { it.toList() } }

    override fun createClientId(): Int = lastClientId.incrementAndGet()

    override fun send(
        clientId: Int,
        request: String,
    ) {
        val json = TdJson.parseToJsonElement(request).jsonObject
        val extra = json.getValue("@extra").jsonPrimitive.long
        val function = TdJson.decodeFromString(TdFunction.serializer(TdObject.serializer()), request)
        synchronized(requests) { requests += clientId to function }
        if (states.putIfAbsent(clientId, AuthorizationStateWaitTdlibParameters) == null) {
            update(clientId, UpdateAuthorizationState(AuthorizationStateWaitTdlibParameters))
        }
        val openFailure = (function as? SetTdlibParameters)?.let { parameters ->
            databases[clientId] = parameters.databaseDirectory
            openFailures[parameters.databaseDirectory]?.poll()
        }
        // Adapted from TDLib's PrivacyManager: the server's rules come as an update before the answer.
        if (function is SetUserPrivacySettingRules) {
            update(clientId, UpdateUserPrivacySettingRules(setting = function.setting, rules = function.rules))
        }
        if (function is DownloadFile && waitsForDownload(function)) {
            synchronized(pendingDownloads) {
                pendingDownloads.getOrPut(function.fileId) { mutableListOf() } += PendingDownload(clientId, extra)
            }
        } else {
            answer(clientId, extra, openFailure ?: resultOf(clientId, function))
        }
        when (function) {
            is CancelDownloadFile -> finishDownloads(function.fileId, file = null)
            is SetTdlibParameters -> if (openFailure == null) open(clientId, function.databaseDirectory)
            is LogOut -> if (clientId !in stalledLogOuts) logOut(clientId)
            is Destroy -> close(clientId, destroy = true)
            is Close -> close(clientId, destroy = false)
            else -> Unit
        }
    }

    override suspend fun receive(timeout: Duration): String? = withTimeoutOrNull(timeout) { events.receive() }

    override suspend fun execute(request: String): String =
        when (val function = TdJson.decodeFromString(TdFunction.serializer(TdObject.serializer()), request)) {
            is GetPushReceiverId -> TdJson.encodeToString(
                TdObject.serializer(),
                PushReceiverId(pushReceivers[function.payload] ?: 0L),
            )

            else -> """{"@type":"ok"}"""
        }

    fun pushReceiverOf(clientId: Int): Long = PUSH_RECEIVERS + clientId

    override fun setLogMessageHandler(
        maxVerbosityLevel: Int,
        handler: TdLogMessageHandler?,
    ) = Unit

    private fun resultOf(
        clientId: Int,
        function: TdFunction<*>,
    ): TdObject = results[function]
        ?: resultsByClass[function::class]
        ?: notificationResultOf(clientId, function)
        ?: localizationResultOf(function)
        ?: chatListResultOf(function)
        ?: historyResultOf(function)
        ?: peerResultOf(function)
        ?: proxyResultOf(clientId, function)

    // Adapted from TDLib's ChatManager and UserManager: a peer it doesn't know is an error, not an empty answer.
    private fun peerResultOf(function: TdFunction<*>): TdObject? = when (function) {
        is GetChat -> Error(code = 400, message = "Chat not found")
        is GetUser -> Error(code = 400, message = "User not found")
        else -> null
    }

    private fun historyResultOf(function: TdFunction<*>): TdObject? = when (function) {
        is GetChatHistory -> pageOf(function.chatId, null, function.fromMessageId, function.offset, function.limit)

        is GetForumTopicHistory -> pageOf(
            chatId = function.chatId,
            topic = MessageTopicForum(forumTopicId = function.forumTopicId),
            fromMessageId = function.fromMessageId,
            offset = function.offset,
            limit = function.limit,
        )

        is DownloadFile -> files[function.fileId]?.let {
            if (function.limit > 0 && takenOverPartDownloads.getAndUpdate { left -> maxOf(left - 1, 0) } > 0) {
                return Error(code = 200, message = "Canceled by another downloadFile request")
            }
            if (function.limit > 0) download(function.fileId, function.offset, function.limit)
            if (it.local.isDownloadingCompleted) it else it.copy(local = it.local.copy(isDownloadingActive = true))
        }

        is GetFileDownloadedPrefixSize -> FileDownloadedPrefixSize(size = prefixOf(function.fileId, function.offset))

        is ReadFilePart -> fileBytes[function.fileId]
            ?.takeIf { prefixOf(function.fileId, function.offset) >= function.count }
            ?.let { Data(data = it.copyOfRange(function.offset.toInt(), (function.offset + function.count).toInt())) }
            ?: Error(code = 400, message = "Not enough bytes are downloaded")

        is GetFile -> files[function.fileId] ?: NOT_FOUND

        is SearchFileDownloads -> FoundFileDownloads(totalCounts = DownloadedFileCounts(), files = [], nextOffset = "")

        is SendMessage -> Message(
            id = lastLocalMessageId.incrementAndGet(),
            chatId = function.chatId,
            senderId = MessageSenderUser(userId = 1),
            isOutgoing = true,
            date = 1,
            sendingState = MessageSendingStatePending(sendingId = 1),
            content = MessageText(
                text = (function.inputMessageContent as? InputMessageText)?.text ?: FormattedText(""),
            ),
        )

        else -> null
    }

    // Copied from TDLib's OrderedMessages::get_history: offset 0 starts below from_message_id, -N gives it and N - 1 newer.
    private fun pageOf(
        chatId: Long,
        topic: MessageTopic?,
        fromMessageId: Long,
        offset: Int,
        limit: Int,
    ): Messages {
        val history = chatHistories[chatId].orEmpty().filter { topic == null || it.topicId == topic }
        val start = if (fromMessageId == 0L || fromMessageId > (history.firstOrNull()?.id ?: 0L)) {
            offset
        } else {
            val atOrBelow = history.indexOfFirst { it.id <= fromMessageId }.takeIf { it >= 0 } ?: history.size
            val below = if (history.getOrNull(atOrBelow)?.id == fromMessageId) atOrBelow + 1 else atOrBelow
            below + offset
        }
        // Copied from TDLib: what the offset couldn't reach at the end of the history is taken off the limit.
        val taken = if (start < 0) limit + start else limit
        val page = history.drop(start.coerceAtLeast(0)).take(minOf(taken, historyPageLimit).coerceAtLeast(0))
        return Messages(totalCount = history.size, messages = page)
    }

    private fun proxyResultOf(
        clientId: Int,
        function: TdFunction<*>,
    ): TdObject {
        val proxies = proxyList(clientId)
        return synchronized(proxies) {
            when (function) {
                // Copied from TDLib's Proxy::create_proxy: a proxy it can't use is refused, the enabled one stays.
                is AddProxy -> if (checkNotNull(function.proxy).port !in VALID_PORTS) {
                    Error(400, "Wrong port number")
                } else {
                    if (function.enable) proxies.replaceAll { it.copy(isEnabled = false) }
                    val existing = proxies.indexOfFirst { it.proxy == function.proxy }
                    val id = if (existing >= 0) proxies[existing].id else lastProxyId.incrementAndGet()
                    val added = AddedProxy(id, 0, function.enable, function.comment, checkNotNull(function.proxy))
                    if (existing >= 0) proxies[existing] = added else proxies += added
                    added
                }

                is GetProxies -> AddedProxies(proxies.toList())

                is RemoveProxy -> Ok.also { proxies.removeAll { it.id == function.proxyId } }

                is DisableProxy -> Ok.also { proxies.replaceAll { it.copy(isEnabled = false) } }

                is PingProxy -> if (function.proxy?.server == UNREACHABLE) Error(400, "Timeout") else Seconds(PING)

                else -> Ok
            }
        }
    }

    private fun notificationResultOf(
        clientId: Int,
        function: TdFunction<*>,
    ): TdObject? = when (function) {
        is RegisterDevice -> {
            val token = function.deviceToken as? DeviceTokenFirebaseCloudMessaging
            PushReceiverId(if (token?.token.isNullOrEmpty()) 0L else pushReceiverOf(clientId))
        }

        is GetContacts -> Users()

        is GetRecentStickers, is GetFavoriteStickers -> Stickers()

        is GetSavedAnimations -> Animations()

        is GetInstalledStickerSets -> StickerSets()

        else -> null
    }

    private fun localizationResultOf(function: TdFunction<*>): TdObject? = when (function) {
        is GetLanguagePackInfo -> languagePacks[function.languagePackId]?.info ?: NOT_FOUND

        is GetLanguagePackStrings -> languagePacks[function.languagePackId]?.let { pack ->
            LanguagePackStrings(pack.strings.filter { function.keys.isEmpty() || it.key in function.keys })
        } ?: NOT_FOUND

        is GetLocalizationTargetInfo -> LocalizationTargetInfo(languagePacks.values.map { it.info })

        is GetCountries -> Countries(countries)

        is GetPhoneNumberInfo -> PhoneNumberInfo(
            country = null,
            countryCallingCode = "",
            formattedPhoneNumber = function.phoneNumberPrefix,
        )

        else -> null
    }

    private fun chatListResultOf(function: TdFunction<*>): TdObject? = when (function) {
        is LoadChats -> {
            val list = function.chatList ?: ChatListMain
            val left = chatListPages[list] ?: 0
            if (left > 0) Ok.also { chatListPages[list] = left - 1 } else NOT_FOUND
        }

        is GetForumTopics -> synchronized(forumTopicPages) {
            forumTopicPages[function.chatId]?.removeFirstOrNull()
        }
            ?: ForumTopics(
                totalCount = 0,
                topics = [],
                nextOffsetDate = 0,
                nextOffsetMessageId = 0,
                nextOffsetForumTopicId = 0,
            )

        is GetForumTopic -> forumTopics[function.chatId to function.forumTopicId] ?: Error(400, "Topic not found")

        else -> null
    }

    private fun proxyList(clientId: Int): MutableList<AddedProxy> = proxyLists.getOrPut(clientId) { mutableListOf() }

    private fun open(
        clientId: Int,
        databaseDirectory: String,
    ) {
        databases[clientId] = databaseDirectory
        if (databaseDirectory in heldDirectories) {
            heldClients[databaseDirectory] = clientId
            return
        }
        val session = sessions[databaseDirectory]
        when {
            databaseDirectory in unfinishedLogOuts -> logOut(clientId)
            session != null -> signIn(clientId, session)
            else -> setState(clientId, AuthorizationStateWaitPhoneNumber)
        }
    }

    private fun signIn(
        clientId: Int,
        session: Session,
    ) {
        update(clientId, UpdateOption(name = "my_id", value = OptionValueInteger(session.userId)))
        update(clientId, UpdateOption(name = "is_premium", value = OptionValueBoolean(session.isPremium)))
        setState(clientId, AuthorizationStateReady)
    }

    private fun logOut(clientId: Int) {
        val database = databases[clientId]
        setState(clientId, AuthorizationStateLoggingOut)
        update(clientId, UpdateOption(name = "authentication_token", value = OptionValueString("token-$clientId")))
        database?.let {
            sessions.remove(it)
            unfinishedLogOuts.remove(it)
        }
        if (clientId !in pendingLogOuts) close(clientId, destroy = true)
    }

    private fun close(
        clientId: Int,
        destroy: Boolean,
    ) {
        if (destroy) databases[clientId]?.let(sessions::remove)
        setState(clientId, AuthorizationStateClosing)
        setState(clientId, AuthorizationStateClosed)
    }

    private fun setState(
        clientId: Int,
        state: AuthorizationState,
    ) {
        states[clientId] = state
        update(clientId, UpdateAuthorizationState(state))
    }

    private fun update(
        clientId: Int,
        update: Update,
    ) {
        emit(update, clientId, extra = null)
    }

    // Adapted from TDLib's FileManager::on_user_file_download_finished: a synchronous download answers when it ends.
    fun markDownloaded(
        fileId: Int,
        offset: Long,
        count: Long,
    ) = download(fileId, offset, count)

    private fun download(
        fileId: Int,
        offset: Long,
        count: Long,
    ) {
        val bytes = fileBytes[fileId] ?: return
        val downloaded = downloadedBytes.getOrPut(fileId) { BooleanArray(bytes.size) }
        for (i in offset until minOf(offset + count, bytes.size.toLong())) downloaded[i.toInt()] = true
    }

    private fun prefixOf(
        fileId: Int,
        offset: Long,
    ): Long {
        val downloaded = downloadedBytes[fileId] ?: return 0
        var end = offset.toInt()
        while (end < downloaded.size && downloaded[end]) end++
        return (end - offset).coerceAtLeast(0)
    }

    // Adapted from TDLib's downloadFile: a limited download cancels itself once its part is in, then answers.
    private fun waitsForDownload(download: DownloadFile): Boolean =
        download.synchronous && download.limit == 0L && files[download.fileId]?.local?.isDownloadingCompleted == false

    private fun finishDownloads(
        fileId: Int,
        file: File?,
    ) {
        val waiting = synchronized(pendingDownloads) { pendingDownloads.remove(fileId) }.orEmpty()
        for ((clientId, extra) in waiting) answer(clientId, extra, file ?: DOWNLOAD_FAILED)
    }

    private fun answer(
        clientId: Int,
        extra: Long,
        result: TdObject,
    ) {
        emit(result, clientId, extra)
    }

    private fun emit(
        value: TdObject,
        clientId: Int,
        extra: Long?,
    ) {
        val json = TdJson.encodeToJsonElement(TdObject.serializer(), value).jsonObject
        val event = buildJsonObject {
            json.forEach { (key, value) -> put(key, value) }
            if (extra != null) put("@extra", JsonPrimitive(extra))
            put("@client_id", JsonPrimitive(clientId))
        }
        events.trySend(event.toString())
    }

    companion object {
        const val UNREACHABLE = "unreachable.example"
        private val VALID_PORTS = 1..65535
        const val PING = 0.05
        private val NOT_FOUND = Error(404, "Not Found")
        private val DOWNLOAD_FAILED = Error(400, "File download has failed or was canceled")
        private const val LOCAL_MESSAGE_IDS = 1L shl 40
        private const val PUSH_RECEIVERS = 1_000_000L
    }

    data class Pack(
        val info: LanguagePackInfo,
        val strings: List<LanguagePackString>,
    )

    private data class PendingDownload(
        val clientId: Int,
        val extra: Long,
    )

    data class Session(
        val userId: Long,
        val isPremium: Boolean,
    )
}
