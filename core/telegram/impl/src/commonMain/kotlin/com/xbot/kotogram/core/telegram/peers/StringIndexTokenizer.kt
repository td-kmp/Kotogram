package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.peers.StringIndexTokenTransliteration.Combined
import com.xbot.kotogram.core.telegram.peers.StringIndexTokenTransliteration.None
import com.xbot.kotogram.core.telegram.peers.StringIndexTokenTransliteration.Transliterated
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.User

// Adapted from Telegram iOS's stringIndexTokens, postboxTransformedString and PeerIndexNameRepresentation.
@Inject
@SingleIn(AppScope::class)
class StringIndexTokenizer(
    private val transliteration: StringTransliteration,
    private val tokenizer: WordTokenizer,
) {
    fun tokens(
        string: String,
        transliteration: StringIndexTokenTransliteration,
    ): List<String> {
        val lowercased = string.lowercase()
        val isAscii = lowercased.all { it.code < ASCII }
        val transformed = if (isAscii) lowercased else transformed(lowercased, transliteration)
        return tokenizer.words(transformed).distinct()
    }

    fun indexTokens(user: User): List<String> = tokens(user.firstName, Combined) +
        tokens(user.lastName, Combined) +
        user.usernames?.activeUsernames.orEmpty().flatMap { tokens(it, None) } +
        tokens(user.phoneNumber, None)

    fun indexTokens(
        title: String,
        usernames: List<String>,
    ): List<String> = tokens(title, Combined) + usernames.flatMap { tokens(it, None) }

    fun matchesByTokens(
        indexTokens: List<String>,
        query: String,
    ): Boolean {
        val searched = tokens(query, None)
        return searched.isNotEmpty() && searched.all { token -> indexTokens.any { it.startsWith(token) } }
    }

    private fun transformed(
        string: String,
        transliteration: StringIndexTokenTransliteration,
    ): String {
        val stripped = this.transliteration.stripCombiningMarks(string)
        return when (transliteration) {
            None -> stripped
            Transliterated -> this.transliteration.toLatin(stripped)
            Combined -> stripped + " " + this.transliteration.toLatin(stripped)
        }
    }

    private companion object {
        const val ASCII = 128
    }
}
