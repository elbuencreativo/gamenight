package com.gamenight.shared.rulesai

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GroqRulesTest {
    @Test fun request_isOpenAiChatWithSpanishSystemAndModel() {
        val body = Json.parseToJsonElement(buildGroqRequest("Catan", "¿Puedo comerciar?", GROQ_MODELS.first())).jsonObject
        assertEquals("openai/gpt-oss-120b", body["model"]!!.jsonPrimitive.content)
        // Razonar más a fondo corrigió respuestas que alucinaba; con margen de tokens para no quedar vacía.
        assertEquals("high", body["reasoning_effort"]!!.jsonPrimitive.content)
        val retry = Json.parseToJsonElement(buildGroqRequest("Catan", "¿Puedo comerciar?", GROQ_MODELS.first(), effort = "medium")).jsonObject
        assertEquals("medium", retry["reasoning_effort"]!!.jsonPrimitive.content)
        assertEquals(listOf("high", "medium"), GROQ_EFFORTS)
        assertEquals("6000", body["max_completion_tokens"]!!.jsonPrimitive.content)
        val msgs = body["messages"]!!.jsonArray
        assertEquals("system", msgs[0].jsonObject["role"]!!.jsonPrimitive.content)
        assertTrue("Spanish" in msgs[0].jsonObject["content"]!!.jsonPrimitive.content)
        assertTrue("Catan" in msgs[1].jsonObject["content"]!!.jsonPrimitive.content)
    }

    @Test fun parse_contentWithoutSources_markedGroq() {
        val a = parseGroqAnswer("""{"choices":[{"message":{"role":"assistant","content":"  Sí, desde tu primer turno.  "}}]}""")!!
        assertEquals("Sí, desde tu primer turno.", a.text)
        assertTrue(a.sources.isEmpty())
        assertEquals(RulesProvider.GROQ, a.provider)
    }

    @Test fun parse_emptyOrBroken_isNull() {
        assertNull(parseGroqAnswer("""{"choices":[{"message":{"content":""}}]}"""))
        assertNull(parseGroqAnswer("nope"))
    }

    @Test fun geminiAnswer_markedGemini() =
        assertEquals(RulesProvider.GEMINI, parseRulesAnswer("""{"candidates":[{"content":{"parts":[{"text":"Hola"}]}}]}""")!!.provider)
}
