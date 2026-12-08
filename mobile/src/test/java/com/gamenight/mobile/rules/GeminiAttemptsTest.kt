package com.gamenight.mobile.rules

import com.gamenight.shared.rulesai.RulesAnswer
import com.gamenight.shared.rulesai.WebResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class GeminiAttemptsTest {
    private val ok = GeminiOutcome.Ok(RulesAnswer("a", emptyList()))
    private val web = listOf(WebResult("T", "https://a.com", "c"))
    private val calls = mutableListOf<String>()
    private var webCalls = 0
    private val fetchWeb: suspend () -> List<WebResult> = { webCalls++; web }

    private suspend fun run(searchAllowed: Boolean, onBlocked: () -> Unit = {}, answer: (String, Boolean) -> GeminiOutcome) =
        runGeminiAttempts(listOf("m1", "m2"), searchAllowed, onBlocked, fetchWeb) { m, search, results ->
            calls += "$m:${if (search) "search" else "plain"}:${results.size}"; answer(m, search)
        }

    @Test fun searchWorks_noTavilyNoPlain() = runTest {
        assertIs<RulesResult.Ok>(run(true) { _, _ -> ok }); assertEquals(listOf("m1:search:0"), calls); assertEquals(0, webCalls)
    }

    @Test fun searchBlocked_sameModelPlainWithWebResults() = runTest {
        var blocked = false
        assertIs<RulesResult.Ok>(run(true, { blocked = true }) { _, s -> if (s) GeminiOutcome.NoSearch else ok })
        assertEquals(listOf("m1:search:0", "m1:plain:1"), calls); assertTrue(blocked)
    }

    @Test fun searchKnownBlocked_goesStraightToPlain() = runTest {
        run(false) { _, _ -> ok }; assertEquals(listOf("m1:plain:1"), calls)
    }

    @Test fun busyModel_triesNextAndFetchesWebOnce() = runTest {
        assertIs<RulesResult.Ok>(run(false) { m, _ -> if (m == "m1") GeminiOutcome.Unavailable else ok })
        assertEquals(listOf("m1:plain:1", "m2:plain:1"), calls); assertEquals(1, webCalls)
    }

    @Test fun plainQuotaOnOneModel_triesNextModel() = runTest {
        assertIs<RulesResult.Ok>(run(false) { m, _ -> if (m == "m1") GeminiOutcome.Quota else ok })
        assertEquals(listOf("m1:plain:1", "m2:plain:1"), calls)
    }

    @Test fun plainQuotaEverywhere_errorThatFallsBack() = runTest {
        val r = run(false) { _, _ -> GeminiOutcome.Quota }
        assertIs<RulesResult.Error>(r); assertTrue(r.canFallBack)
    }

    @Test fun badKey_stopsWithoutFallback() = runTest {
        val r = run(true) { _, _ -> GeminiOutcome.Fatal("clave") }
        assertIs<RulesResult.Error>(r); assertEquals(false, r.canFallBack); assertEquals(1, calls.size)
    }

    @Test fun allUnavailable_fallsBack() = runTest {
        val r = run(false) { _, _ -> GeminiOutcome.Unavailable }
        assertIs<RulesResult.Error>(r); assertTrue(r.canFallBack)
    }
}
