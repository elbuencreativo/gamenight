package com.gamenight.tv.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.gamenight.design.Neon
import com.gamenight.design.OutfitFamily
import com.gamenight.design.SubtleGlass
import com.gamenight.design.ToolGlyph
import com.gamenight.design.ToolIcon
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.shared.rulesai.RulesBlock
import com.gamenight.shared.rulesai.Span
import com.gamenight.shared.rulesai.parseRulesText

/**
 * Reglas en grande: la pregunta arriba y la respuesta con la conclusión destacada, viñetas y negritas en champaña
 * (mismo formato que el celular), para que toda la mesa lea lo mismo.
 */
@Composable
fun RulesScreen(s: TvScreen.Rules) {
    Column(Modifier.fillMaxSize().padding(start = 40.dp, end = 40.dp, top = 64.dp, bottom = 40.dp)) {
        Row {
            ToolIcon(ToolGlyph.RULES, 22.dp)
            Spacer(Modifier.width(10.dp))
            BasicText(("Reglas" + if (s.game.isNotBlank()) " · ${s.game}" else "").uppercase(), style = TextStyle(color = Neon.Champagne,
                fontSize = 13.sp, letterSpacing = 0.28.em, fontFamily = OutfitFamily, fontWeight = FontWeight.Medium))
        }
        Spacer(Modifier.height(14.dp))
        if (s.question.isBlank()) {
            Spacer(Modifier.weight(1f))
            Text("Escribe tu pregunta en el celular", 30.sp, Neon.Text, FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            Text("La respuesta aparecerá aquí para que todos la lean.", 16.sp, Neon.Muted)
            Spacer(Modifier.weight(1.4f))
            return@Column
        }
        Text(s.question, 26.sp, Neon.Text, FontWeight.Medium, maxLines = 2)
        Spacer(Modifier.height(18.dp))
        val answer = s.answer
        val error = s.error
        when {
            s.loading -> {
                val pulse by rememberInfiniteTransition(label = "p").animateFloat(0.35f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "a")
                Text("Consultando las reglas…", 20.sp, Neon.ChampagneLight, modifier = Modifier.alpha(pulse))
            }
            answer != null -> AnswerCard(answer, s.sources, s.provider)
            error != null -> Text(error, 20.sp, Neon.Loss, maxLines = 2)
        }
    }
}

@Composable
private fun AnswerCard(answer: String, sources: List<String>, provider: String?) {
    val blocks = remember(answer) { parseRulesText(answer) }
    SubtleGlass(Modifier.fillMaxWidth(), corner = 16.dp) {
        Column(Modifier.padding(horizontal = 28.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            blocks.forEachIndexed { i, block ->
                val lead = i == 0 && block is RulesBlock.Paragraph
                when (block) {
                    is RulesBlock.Paragraph -> RichText(styled(block.spans), if (lead) 22.sp else 18.sp, if (lead) FontWeight.Medium else FontWeight.Normal)
                    is RulesBlock.Bullet -> Row {
                        Text(block.marker, 18.sp, Neon.Champagne, FontWeight.SemiBold, modifier = Modifier.width(28.dp))
                        RichText(styled(block.spans), 18.sp, FontWeight.Normal, Modifier.weight(1f))
                    }
                }
            }
            val note = when {
                sources.isNotEmpty() -> "Fuentes: " + sources.take(3).joinToString(" · ")
                provider != null -> "Sin fuentes: respuesta del conocimiento del modelo ($provider)"
                else -> null
            }
            note?.let { Text(it, 13.sp, Neon.Muted, modifier = Modifier.padding(top = 4.dp)) }
        }
    }
}

@Composable
private fun Text(text: String, size: TextUnit, color: Color, weight: FontWeight = FontWeight.Normal, maxLines: Int = 1, modifier: Modifier = Modifier) =
    BasicText(text, modifier, style = TextStyle(color = color, fontSize = size, fontWeight = weight, fontFamily = OutfitFamily,
        lineHeight = size * 1.3f), maxLines = maxLines, overflow = TextOverflow.Ellipsis)

@Composable
private fun RichText(text: AnnotatedString, size: TextUnit, weight: FontWeight, modifier: Modifier = Modifier) =
    BasicText(text, modifier, style = TextStyle(color = Neon.Text, fontSize = size, fontWeight = weight, fontFamily = OutfitFamily,
        lineHeight = size * 1.4f), maxLines = 4, overflow = TextOverflow.Ellipsis)

private fun styled(spans: List<Span>): AnnotatedString = buildAnnotatedString {
    spans.forEach { sp ->
        if (sp.bold) withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Neon.ChampagneLight)) { append(sp.text) } else append(sp.text)
    }
}
