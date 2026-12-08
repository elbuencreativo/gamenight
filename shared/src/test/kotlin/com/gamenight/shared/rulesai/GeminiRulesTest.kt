package com.gamenight.shared.rulesai

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GeminiRulesTest {
    @Test fun request_hasGameQuestionSearchToolAndSpanishInstruction() {
        val body = Json.parseToJsonElement(buildRulesRequest("Catan", "¿Se puede comerciar en el primer turno?")).jsonObject
        val text = body["contents"]!!.jsonArray[0].jsonObject["parts"]!!.jsonArray[0].jsonObject["text"]!!.jsonPrimitive.content
        assertTrue("Catan" in text && "primer turno" in text)
        assertTrue(body["tools"]!!.jsonArray[0].jsonObject.containsKey("google_search"))
        val sys = body["system_instruction"]!!.jsonObject["parts"]!!.jsonArray[0].jsonObject["text"]!!.jsonPrimitive.content
        assertTrue("español" in sys)
    }

    @Test fun request_escapesQuotes() {
        val body = buildRulesRequest("Juego \"X\"", "línea 1\nlínea 2")
        assertTrue(Json.parseToJsonElement(body).jsonObject.isNotEmpty())
    }

    // Respuesta con la forma de generateContent + groundingMetadata (datos inventados).
    private val response = """{"candidates":[{"content":{"parts":[{"text":"Sí, "},{"text":"puedes comerciar desde tu primer turno."}],"role":"model"},
        "groundingMetadata":{"webSearchQueries":["catan comerciar primer turno"],
          "groundingChunks":[{"web":{"uri":"https://ejemplo.com/reglas","title":"ejemplo.com"}},{"web":{"uri":"https://otro.org/faq","title":"otro.org"}},{"web":{"uri":"https://ejemplo.com/reglas","title":"ejemplo.com"}}]}}]}"""

    @Test fun parse_joinsTextAndDedupesSources() {
        val a = parseRulesAnswer(response)!!
        assertEquals("Sí, puedes comerciar desde tu primer turno.", a.text)
        assertEquals(listOf(RuleSource("ejemplo.com", "https://ejemplo.com/reglas"), RuleSource("otro.org", "https://otro.org/faq")), a.sources)
    }

    @Test fun parse_withoutGrounding_hasNoSources() =
        assertEquals(emptyList(), parseRulesAnswer("""{"candidates":[{"content":{"parts":[{"text":"Hola"}]}}]}""")!!.sources)

    @Test fun parse_blockedOrBroken_isNull() {
        assertNull(parseRulesAnswer("""{"promptFeedback":{"blockReason":"SAFETY"}}"""))
        assertNull(parseRulesAnswer("<html>"))
    }

    @Test fun models_currentFlashFirst() = assertEquals("gemini-3.6-flash", GEMINI_MODELS.first())

    @Test fun instruction_doesNotInviteHouseRules() {
        assertTrue("No menciones reglas de la casa" in INSTRUCTION)
        assertTrue("si hay variantes o reglas de la casa comunes" !in INSTRUCTION)
    }

    @Test fun request_withoutSearch_hasNoToolsAndCarriesWebResults() {
        val results = listOf(WebResult("Reglamento", "https://a.com", "Solo con el jugador activo."))
        val body = Json.parseToJsonElement(buildRulesRequest("Catan", "¿Comerciar?", search = false, results = results)).jsonObject
        assertNull(body["tools"])
        assertTrue("Solo con el jugador activo." in body.toString())
        assertTrue("Resultados de búsqueda" in body.toString())
    }

    @Test fun answerWithoutGrounding_usesWebResultsAsSources() {
        val a = parseRulesAnswer("""{"candidates":[{"content":{"parts":[{"text":"Sí."}]}}]}""", listOf(WebResult("T", "https://a.com", "c")))!!
        assertEquals(listOf(RuleSource("T", "https://a.com")), a.sources)
    }
}
