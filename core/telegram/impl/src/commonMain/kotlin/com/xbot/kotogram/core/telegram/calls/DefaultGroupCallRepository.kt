package com.xbot.kotogram.core.telegram.calls

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.GroupCallsState
import io.xbot.tdlib.api.AddPendingLiveStoryReaction
import io.xbot.tdlib.api.BanGroupCallParticipants
import io.xbot.tdlib.api.ChatMessageSenders
import io.xbot.tdlib.api.CommitPendingLiveStoryReactions
import io.xbot.tdlib.api.CreateGroupCall
import io.xbot.tdlib.api.CreateVideoChat
import io.xbot.tdlib.api.DeclineGroupCallInvitation
import io.xbot.tdlib.api.DecryptGroupCallData
import io.xbot.tdlib.api.DeleteGroupCallMessages
import io.xbot.tdlib.api.DeleteGroupCallMessagesBySender
import io.xbot.tdlib.api.EncryptGroupCallData
import io.xbot.tdlib.api.EndGroupCall
import io.xbot.tdlib.api.EndGroupCallRecording
import io.xbot.tdlib.api.EndGroupCallScreenSharing
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetGroupCall
import io.xbot.tdlib.api.GetGroupCallParticipants
import io.xbot.tdlib.api.GetGroupCallStreamSegment
import io.xbot.tdlib.api.GetGroupCallStreams
import io.xbot.tdlib.api.GetLiveStoryAvailableMessageSenders
import io.xbot.tdlib.api.GetLiveStoryRtmpUrl
import io.xbot.tdlib.api.GetLiveStoryStreamer
import io.xbot.tdlib.api.GetLiveStoryTopDonors
import io.xbot.tdlib.api.GetVideoChatAvailableParticipants
import io.xbot.tdlib.api.GetVideoChatInviteLink
import io.xbot.tdlib.api.GetVideoChatRtmpUrl
import io.xbot.tdlib.api.GroupCall
import io.xbot.tdlib.api.GroupCallDataChannel
import io.xbot.tdlib.api.GroupCallInfo
import io.xbot.tdlib.api.GroupCallJoinParameters
import io.xbot.tdlib.api.GroupCallMessage
import io.xbot.tdlib.api.GroupCallMessageLevel
import io.xbot.tdlib.api.GroupCallParticipant
import io.xbot.tdlib.api.GroupCallParticipants
import io.xbot.tdlib.api.GroupCallStreams
import io.xbot.tdlib.api.GroupCallVideoQuality
import io.xbot.tdlib.api.HttpUrl
import io.xbot.tdlib.api.InputGroupCall
import io.xbot.tdlib.api.InviteGroupCallParticipant
import io.xbot.tdlib.api.InviteGroupCallParticipantResult
import io.xbot.tdlib.api.InviteVideoChatParticipants
import io.xbot.tdlib.api.JoinGroupCall
import io.xbot.tdlib.api.JoinLiveStory
import io.xbot.tdlib.api.JoinVideoChat
import io.xbot.tdlib.api.LeaveGroupCall
import io.xbot.tdlib.api.LiveStoryDonors
import io.xbot.tdlib.api.LoadGroupCallParticipants
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenders
import io.xbot.tdlib.api.RemovePendingLiveStoryReactions
import io.xbot.tdlib.api.ReplaceLiveStoryRtmpUrl
import io.xbot.tdlib.api.ReplaceVideoChatRtmpUrl
import io.xbot.tdlib.api.RevokeGroupCallInviteLink
import io.xbot.tdlib.api.RtmpUrl
import io.xbot.tdlib.api.SendGroupCallMessage
import io.xbot.tdlib.api.SetGroupCallPaidMessageStarCount
import io.xbot.tdlib.api.SetGroupCallParticipantIsSpeaking
import io.xbot.tdlib.api.SetGroupCallParticipantVolumeLevel
import io.xbot.tdlib.api.SetLiveStoryMessageSender
import io.xbot.tdlib.api.SetVideoChatDefaultParticipant
import io.xbot.tdlib.api.SetVideoChatTitle
import io.xbot.tdlib.api.StartGroupCallRecording
import io.xbot.tdlib.api.StartGroupCallScreenSharing
import io.xbot.tdlib.api.StartLiveStory
import io.xbot.tdlib.api.StartLiveStoryResult
import io.xbot.tdlib.api.StartScheduledVideoChat
import io.xbot.tdlib.api.StoryPrivacySettings
import io.xbot.tdlib.api.ToggleGroupCallAreMessagesAllowed
import io.xbot.tdlib.api.ToggleGroupCallIsMyVideoEnabled
import io.xbot.tdlib.api.ToggleGroupCallIsMyVideoPaused
import io.xbot.tdlib.api.ToggleGroupCallParticipantIsHandRaised
import io.xbot.tdlib.api.ToggleGroupCallParticipantIsMuted
import io.xbot.tdlib.api.ToggleGroupCallScreenSharingIsPaused
import io.xbot.tdlib.api.ToggleVideoChatEnabledStartNotification
import io.xbot.tdlib.api.ToggleVideoChatMuteNewParticipants
import io.xbot.tdlib.api.UpdateNewGroupCallPaidReaction
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's GroupCalls.swift and GroupCallParticipantsContext, over TDLib's group calls.
@Suppress("TooManyFunctions")
internal class DefaultGroupCallRepository(
    private val store: AccountStore,
    instance: TdlibInstance,
    private val client: TdClient,
) : GroupCallRepository {
    override val groupCallMessageLevels: StateFlow<List<GroupCallMessageLevel>> = store.state
        .map { it.groupCalls.messageLevels }
        .distinctUntilChanged { old, new -> old === new }
        .stateIn(instance.scope, SharingStarted.Eagerly, store.state.value.groupCalls.messageLevels)

    override val groupCallPaidReactions: Flow<GroupCallPaidReaction> =
        client.updates.filterIsInstance<UpdateNewGroupCallPaidReaction>()
            .map { GroupCallPaidReaction(it.groupCallId, it.senderId, it.starCount) }

    override fun groupCall(groupCallId: Int): Flow<GroupCall?> = asked({ it.groupCalls.calls[groupCallId] }) {
        client.request(GetGroupCall(groupCallId = groupCallId)).onRight { call ->
            edit { calls ->
                if (groupCallId in
                    calls.calls
                ) calls else calls.copy(calls = calls.calls.putting(groupCallId, call))
            }
        }
    }

    override fun groupCallParticipants(groupCallId: Int): Flow<List<GroupCallParticipant>> = store.state
        .map { it.groupCalls.participants[groupCallId] }
        .distinctUntilChanged { old, new -> old === new }
        .map { participants -> participants?.values?.sortedByDescending { it.order }.orEmpty() }

    override suspend fun loadMoreGroupCallParticipants(groupCallId: Int): Either<TelegramError, Unit> =
        client.request(LoadGroupCallParticipants(groupCallId = groupCallId, limit = PAGE)).map { }

    override fun groupCallParticipantUserIds(groupCallId: Int): Flow<List<Long>> = store.state
        .map { it.groupCalls.participantUserIds[groupCallId].orEmpty() }
        .distinctUntilChanged { old, new -> old === new }

    override fun groupCallVerificationState(groupCallId: Int): Flow<GroupCallVerificationState?> = store.state
        .map { it.groupCalls.verificationStates[groupCallId] }
        .distinctUntilChanged()

    override fun groupCallMessages(groupCallId: Int): Flow<List<GroupCallMessage>> = store.state
        .map { it.groupCalls.messages[groupCallId].orEmpty() }
        .distinctUntilChanged { old, new -> old === new }

    override fun liveStoryTopDonors(groupCallId: Int): Flow<LiveStoryDonors?> = asked({
        it.groupCalls.topDonors[groupCallId]
    }) {
        client.request(GetLiveStoryTopDonors(groupCallId = groupCallId)).onRight { donors ->
            edit { calls ->
                if (groupCallId in
                    calls.topDonors
                ) calls else calls.copy(topDonors = calls.topDonors.putting(groupCallId, donors))
            }
        }
    }

    override suspend fun getVideoChatAvailableParticipants(chatId: Long): Either<TelegramError, MessageSenders> =
        client.request(GetVideoChatAvailableParticipants(chatId = chatId))

    override suspend fun setVideoChatDefaultParticipant(
        chatId: Long,
        defaultParticipantId: MessageSender,
    ): Either<TelegramError, Unit> = client.request(
        SetVideoChatDefaultParticipant(chatId = chatId, defaultParticipantId = defaultParticipantId),
    ).map { }

    override suspend fun createVideoChat(
        chatId: Long,
        title: String,
        startDate: Int,
        isRtmpStream: Boolean,
    ): Either<TelegramError, Int> = client.request(
        CreateVideoChat(chatId = chatId, title = title, startDate = startDate, isRtmpStream = isRtmpStream),
    ).map { it.id }

    override suspend fun createGroupCall(
        joinParameters: GroupCallJoinParameters?,
    ): Either<TelegramError, GroupCallInfo> = client.request(CreateGroupCall(joinParameters = joinParameters))

    override suspend fun getVideoChatRtmpUrl(chatId: Long): Either<TelegramError, RtmpUrl> =
        client.request(GetVideoChatRtmpUrl(chatId = chatId))

    override suspend fun replaceVideoChatRtmpUrl(chatId: Long): Either<TelegramError, RtmpUrl> =
        client.request(ReplaceVideoChatRtmpUrl(chatId = chatId))

    override suspend fun startScheduledVideoChat(groupCallId: Int): Either<TelegramError, Unit> =
        client.request(StartScheduledVideoChat(groupCallId = groupCallId)).map { }

    override suspend fun toggleVideoChatEnabledStartNotification(
        groupCallId: Int,
        enabledStartNotification: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleVideoChatEnabledStartNotification(
            groupCallId = groupCallId,
            enabledStartNotification = enabledStartNotification,
        ),
    ).map { }

    override suspend fun joinGroupCall(
        inputGroupCall: InputGroupCall,
        joinParameters: GroupCallJoinParameters,
    ): Either<TelegramError, GroupCallInfo> = client.request(
        JoinGroupCall(inputGroupCall = inputGroupCall, joinParameters = joinParameters),
    )

    override suspend fun joinVideoChat(
        groupCallId: Int,
        participantId: MessageSender?,
        joinParameters: GroupCallJoinParameters,
        inviteHash: String,
    ): Either<TelegramError, String> = client.request(
        JoinVideoChat(
            groupCallId = groupCallId,
            participantId = participantId,
            joinParameters = joinParameters,
            inviteHash = inviteHash,
        ),
    ).map { it.text }

    override suspend fun startGroupCallScreenSharing(
        groupCallId: Int,
        audioSourceId: Int,
        payload: String,
    ): Either<TelegramError, String> = client.request(
        StartGroupCallScreenSharing(groupCallId = groupCallId, audioSourceId = audioSourceId, payload = payload),
    ).map { it.text }

    override suspend fun toggleGroupCallScreenSharingIsPaused(
        groupCallId: Int,
        isPaused: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleGroupCallScreenSharingIsPaused(groupCallId = groupCallId, isPaused = isPaused),
    ).map { }

    override suspend fun endGroupCallScreenSharing(groupCallId: Int): Either<TelegramError, Unit> =
        client.request(EndGroupCallScreenSharing(groupCallId = groupCallId)).map { }

    override suspend fun setVideoChatTitle(
        groupCallId: Int,
        title: String,
    ): Either<TelegramError, Unit> = client.request(SetVideoChatTitle(groupCallId = groupCallId, title = title)).map { }

    override suspend fun toggleVideoChatMuteNewParticipants(
        groupCallId: Int,
        muteNewParticipants: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleVideoChatMuteNewParticipants(groupCallId = groupCallId, muteNewParticipants = muteNewParticipants),
    ).map { }

    override suspend fun toggleGroupCallAreMessagesAllowed(
        groupCallId: Int,
        areMessagesAllowed: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleGroupCallAreMessagesAllowed(groupCallId = groupCallId, areMessagesAllowed = areMessagesAllowed),
    ).map { }

    override suspend fun sendGroupCallMessage(
        groupCallId: Int,
        text: FormattedText,
        paidMessageStarCount: Long,
    ): Either<TelegramError, Unit> = client.request(
        SendGroupCallMessage(groupCallId = groupCallId, text = text, paidMessageStarCount = paidMessageStarCount),
    ).map { }

    override suspend fun deleteGroupCallMessages(
        groupCallId: Int,
        messageIds: List<Int>,
        reportSpam: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        DeleteGroupCallMessages(groupCallId = groupCallId, messageIds = messageIds, reportSpam = reportSpam),
    ).map { }

    override suspend fun deleteGroupCallMessagesBySender(
        groupCallId: Int,
        senderId: MessageSender,
        reportSpam: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        DeleteGroupCallMessagesBySender(groupCallId = groupCallId, senderId = senderId, reportSpam = reportSpam),
    ).map { }

    override suspend fun inviteGroupCallParticipant(
        groupCallId: Int,
        userId: Long,
        isVideo: Boolean,
    ): Either<TelegramError, InviteGroupCallParticipantResult> = client.request(
        InviteGroupCallParticipant(groupCallId = groupCallId, userId = userId, isVideo = isVideo),
    )

    override suspend fun declineGroupCallInvitation(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, Unit> = client.request(
        DeclineGroupCallInvitation(chatId = chatId, messageId = messageId),
    ).map { }

    override suspend fun banGroupCallParticipants(
        groupCallId: Int,
        userIds: List<Long>,
    ): Either<TelegramError, Unit> = client.request(
        BanGroupCallParticipants(groupCallId = groupCallId, userIds = userIds),
    ).map { }

    override suspend fun inviteVideoChatParticipants(
        groupCallId: Int,
        userIds: List<Long>,
    ): Either<TelegramError, Unit> = client.request(
        InviteVideoChatParticipants(groupCallId = groupCallId, userIds = userIds),
    ).map { }

    override suspend fun getVideoChatInviteLink(
        groupCallId: Int,
        canSelfUnmute: Boolean,
    ): Either<TelegramError, HttpUrl> = client.request(
        GetVideoChatInviteLink(groupCallId = groupCallId, canSelfUnmute = canSelfUnmute),
    )

    override suspend fun revokeGroupCallInviteLink(groupCallId: Int): Either<TelegramError, Unit> =
        client.request(RevokeGroupCallInviteLink(groupCallId = groupCallId)).map { }

    override suspend fun startGroupCallRecording(
        groupCallId: Int,
        title: String,
        recordVideo: Boolean,
        usePortraitOrientation: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        StartGroupCallRecording(
            groupCallId = groupCallId,
            title = title,
            recordVideo = recordVideo,
            usePortraitOrientation = usePortraitOrientation,
        ),
    ).map { }

    override suspend fun endGroupCallRecording(groupCallId: Int): Either<TelegramError, Unit> =
        client.request(EndGroupCallRecording(groupCallId = groupCallId)).map { }

    override suspend fun toggleGroupCallIsMyVideoPaused(
        groupCallId: Int,
        isMyVideoPaused: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleGroupCallIsMyVideoPaused(groupCallId = groupCallId, isMyVideoPaused = isMyVideoPaused),
    ).map { }

    override suspend fun toggleGroupCallIsMyVideoEnabled(
        groupCallId: Int,
        isMyVideoEnabled: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleGroupCallIsMyVideoEnabled(groupCallId = groupCallId, isMyVideoEnabled = isMyVideoEnabled),
    ).map { }

    override suspend fun setGroupCallPaidMessageStarCount(
        groupCallId: Int,
        paidMessageStarCount: Long,
    ): Either<TelegramError, Unit> = client.request(
        SetGroupCallPaidMessageStarCount(groupCallId = groupCallId, paidMessageStarCount = paidMessageStarCount),
    ).map { }

    override suspend fun setGroupCallParticipantIsSpeaking(
        groupCallId: Int,
        audioSource: Int,
        isSpeaking: Boolean,
    ): Either<TelegramError, MessageSender> = client.request(
        SetGroupCallParticipantIsSpeaking(
            groupCallId = groupCallId,
            audioSource = audioSource,
            isSpeaking = isSpeaking,
        ),
    )

    override suspend fun toggleGroupCallParticipantIsMuted(
        groupCallId: Int,
        participantId: MessageSender,
        isMuted: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleGroupCallParticipantIsMuted(groupCallId = groupCallId, participantId = participantId, isMuted = isMuted),
    ).map { }

    override suspend fun setGroupCallParticipantVolumeLevel(
        groupCallId: Int,
        participantId: MessageSender,
        volumeLevel: Int,
    ): Either<TelegramError, Unit> = client.request(
        SetGroupCallParticipantVolumeLevel(
            groupCallId = groupCallId,
            participantId = participantId,
            volumeLevel = volumeLevel,
        ),
    ).map { }

    override suspend fun toggleGroupCallParticipantIsHandRaised(
        groupCallId: Int,
        participantId: MessageSender,
        isHandRaised: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleGroupCallParticipantIsHandRaised(
            groupCallId = groupCallId,
            participantId = participantId,
            isHandRaised = isHandRaised,
        ),
    ).map { }

    override suspend fun getGroupCallParticipants(
        inputGroupCall: InputGroupCall,
        limit: Int,
    ): Either<TelegramError, GroupCallParticipants> = client.request(
        GetGroupCallParticipants(inputGroupCall = inputGroupCall, limit = limit),
    )

    override suspend fun leaveGroupCall(groupCallId: Int): Either<TelegramError, Unit> =
        client.request(LeaveGroupCall(groupCallId = groupCallId)).map { }

    override suspend fun endGroupCall(groupCallId: Int): Either<TelegramError, Unit> =
        client.request(EndGroupCall(groupCallId = groupCallId)).map { }

    override suspend fun getGroupCallStreams(groupCallId: Int): Either<TelegramError, GroupCallStreams> =
        client.request(GetGroupCallStreams(groupCallId = groupCallId))

    override suspend fun getGroupCallStreamSegment(
        groupCallId: Int,
        timeOffset: Long,
        scale: Int,
        channelId: Int,
        videoQuality: GroupCallVideoQuality?,
    ): Either<TelegramError, ByteArray> = client.request(
        GetGroupCallStreamSegment(
            groupCallId = groupCallId,
            timeOffset = timeOffset,
            scale = scale,
            channelId = channelId,
            videoQuality = videoQuality,
        ),
    ).map { it.data }

    override suspend fun encryptGroupCallData(
        groupCallId: Int,
        dataChannel: GroupCallDataChannel,
        data: ByteArray,
        unencryptedPrefixSize: Int,
    ): Either<TelegramError, ByteArray> = client.request(
        EncryptGroupCallData(
            groupCallId = groupCallId,
            dataChannel = dataChannel,
            data = data,
            unencryptedPrefixSize = unencryptedPrefixSize,
        ),
    ).map { it.data }

    override suspend fun decryptGroupCallData(
        groupCallId: Int,
        participantId: MessageSender,
        dataChannel: GroupCallDataChannel?,
        data: ByteArray,
    ): Either<TelegramError, ByteArray> = client.request(
        DecryptGroupCallData(
            groupCallId = groupCallId,
            participantId = participantId,
            dataChannel = dataChannel,
            data = data,
        ),
    ).map { it.data }

    override suspend fun startLiveStory(
        chatId: Long,
        privacySettings: StoryPrivacySettings,
        protectContent: Boolean,
        isRtmpStream: Boolean,
        enableMessages: Boolean,
        paidMessageStarCount: Long,
    ): Either<TelegramError, StartLiveStoryResult> = client.request(
        StartLiveStory(
            chatId = chatId,
            privacySettings = privacySettings,
            protectContent = protectContent,
            isRtmpStream = isRtmpStream,
            enableMessages = enableMessages,
            paidMessageStarCount = paidMessageStarCount,
        ),
    )

    override suspend fun getLiveStoryRtmpUrl(chatId: Long): Either<TelegramError, RtmpUrl> =
        client.request(GetLiveStoryRtmpUrl(chatId = chatId))

    override suspend fun replaceLiveStoryRtmpUrl(chatId: Long): Either<TelegramError, RtmpUrl> =
        client.request(ReplaceLiveStoryRtmpUrl(chatId = chatId))

    override suspend fun joinLiveStory(
        groupCallId: Int,
        joinParameters: GroupCallJoinParameters,
    ): Either<TelegramError, String> = client.request(
        JoinLiveStory(groupCallId = groupCallId, joinParameters = joinParameters),
    ).map { it.text }

    override suspend fun getLiveStoryStreamer(groupCallId: Int): Either<TelegramError, GroupCallParticipant> =
        client.request(GetLiveStoryStreamer(groupCallId = groupCallId))

    override suspend fun getLiveStoryAvailableMessageSenders(
        groupCallId: Int,
    ): Either<TelegramError, ChatMessageSenders> =
        client.request(GetLiveStoryAvailableMessageSenders(groupCallId = groupCallId))

    override suspend fun setLiveStoryMessageSender(
        groupCallId: Int,
        messageSenderId: MessageSender,
    ): Either<TelegramError, Unit> = client.request(
        SetLiveStoryMessageSender(groupCallId = groupCallId, messageSenderId = messageSenderId),
    ).map { }

    override suspend fun addPendingLiveStoryReaction(
        groupCallId: Int,
        starCount: Long,
    ): Either<TelegramError, Unit> = client.request(
        AddPendingLiveStoryReaction(groupCallId = groupCallId, starCount = starCount),
    ).map { }

    override suspend fun commitPendingLiveStoryReactions(groupCallId: Int): Either<TelegramError, Unit> =
        client.request(CommitPendingLiveStoryReactions(groupCallId = groupCallId)).map { }

    override suspend fun removePendingLiveStoryReactions(groupCallId: Int): Either<TelegramError, Unit> =
        client.request(RemovePendingLiveStoryReactions(groupCallId = groupCallId)).map { }

    // Workaround: TDLib answers getGroupCall and getLiveStoryTopDonors without an update, so an answer fills the store.
    private fun <T : Any> asked(
        read: (AccountState) -> T?,
        ask: suspend () -> Unit,
    ): Flow<T?> = flow {
        if (read(store.state.value) == null) ask()
        emitAll(store.state.map(read).distinctUntilChanged { old, new -> old === new })
    }

    private fun edit(transform: (GroupCallsState) -> GroupCallsState) =
        store.update { it.copy(groupCalls = transform(it.groupCalls)) }

    private companion object {
        const val PAGE = 100
    }
}
