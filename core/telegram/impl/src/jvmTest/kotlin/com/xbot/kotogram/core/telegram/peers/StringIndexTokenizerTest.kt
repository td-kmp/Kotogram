package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.peers.StringIndexTokenTransliteration.Combined
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StringIndexTokenizerTest {
    private val tokenizer = StringIndexTokenizer(JvmStringTransliteration(), BreakIteratorWordTokenizer())

    @Test
    fun aNameIsFoundByItsWordsAndTheirLatinSpelling() {
        val name = tokenizer.indexTokens("Иван Петров", usernames = ["vanya"])

        assertTrue(tokenizer.matchesByTokens(name, "пет"))
        assertTrue(tokenizer.matchesByTokens(name, "iva pet"))
        assertTrue(tokenizer.matchesByTokens(name, "VAN"))
        assertFalse(tokenizer.matchesByTokens(name, "ivan sidorov"))
        assertFalse(tokenizer.matchesByTokens(name, ""))
    }

    @Test
    fun accentsAreStrippedAsIosDoes() {
        assertEquals(listOf("jose"), tokenizer.tokens("José", Combined))
        assertTrue(tokenizer.matchesByTokens(tokenizer.indexTokens("José García", usernames = []), "jose garc"))
    }
}
