package com.xbot.kotogram.core.telegram.resources

// Copied from Telegram X's TdlibFilesManager PRIORITY_* constants: TDLib downloads a higher one first.
@Suppress("MagicNumber")
enum class FilePriority(
    val value: Int,
) {
    PersistentImage(1),
    Gifs(1),
    FileGeneration(1),
    SelfEmojiStatus(3),
    SelfEmojiStatusThumbnail(4),
    SelfAvatarBig(5),
    SelfAvatarSmall(6),
    Image(15),
    UserRequestDownload(16),
    UserRequestShare(17),
    StreamingDefault(20),
    StreamingAudio(20),
    StreamingVideo(21),
    StreamingHlsVideo(22),
    StreamingHlsPlaylist(25),
    ChatWallpaper(29),
    ServiceFiles(30),
    NotificationMedia(31),
    NotificationAvatar(32),
}
