package com.gamenight.shared.rulesai

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class TavilyTest {
    @Test fun query_combinesGameAndQuestion() =
        assertEquals("\"Catan\" board game rules: ¿Puedo comerciar en el primer turno?", tavilyQuery(" Catan ", " ¿Puedo comerciar en el primer turno? "))

    @Test fun request_basicSearchFiveResults() {
        val body = Json.parseToJsonElement(buildTavilyRequest("Catan reglas")).jsonObject
        assertEquals("Catan reglas", body["query"]!!.jsonPrimitive.content)
        assertEquals("basic", body["search_depth"]!!.jsonPrimitive.content)
        assertEquals(5, body["max_results"]!!.jsonPrimitive.int)
    }

    @Test fun parse_resultsTrimmedAndCapped() {
        val long = "x".repeat(2000)
        val r = parseTavilyResults("""{"results":[{"title":"Reglamento","url":"https://a.com/r","content":"$long"},{"url":"https://b.com","content":"c"},{"title":"sin url","content":"z"}]}""")
        assertEquals(2, r.size)
        assertEquals("Reglamento", r[0].title)
        assertEquals(WEB_SNIPPET_MAX, r[0].content.length)
        assertEquals("https://b.com", r[1].title)
    }

    @Test fun parse_broken_isEmpty() = assertTrue(parseTavilyResults("nope").isEmpty())

    @Test fun groqRequest_withResults_includesSnippetsAndAsksToUseThem() {
        val results = listOf(WebResult("Reglamento Catan", "https://a.com", "Puedes comerciar en tu turno."))
        val body = Json.parseToJsonElement(buildGroqRequest("Catan", "¿Comerciar?", GROQ_MODELS.first(), results)).jsonObject
        val text = body.toString()
        assertTrue("Puedes comerciar en tu turno." in text)
        assertTrue("Web search results" in text)
        assertTrue("You have no internet access" !in text)
    }

    @Test fun answerWithResults_carriesThemAsSources() {
        val a = parseGroqAnswer("""{"choices":[{"message":{"content":"Sí."}}]}""", listOf(WebResult("T", "https://a.com", "c")))!!
        assertEquals(listOf(RuleSource("T", "https://a.com")), a.sources)
        assertEquals(RulesProvider.GROQ, a.provider)
    }
}
