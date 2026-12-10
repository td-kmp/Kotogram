package com.xbot.kotogram.core.telegram.calls

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ChatMessageSenders
import io.xbot.tdlib.api.FormattedText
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
import io.xbot.tdlib.api.InviteGroupCallParticipantResult
import io.xbot.tdlib.api.LiveStoryDonors
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenders
import io.xbot.tdlib.api.RtmpUrl
import io.xbot.tdlib.api.StartLiveStoryResult
import io.xbot.tdlib.api.StoryPrivacySettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

@Suppress("TooManyFunctions")
interface GroupCallRepository {
    val groupCallMessageLevels: StateFlow<List<GroupCallMessageLevel>>

    val groupCallPaidReactions: Flow<List<GroupCallPaidReaction>>

    fun acknowledgeGroupCallPaidReaction(reaction: GroupCallPaidReaction)

    fun groupCall(groupCallId: Int): Flow<Loadable<GroupCall>>

    fun groupCallParticipants(groupCallId: Int): Flow<List<GroupCallParticipant>>

    suspend fun loadMoreGroupCallParticipants(groupCallId: Int): Either<TelegramError, Unit>

    fun groupCallParticipantUserIds(groupCallId: Int): Flow<List<Long>>

    fun groupCallVerificationState(groupCallId: Int): Flow<GroupCallVerificationState?>

    fun groupCallMessages(groupCallId: Int): Flow<List<GroupCallMessage>>

    fun liveStoryTopDonors(groupCallId: Int): Flow<Loadable<LiveStoryDonors>>

    suspend fun getVideoChatAvailableParticipants(chatId: Long): Either<TelegramError, MessageSenders>

    suspend fun setVideoChatDefaultParticipant(
        chatId: Long,
        defaultParticipantId: MessageSender,
    ): Either<TelegramError, Unit>

    suspend fun createVideoChat(
        chatId: Long,
        title: String,
        startDate: Int,
        isRtmpStream: Boolean,
    ): Either<TelegramError, Int>

    suspend fun createGroupCall(joinParameters: GroupCallJoinParameters?): Either<TelegramError, GroupCallInfo>

    suspend fun getVideoChatRtmpUrl(chatId: Long): Either<TelegramError, RtmpUrl>

    suspend fun replaceVideoChatRtmpUrl(chatId: Long): Either<TelegramError, RtmpUrl>

    suspend fun startScheduledVideoChat(groupCallId: Int): Either<TelegramError, Unit>

    suspend fun toggleVideoChatEnabledStartNotification(
        groupCallId: Int,
        enabledStartNotification: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun joinGroupCall(
        inputGroupCall: InputGroupCall,
        joinParameters: GroupCallJoinParameters,
    ): Either<TelegramError, GroupCallInfo>

    suspend fun joinVideoChat(
        groupCallId: Int,
        participantId: MessageSender?,
        joinParameters: GroupCallJoinParameters,
        inviteHash: String,
    ): Either<TelegramError, String>

    suspend fun startGroupCallScreenSharing(
        groupCallId: Int,
        audioSourceId: Int,
        payload: String,
    ): Either<TelegramError, String>

    suspend fun toggleGroupCallScreenSharingIsPaused(
        groupCallId: Int,
        isPaused: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun endGroupCallScreenSharing(groupCallId: Int): Either<TelegramError, Unit>

    suspend fun setVideoChatTitle(
        groupCallId: Int,
        title: String,
    ): Either<TelegramError, Unit>

    suspend fun toggleVideoChatMuteNewParticipants(
        groupCallId: Int,
        muteNewParticipants: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleGroupCallAreMessagesAllowed(
        groupCallId: Int,
        areMessagesAllowed: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun sendGroupCallMessage(
        groupCallId: Int,
        text: FormattedText,
        paidMessageStarCount: Long,
    ): Either<TelegramError, Unit>

    suspend fun deleteGroupCallMessages(
        groupCallId: Int,
        messageIds: List<Int>,
        reportSpam: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun deleteGroupCallMessagesBySender(
        groupCallId: Int,
        senderId: MessageSender,
        reportSpam: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun inviteGroupCallParticipant(
        groupCallId: Int,
        userId: Long,
        isVideo: Boolean,
    ): Either<TelegramError, InviteGroupCallParticipantResult>

    suspend fun declineGroupCallInvitation(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, Unit>

    suspend fun banGroupCallParticipants(
        groupCallId: Int,
        userIds: List<Long>,
    ): Either<TelegramError, Unit>

    suspend fun inviteVideoChatParticipants(
        groupCallId: Int,
        userIds: List<Long>,
    ): Either<TelegramError, Unit>

    suspend fun getVideoChatInviteLink(
        groupCallId: Int,
        canSelfUnmute: Boolean,
    ): Either<TelegramError, HttpUrl>

    suspend fun revokeGroupCallInviteLink(groupCallId: Int): Either<TelegramError, Unit>

    suspend fun startGroupCallRecording(
        groupCallId: Int,
        title: String,
        recordVideo: Boolean,
        usePortraitOrientation: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun endGroupCallRecording(groupCallId: Int): Either<TelegramError, Unit>

    suspend fun toggleGroupCallIsMyVideoPaused(
        groupCallId: Int,
        isMyVideoPaused: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleGroupCallIsMyVideoEnabled(
        groupCallId: Int,
        isMyVideoEnabled: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun setGroupCallPaidMessageStarCount(
        groupCallId: Int,
        paidMessageStarCount: Long,
    ): Either<TelegramError, Unit>

    suspend fun setGroupCallParticipantIsSpeaking(
        groupCallId: Int,
        audioSource: Int,
        isSpeaking: Boolean,
    ): Either<TelegramError, MessageSender>

    suspend fun toggleGroupCallParticipantIsMuted(
        groupCallId: Int,
        participantId: MessageSender,
        isMuted: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun setGroupCallParticipantVolumeLevel(
        groupCallId: Int,
        participantId: MessageSender,
        volumeLevel: Int,
    ): Either<TelegramError, Unit>

    suspend fun toggleGroupCallParticipantIsHandRaised(
        groupCallId: Int,
        participantId: MessageSender,
        isHandRaised: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun getGroupCallParticipants(
        inputGroupCall: InputGroupCall,
        limit: Int,
    ): Either<TelegramError, GroupCallParticipants>

    suspend fun leaveGroupCall(groupCallId: Int): Either<TelegramError, Unit>

    suspend fun endGroupCall(groupCallId: Int): Either<TelegramError, Unit>

    suspend fun getGroupCallStreams(groupCallId: Int): Either<TelegramError, GroupCallStreams>

    suspend fun getGroupCallStreamSegment(
        groupCallId: Int,
        timeOffset: Long,
        scale: Int,
        channelId: Int,
        videoQuality: GroupCallVideoQuality?,
    ): Either<TelegramError, ByteArray>

    suspend fun encryptGroupCallData(
        groupCallId: Int,
        dataChannel: GroupCallDataChannel,
        data: ByteArray,
        unencryptedPrefixSize: Int,
    ): Either<TelegramError, ByteArray>

    suspend fun decryptGroupCallData(
        groupCallId: Int,
        participantId: MessageSender,
        dataChannel: GroupCallDataChannel?,
        data: ByteArray,
    ): Either<TelegramError, ByteArray>

    @Suppress("LongParameterList")
    suspend fun startLiveStory(
        chatId: Long,
        privacySettings: StoryPrivacySettings,
        protectContent: Boolean,
        isRtmpStream: Boolean,
        enableMessages: Boolean,
        paidMessageStarCount: Long,
    ): Either<TelegramError, StartLiveStoryResult>

    suspend fun getLiveStoryRtmpUrl(chatId: Long): Either<TelegramError, RtmpUrl>

    suspend fun replaceLiveStoryRtmpUrl(chatId: Long): Either<TelegramError, RtmpUrl>

    suspend fun joinLiveStory(
        groupCallId: Int,
        joinParameters: GroupCallJoinParameters,
    ): Either<TelegramError, String>

    suspend fun getLiveStoryStreamer(groupCallId: Int): Either<TelegramError, GroupCallParticipant>

    suspend fun getLiveStoryAvailableMessageSenders(groupCallId: Int): Either<TelegramError, ChatMessageSenders>

    suspend fun setLiveStoryMessageSender(
        groupCallId: Int,
        messageSenderId: MessageSender,
    ): Either<TelegramError, Unit>

    suspend fun addPendingLiveStoryReaction(
        groupCallId: Int,
        starCount: Long,
    ): Either<TelegramError, Unit>

    suspend fun commitPendingLiveStoryReactions(groupCallId: Int): Either<TelegramError, Unit>

    suspend fun removePendingLiveStoryReactions(groupCallId: Int): Either<TelegramError, Unit>
}
