package com.gamenight.shared.rulesai

import kotlin.test.Test
import kotlin.test.assertEquals

class RulesFormatTest {
    private fun b(t: String) = Span(t, bold = true)
    private fun n(t: String) = Span(t)

    @Test fun boldInsideParagraph() = assertEquals(
        listOf(RulesBlock.Paragraph(listOf(b("Sí"), n(", desde tu primer turno.")))),
        parseRulesText("**Sí**, desde tu primer turno."),
    )

    @Test fun bulletsWithDashStarOrDot() = assertEquals(
        listOf(RulesBlock.Paragraph(listOf(n("No."))), RulesBlock.Bullet(listOf(n("uno"))), RulesBlock.Bullet(listOf(n("dos"))), RulesBlock.Bullet(listOf(n("tres")))),
        parseRulesText("No.\n\n- uno\n* dos\n• tres"),
    )

    @Test fun numberedList_keepsNumber() = assertEquals(
        listOf(RulesBlock.Bullet(listOf(n("Tira")), marker = "1."), RulesBlock.Bullet(listOf(n("Mueve")), marker = "2.")),
        parseRulesText("1. Tira\n2) Mueve"),
    )

    @Test fun headingBecomesBoldParagraph() =
        assertEquals(listOf(RulesBlock.Paragraph(listOf(b("Comercio")))), parseRulesText("## Comercio"))

    @Test fun consecutiveLinesJoinIntoOneParagraph_blankLineSplits() = assertEquals(
        listOf(RulesBlock.Paragraph(listOf(n("a b"))), RulesBlock.Paragraph(listOf(n("c")))),
        parseRulesText("a\nb\n\nc"),
    )

    @Test fun unclosedBoldAndStrayStars_shownAsPlainText() =
        assertEquals(listOf(RulesBlock.Paragraph(listOf(n("Ojo con esto")))), parseRulesText("**Ojo con *esto*"))

    @Test fun blankText_isEmpty() = assertEquals(emptyList(), parseRulesText("  \n "))
}
