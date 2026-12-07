package com.gamenight.mobile.rules

import com.gamenight.shared.rulesai.RulesAnswer
import com.gamenight.shared.rulesai.RulesProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

class RulesFallbackTest {
    private val geminiOk = RulesResult.Ok(RulesAnswer("g", emptyList()))
    private val groqOk = RulesResult.Ok(RulesAnswer("q", emptyList(), RulesProvider.GROQ))
    private val calls = mutableListOf<String>()
    private fun gemini(r: RulesResult): suspend (String) -> RulesResult = { calls += "gemini"; r }
    private val groq: suspend (String) -> RulesResult = { calls += "groq"; groqOk }

    @Test fun geminiOk_noGroqCall() = runTest {
        assertEquals(geminiOk, askWithFallback("gk", "qk", gemini(geminiOk), groq)); assertEquals(listOf("gemini"), calls)
    }

    @Test fun geminiQuota_fallsBackToGroq() = runTest {
        assertEquals(groqOk, askWithFallback("gk", "qk", gemini(RulesResult.Error("cuota", canFallBack = true)), groq))
    }

    @Test fun geminiBadKey_staysAsError() = runTest {
        assertIs<RulesResult.Error>(askWithFallback("gk", "qk", gemini(RulesResult.Error("clave")), groq)); assertEquals(listOf("gemini"), calls)
    }

    @Test fun quotaWithoutGroqKey_staysAsError() = runTest {
        assertIs<RulesResult.Error>(askWithFallback("gk", null, gemini(RulesResult.Error("cuota", canFallBack = true)), groq))
    }

    @Test fun noGeminiKey_usesGroq() = runTest {
        assertEquals(groqOk, askWithFallback(null, "qk", gemini(geminiOk), groq)); assertEquals(listOf("groq"), calls)
    }

    @Test fun noKeys_isError() = runTest { assertIs<RulesResult.Error>(askWithFallback(null, " ", gemini(geminiOk), groq)) }
}
