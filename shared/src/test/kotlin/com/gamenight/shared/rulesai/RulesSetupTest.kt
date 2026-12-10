package com.gamenight.shared.rulesai

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesSetupTest {
    @Test fun allKeys_noWarning() = assertNull(rulesSetup(gemini = true, groq = true, tavily = true))

    @Test fun noAiKey_blocksAsking() {
        val s = rulesSetup(gemini = false, groq = false, tavily = true)!!
        assertFalse(s.canAsk)
        assertEquals(listOf(RulesApi.GEMINI, RulesApi.GROQ), s.missing)
        assertTrue("necesarias" in s.title)
    }

    @Test fun onlyGroq_warnsNoGoogleAndNoSources() {
        val s = rulesSetup(gemini = false, groq = true, tavily = false)!!
        assertTrue(s.canAsk)
        assertEquals(listOf(RulesApi.GEMINI, RulesApi.TAVILY), s.missing)
        assertTrue("sin fuentes" in s.detail)
    }

    @Test fun noGroq_warnsNoBackup() = assertEquals(listOf(RulesApi.GROQ), rulesSetup(gemini = true, groq = false, tavily = true)!!.missing)

    @Test fun noTavily_warnsMemoryAnswers() {
        val s = rulesSetup(gemini = true, groq = true, tavily = false)!!
        assertEquals("Falta conectar Tavily", s.title)
        assertTrue(s.canAsk)
    }

    @Test fun signupLinksAreHttps() = RulesApi.entries.forEach { assertTrue(it.signupUrl.startsWith("https://")) }
}

class GoogleAiUrlTest {
    @Test fun buildsAiModeSearchWithEncodedQuery() {
        val url = googleAiUrl(" Catan ", " ¿Puedo comerciar & construir? ")
        assertTrue(url.startsWith("https://www.google.com/search?udm=50&q="))
        val q = java.net.URLDecoder.decode(url.substringAfter("&q="), "UTF-8")
        assertEquals("Reglas oficiales del juego de mesa \"Catan\": ¿Puedo comerciar & construir?", q)
        assertFalse(" " in url || "&construir" in url)
    }
}
