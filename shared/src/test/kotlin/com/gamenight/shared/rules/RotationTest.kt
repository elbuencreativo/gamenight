package com.gamenight.shared.rules

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RotationTest {
    private val abc = listOf("a", "b", "c")

    @Test fun newNight_everyoneIsCandidate() {
        val d = fairCandidates(abc, effectiveStarts(abc, emptyList(), emptyMap()), null)
        assertEquals(abc.toSet(), d.candidates.toSet()); assertTrue(d.excluded.isEmpty())
    }

    @Test fun afterOneStart_starterExcluded() {
        val d = fairCandidates(abc, effectiveStarts(abc, listOf("a"), emptyMap()), "a")
        assertEquals(setOf("b", "c"), d.candidates.toSet()); assertEquals(listOf("a"), d.excluded)
    }

    @Test fun fullRound_previousStarterCannotRepeat() {
        val d = fairCandidates(abc, effectiveStarts(abc, listOf("a", "b", "c"), emptyMap()), "c")
        assertEquals(setOf("a", "b"), d.candidates.toSet())
    }

    @Test fun twoPlayers_alternate() {
        val ab = listOf("a", "b")
        assertEquals(listOf("b"), fairCandidates(ab, effectiveStarts(ab, listOf("a"), emptyMap()), "a").candidates)
        assertEquals(listOf("a"), fairCandidates(ab, effectiveStarts(ab, listOf("a", "b"), emptyMap()), "b").candidates)
    }

    @Test fun lateJoiner_getsMinimumBaseline_noPriority() {
        val eff = effectiveStarts(abc, listOf("a", "b", "c"), emptyMap())
        val base = baselineForNewcomer(eff)
        assertEquals(1, base)
        val withD = effectiveStarts(abc + "d", listOf("a", "b", "c"), mapOf("d" to base))
        assertEquals(setOf("a", "b", "d"), fairCandidates(abc + "d", withD, "c").candidates.toSet())
    }

    @Test fun subsetMatch_onlyCountsMatchPlayers() {
        val eff = effectiveStarts(abc, listOf("a", "b"), emptyMap())
        assertEquals(listOf("c"), fairCandidates(listOf("a", "c"), eff, "b").candidates)
    }

    @Test fun singleMinimumIsPreviousStarter_stillCandidate() {
        val eff = mapOf("a" to 2, "b" to 1)
        assertEquals(listOf("b"), fairCandidates(listOf("a", "b"), eff, "b").candidates)
    }

    @Test fun singlePlayer_isOnlyCandidate() =
        assertEquals(listOf("a"), fairCandidates(listOf("a"), mapOf("a" to 3), "a").candidates)

    @Test fun pickStarter_returnsACandidate() {
        val d = RouletteDraw(listOf("b", "c"), listOf("a"))
        repeat(50) { assertTrue(pickStarter(d, Random(it)) in d.candidates) }
    }
}
