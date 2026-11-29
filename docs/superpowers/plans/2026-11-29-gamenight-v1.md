# GameNight v1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Construir GameNight v1: app Android de control (celular) + app Google TV de visualización para noches de juegos de mesa, con ruleta de rotación justa, marcador, podios, campeón de la noche y tarjeta de Spotify en la TV.

**Architecture:** Un proyecto Gradle con tres módulos. `:shared` es Kotlin puro (modelo, reglas, rotación, protocolo) y concentra casi todas las pruebas. `:mobile` es la fuente de verdad (Room + `NightController`) y empuja `Snapshot`s por WebSocket. `:tv` es un servidor WebSocket en la red local que solo dibuja lo que recibe, más la tarjeta de Spotify portada de Vesper.

**Tech Stack:** Kotlin 2.3.21, AGP 9.5.2 (Kotlin integrado), Gradle 9.6.1, Jetpack Compose (BOM 2026.11.01), Compose for TV (`androidx.tv:tv-material`), kotlinx.serialization, kotlinx.coroutines 1.11.0, Ktor 3 (server CIO + websockets en TV, client OkHttp + websockets en celular), Room + KSP, Google code scanner (`play-services-code-scanner`), ZXing core (QR en TV), JUnit 4.13.2.

**Spec:** `docs/SPEC.md`

## Global Constraints

- minSdk 26 en `:mobile` y `:tv`; targetSdk 34; Java 17; compileSdk igual que Vesper (`release(37) { minorApiLevel = 1 }`).
- Paquetes: `com.gamenight.shared`, `com.gamenight.mobile` (applicationId `com.gamenight.mobile`), `com.gamenight.tv` (applicationId `com.gamenight.tv`).
- Toda la interfaz en español. Sin cuentas, sin nube, sin backend.
- Un solo celular controla; la TV no persiste partidas.
- WebSocket en el puerto **47800**; servicio NSD **`_gamenight._tcp`**; URI de emparejamiento **`gamenight://pair?host=IP&port=PUERTO&token=XXXX`**.
- `PROTOCOL_VERSION = 1`; JSON con discriminador `"type"`.
- Botones de puntos por defecto **[1, 5, 10]**; mantener presionado resta el mismo valor.
- TV: texto ≥ 24 sp, totales ≥ 64 sp, hasta 8 jugadores en una columna; podio visible **8 s**.
- La TV no emite sonido ni pide foco de audio por defecto. Si se activan sonidos: clips < 1,5 s, `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`, `USAGE_ASSISTANCE_SONIFICATION`.
- Spotify: scopes `user-read-playback-state user-read-currently-playing`; consulta cada 5 s; tarjeta 300 × 52 dp arriba a la derecha, solo en Reposo de la noche y Marcador; nunca interactiva; con logo de Spotify. GameNight usa **su propia autorización**, nunca el refresh token de Vesper.
- Compilar con `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`.
- Supuestos de las preguntas abiertas del spec (cambiables): nombre de trabajo "GameNight", instalación directa por ADB (no Play Store), lista de juegos vacía al inicio.
- Versiones sin número fijo arriba (Ktor, Room, KSP, tv-material, code scanner, ZXing, kotlinx.serialization): la última estable al implementar, compatible con Kotlin 2.3.21. Anótalas en `gradle/libs.versions.toml`.

## Review Focus

1. **El Wi-Fi se cae o el celular se bloquea a mitad de partida** → la TV mantiene la pantalla con "Reconectando…" y, al volver, lo primero que recibe es `Auth` y luego un `Snapshot` completo. Prueba en Task 9 (`reconnect_resendsAuthSettingsAndSnapshotFirst`).
2. **Se cierra la app del celular con una partida en curso** → al reabrir, "Continuar noche" restaura la partida en PLAYING con los mismos totales. Prueba en Task 5 (`restore_resumesPlayingMatchWithTotals`).
3. **Deshacer sin eventos, o después de terminar la partida** → no hace nada y no falla. Prueba en Task 5 (`undo_withNoEvents_isNoOp`, `undo_afterFinish_isNoOp`).
4. **Restar por debajo de 0 en un juego sin negativos y luego deshacer** → el total queda en 0 y deshacer vuelve exactamente al total anterior. Prueba en Task 1 (`clampedDelta_*`) y Task 5 (`undo_afterClampedSubtract_restoresPreviousTotal`).
5. **La TV recibe JSON inválido o de otra versión del protocolo** → lo ignora sin fallar; con versión distinta muestra "Actualiza GameNight en el celular y la TV". Prueba en Task 4 (`decode_garbage_returnsNull`) y Task 8 (`auth_withOtherProtocolVersion_isRejected`).

---

## File Structure

```
settings.gradle.kts, build.gradle.kts, gradle.properties, gradle/libs.versions.toml, gradlew (copiado de Vesper)
shared/src/main/kotlin/com/gamenight/shared/
  model/Models.kt          Player, GameTemplate, MatchRules, Night, Match, ScoreEvent, enums
  rules/Scoring.kt         clampedDelta, totals, placements, targetReached
  rules/Rotation.kt        effectiveStarts, baselineForNewcomer, fairCandidates, pickStarter
  rules/Standings.kt       nightStandings
  protocol/Messages.kt     Message (sealed), TvScreen (sealed), vistas, PROTOCOL_VERSION
  protocol/Codec.kt        GameNightJson, encode, decode
  protocol/Pairing.kt      PairInfo, parsePairUri, buildPairUri, backoffDelayMs
shared/src/test/kotlin/com/gamenight/shared/...   una clase de prueba por archivo
mobile/src/main/java/com/gamenight/mobile/
  domain/Store.kt          interfaz de persistencia
  domain/NightController.kt  estado de la app y operaciones
  domain/TvScreenMapper.kt   AppState -> TvScreen
  data/db/*                 Room: entidades, DAOs, GameNightDb, RoomStore
  link/TvLink.kt            cliente WebSocket con reconexión
  link/TvDiscovery.kt       NSD
  ui/...                    pantallas Compose (una por archivo)
  MainActivity.kt, GameNightApp.kt
mobile/src/test/java/com/gamenight/mobile/  FakeStore, NightControllerTest, TvScreenMapperTest, TvLinkTest
tv/src/main/java/com/gamenight/tv/
  pairing/PairingState.kt   token, código, verificación
  server/TvServer.kt        Ktor WebSocket + estado de UI
  server/NsdAdvertiser.kt
  ui/*.kt                   WaitingScreen, NightIdleScreen, ScoreboardScreen, RouletteScreen, PodiumScreen, ChampionScreen, Overlay, Theme
  ui/BurnIn.kt              burnInOffset, columnsFor
  audio/Sounds.kt
  spotify/Spotify.kt, spotify/SpotifyCard.kt   portados de Vesper
  TvActivity.kt
tv/src/test/java/com/gamenight/tv/  PairingStateTest, BurnInTest, SpotifyTest
tools/spotify_auth.py
```

---

### Task 1: Proyecto y reglas de puntaje

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `shared/build.gradle.kts`, `.gitignore`
- Copy: `gradlew`, `gradlew.bat`, `gradle/wrapper/*` desde `../TVLauncher/`
- Create: `shared/src/main/kotlin/com/gamenight/shared/model/Models.kt`, `shared/src/main/kotlin/com/gamenight/shared/rules/Scoring.kt`
- Test: `shared/src/test/kotlin/com/gamenight/shared/rules/ScoringTest.kt`

**Interfaces:**
- Produces:
```kotlin
// model/Models.kt (todas @Serializable)
enum class WinRule { HIGHEST, LOWEST }
enum class MatchStatus { SETUP, PLAYING, FINISHED }
data class Player(val id: String, val name: String, val color: Long, val emoji: String, val archived: Boolean = false)
data class GameTemplate(val id: String, val name: String, val emoji: String,
    val buttons: List<Int> = listOf(1, 5, 10), val winRule: WinRule = WinRule.HIGHEST,
    val targetScore: Int? = null, val allowNegative: Boolean = false)
data class MatchRules(val buttons: List<Int>, val winRule: WinRule, val targetScore: Int?, val allowNegative: Boolean)
fun GameTemplate.toRules(): MatchRules
data class Night(val id: String, val title: String, val startedAt: Long, val endedAt: Long? = null,
    val playerIds: List<String>, val startBaseline: Map<String, Int> = emptyMap())
data class Match(val id: String, val nightId: String, val templateId: String, val gameName: String, val gameEmoji: String,
    val rules: MatchRules, val playerIds: List<String>, val starterId: String? = null,
    val startedAt: Long, val endedAt: Long? = null, val status: MatchStatus = MatchStatus.SETUP)
data class ScoreEvent(val id: String, val matchId: String, val playerId: String, val delta: Int, val at: Long)
data class Placement(val playerId: String, val place: Int, val total: Int)

// rules/Scoring.kt
fun clampedDelta(current: Int, delta: Int, allowNegative: Boolean): Int
fun totals(playerIds: List<String>, events: List<ScoreEvent>): Map<String, Int>
fun placements(totals: Map<String, Int>, winRule: WinRule): List<Placement>
fun targetReached(totals: Map<String, Int>, target: Int?): Boolean
```
`Match.rules` es una copia de la plantilla al crear la partida: si la plantilla cambia después, la partida conserva sus botones (spec §12).

- [ ] **Step 1: Montar el proyecto**

Ejecuta `git init`. `settings.gradle.kts` incluye `:shared` (`:mobile` y `:tv` se agregan en sus tareas), con los mismos repositorios que Vesper. En la raíz declara con `apply false`: `com.android.application` 9.5.2, `org.jetbrains.kotlin.plugin.compose` 2.3.21, `org.jetbrains.kotlin.jvm` 2.3.21, `org.jetbrains.kotlin.plugin.serialization` 2.3.21 y `com.google.devtools.ksp`. `:shared` aplica `kotlin.jvm` + serialization, `jvmToolchain(17)`, y depende de `kotlinx-serialization-json`; para pruebas, `kotlin("test")` + JUnit 4. El `.gitignore` incluye `build/`, `.gradle/`, `local.properties`, `.idea/` y `*.jks`.

- [ ] **Step 2: Escribir la prueba que falla**

```kotlin
class ScoringTest {
    @Test fun clampedDelta_allowsNegativeWhenEnabled() = assertEquals(-5, clampedDelta(3, -5, allowNegative = true))
    @Test fun clampedDelta_stopsAtZeroWhenDisabled() = assertEquals(-3, clampedDelta(3, -5, allowNegative = false))
    @Test fun clampedDelta_atZeroSubtract_isZero() = assertEquals(0, clampedDelta(0, -1, allowNegative = false))
    @Test fun clampedDelta_positiveUnchanged() = assertEquals(10, clampedDelta(0, 10, allowNegative = false))

    @Test fun totals_sumsEventsAndIncludesPlayersWithoutEvents() {
        val ev = listOf(ScoreEvent("1","m","a",5,0), ScoreEvent("2","m","a",1,1), ScoreEvent("3","m","b",-2,2))
        assertEquals(mapOf("a" to 6, "b" to -2, "c" to 0), totals(listOf("a","b","c"), ev))
    }
    @Test fun placements_highest_sharesTiesWithCompetitionRanking() {
        val p = placements(mapOf("a" to 10, "b" to 10, "c" to 4), WinRule.HIGHEST)
        assertEquals(listOf(1, 1, 3), p.map { it.place })
        assertEquals("c", p.last().playerId)
    }
    @Test fun placements_lowest_lowestWins() =
        assertEquals("c", placements(mapOf("a" to 10, "b" to 7, "c" to 2), WinRule.LOWEST).first().playerId)
    @Test fun targetReached_nullTarget_false() = assertFalse(targetReached(mapOf("a" to 999), null))
    @Test fun targetReached_atOrAbove_true() = assertTrue(targetReached(mapOf("a" to 9, "b" to 10), 10))
}
```

- [ ] **Step 3: Ejecutar y verlo fallar**

Run: `./gradlew :shared:test`
Expected: FAIL (no compila: `clampedDelta` no existe)

- [ ] **Step 4: Implementar `Models.kt` y `Scoring.kt` con las firmas de arriba**

`clampedDelta`: si `!allowNegative` y `current + delta < 0`, devuelve `-current`. `placements` ordena según `winRule` (desempate estable por `playerId`) y asigna lugar con ranking de competencia (1, 1, 3).

- [ ] **Step 5: Ejecutar y verlo pasar**

Run: `./gradlew :shared:test`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat(shared): proyecto Gradle, modelo y reglas de puntaje"
```

---

### Task 2: Rotación justa

**Files:**
- Create: `shared/src/main/kotlin/com/gamenight/shared/rules/Rotation.kt`
- Test: `shared/src/test/kotlin/com/gamenight/shared/rules/RotationTest.kt`

**Interfaces:**
- Consumes: `Night.startBaseline`, `Match.starterId` (Task 1)
- Produces:
```kotlin
data class RouletteDraw(val candidates: List<String>, val excluded: List<String>)
/** starterHistory: starterId de las partidas FINISHED o PLAYING de la noche, en orden cronológico. */
fun effectiveStarts(nightPlayerIds: List<String>, starterHistory: List<String>, baseline: Map<String, Int>): Map<String, Int>
fun baselineForNewcomer(effective: Map<String, Int>): Int
fun fairCandidates(matchPlayerIds: List<String>, effective: Map<String, Int>, previousStarterId: String?): RouletteDraw
fun pickStarter(draw: RouletteDraw, random: kotlin.random.Random): String
```
Regla del spec §6: el conteo efectivo es inicios + baseline; los candidatos son los de conteo mínimo entre los jugadores de la partida; si quedan ≥ 2 y uno es el inicial anterior, se quita. `excluded` = jugadores de la partida que no son candidatos. Un solo jugador → único candidato. `baselineForNewcomer` = mínimo de `effective` (0 si está vacío).

- [ ] **Step 1: Escribir la prueba que falla**

```kotlin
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
        // b fue el anterior pero es el único con conteo mínimo en esta partida de dos
        val eff = mapOf("a" to 2, "b" to 1)
        assertEquals(listOf("b"), fairCandidates(listOf("a", "b"), eff, "b").candidates)
    }
    @Test fun singlePlayer_isOnlyCandidate() = assertEquals(listOf("a"), fairCandidates(listOf("a"), mapOf("a" to 3), "a").candidates)
    @Test fun pickStarter_returnsACandidate() {
        val d = RouletteDraw(listOf("b", "c"), listOf("a"))
        repeat(50) { assertTrue(pickStarter(d, kotlin.random.Random(it)) in d.candidates) }
    }
}
```

- [ ] **Step 2: Ejecutar y verlo fallar**

Run: `./gradlew :shared:test --tests '*RotationTest'`
Expected: FAIL (no compila)

- [ ] **Step 3: Implementar `Rotation.kt` con las firmas y la regla de arriba**

- [ ] **Step 4: Ejecutar y verlo pasar**

Run: `./gradlew :shared:test`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "feat(shared): ruleta con rotación justa"
```

---

### Task 3: Tabla de la noche

**Files:**
- Create: `shared/src/main/kotlin/com/gamenight/shared/rules/Standings.kt`
- Test: `shared/src/test/kotlin/com/gamenight/shared/rules/StandingsTest.kt`

**Interfaces:**
- Consumes: `Placement` (Task 1)
- Produces:
```kotlin
data class Standing(val playerId: String, val wins: Int, val podiums: Int, val placeSum: Int, val rank: Int)
fun nightStandings(nightPlayerIds: List<String>, finishedMatches: List<List<Placement>>): List<Standing>
fun List<Standing>.champions(): List<String>   // playerIds con rank == 1
```
Spec §7: victoria = lugar 1; podio = lugar ≤ 3; orden por victorias desc, podios desc, `placeSum` asc; el rango se comparte solo si los tres valores empatan (ranking de competencia). Jugadores sin partidas aparecen con 0/0/0.

- [ ] **Step 1: Escribir la prueba que falla**

```kotlin
class StandingsTest {
    private fun p(id: String, place: Int) = Placement(id, place, 0)
    @Test fun orderedByWinsThenPodiums() {
        val s = nightStandings(listOf("ana", "leo", "caro"), listOf(
            listOf(p("ana",1), p("leo",2), p("caro",3)),
            listOf(p("leo",1), p("ana",2), p("caro",3)),
            listOf(p("ana",1), p("caro",2), p("leo",3))))
        assertEquals(listOf("ana", "leo", "caro"), s.map { it.playerId })
        assertEquals(listOf(2, 1, 0), s.map { it.wins })
        assertEquals(listOf("ana"), s.champions())
    }
    @Test fun fullTie_sharesChampion() {
        val s = nightStandings(listOf("a", "b"), listOf(listOf(p("a",1), p("b",2)), listOf(p("b",1), p("a",2))))
        assertEquals(setOf("a", "b"), s.champions().toSet())
    }
    @Test fun tiedMatchPlaces_bothCountAsWins() {
        val s = nightStandings(listOf("a", "b", "c"), listOf(listOf(p("a",1), p("b",1), p("c",3))))
        assertEquals(1, s.first { it.playerId == "b" }.wins)
    }
    @Test fun playerWithoutMatches_listedWithZeros() {
        val s = nightStandings(listOf("a", "z"), listOf(listOf(p("a",1))))
        assertEquals(Standing("z", 0, 0, 0, 2), s.last())
    }
}
```

- [ ] **Step 2: Ejecutar y verlo fallar** — Run: `./gradlew :shared:test --tests '*StandingsTest'` · Expected: FAIL
- [ ] **Step 3: Implementar `Standings.kt`**
- [ ] **Step 4: Ejecutar y verlo pasar** — Run: `./gradlew :shared:test` · Expected: PASS
- [ ] **Step 5: Commit** — `git add -A && git commit -m "feat(shared): tabla y campeón de la noche"`

---

### Task 4: Protocolo, emparejamiento y reconexión (shared)

**Files:**
- Create: `shared/src/main/kotlin/com/gamenight/shared/protocol/Messages.kt`, `Codec.kt`, `Pairing.kt`
- Test: `shared/src/test/kotlin/com/gamenight/shared/protocol/CodecTest.kt`, `PairingTest.kt`

**Interfaces:**
- Consumes: `WinRule`, `Standing`, `Placement` (Tasks 1, 3)
- Produces:
```kotlin
const val PROTOCOL_VERSION = 1
const val DEFAULT_PORT = 47800
const val NSD_SERVICE_TYPE = "_gamenight._tcp"

@Serializable data class PlayerView(val id: String, val name: String, val color: Long, val emoji: String)
@Serializable data class ScoreRow(val player: PlayerView, val total: Int, val place: Int)
@Serializable data class StandingView(val player: PlayerView, val wins: Int, val podiums: Int, val rank: Int)
@Serializable data class PlacementView(val player: PlayerView, val place: Int, val total: Int)

@Serializable sealed interface TvScreen
  NightIdle(title: String, standings: List<StandingView>, lastMatch: String?)        // @SerialName("night_idle")
  Roulette(gameName: String, gameEmoji: String, players: List<PlayerView>, excluded: List<String>)  // "roulette"
  Scoreboard(gameName: String, gameEmoji: String, rows: List<ScoreRow>, target: Int?, winRule: WinRule) // "scoreboard"
  Podium(gameName: String, placements: List<PlacementView>)                          // "podium"
  Champion(title: String, standings: List<StandingView>, matchCount: Int, durationMinutes: Int) // "champion"

@Serializable sealed interface Message
  // celular -> TV
  Auth(protocolVersion: Int, phoneName: String, pairToken: String?, code: String?, deviceToken: String?) // "auth"
  Snapshot(screen: TvScreen)                         // "snapshot"
  RouletteSpin(winnerId: String)                     // "roulette_spin"
  ScoreChanged(playerId: String, delta: Int)         // "score_changed"
  LeadChanged(playerId: String)                      // "lead_changed"
  Settings(showSpotify: Boolean, soundsOn: Boolean)  // "settings"
  // TV -> celular
  Paired(deviceToken: String, tvName: String)        // "paired"
  Rejected(reason: RejectReason)                     // "rejected"
  AwaitingConfirmation                               // "awaiting_confirmation"
enum class RejectReason { BAD_CREDENTIALS, PROTOCOL_MISMATCH, DECLINED }

val GameNightJson: Json   // classDiscriminator = "type", ignoreUnknownKeys = true, encodeDefaults = true
fun encode(message: Message): String
fun decode(text: String): Message?   // null si no es JSON válido o tipo desconocido

data class PairInfo(val host: String, val port: Int, val token: String)
fun buildPairUri(info: PairInfo): String
fun parsePairUri(uri: String): PairInfo?
fun backoffDelayMs(attempt: Int): Long   // attempt 0,1,2,3,4,5... -> 1000,2000,4000,8000,10000,10000
```
Nota de diseño: el podio y el campeón viajan como `Snapshot` (pantallas), no como momentos, así una TV que se reconecta los vuelve a ver mientras sigan vigentes (spec §8).

- [ ] **Step 1: Escribir la prueba que falla**

```kotlin
class CodecTest {
    private val ana = PlayerView("a", "Ana", 0xFFE5484DL, "🦊")
    @Test fun roundTrip_everyMessage() {
        val all: List<Message> = listOf(
            Auth(1, "Pixel", "tok", null, null),
            Snapshot(TvScreen.Scoreboard("Catan", "🏝️", listOf(ScoreRow(ana, 7, 1)), 10, WinRule.HIGHEST)),
            Snapshot(TvScreen.Roulette("Uno", "🃏", listOf(ana), emptyList())),
            Snapshot(TvScreen.NightIdle("Sábado", listOf(StandingView(ana, 1, 1, 1)), "Catan")),
            Snapshot(TvScreen.Podium("Catan", listOf(PlacementView(ana, 1, 10)))),
            Snapshot(TvScreen.Champion("Sábado", emptyList(), 3, 130)),
            RouletteSpin("a"), ScoreChanged("a", -5), LeadChanged("a"), Settings(true, false),
            Paired("dev", "Sala"), Rejected(RejectReason.PROTOCOL_MISMATCH), AwaitingConfirmation)
        all.forEach { assertEquals(it, decode(encode(it))) }
    }
    @Test fun encode_usesTypeDiscriminator() = assertTrue(encode(RouletteSpin("a")).contains("\"type\":\"roulette_spin\""))
    @Test fun decode_garbage_returnsNull() { assertNull(decode("no json")); assertNull(decode("{\"type\":\"nope\"}")) }
    @Test fun decode_ignoresUnknownFields() = assertEquals(LeadChanged("a"), decode("{\"type\":\"lead_changed\",\"playerId\":\"a\",\"extra\":1}"))
}
class PairingTest {
    @Test fun pairUri_roundTrip() {
        val i = PairInfo("192.168.1.20", 47800, "abc_-123")
        assertEquals("gamenight://pair?host=192.168.1.20&port=47800&token=abc_-123", buildPairUri(i))
        assertEquals(i, parsePairUri(buildPairUri(i)))
    }
    @Test fun parsePairUri_rejectsOtherSchemesAndMissingParts() {
        assertNull(parsePairUri("https://pair?host=x&port=1&token=t"))
        assertNull(parsePairUri("gamenight://pair?host=x&token=t"))
        assertNull(parsePairUri("gamenight://pair?host=x&port=abc&token=t"))
    }
    @Test fun backoff_doublesAndCapsAt10s() =
        assertEquals(listOf(1000L, 2000L, 4000L, 8000L, 10000L, 10000L), (0..5).map(::backoffDelayMs))
}
```

- [ ] **Step 2: Ejecutar y verlo fallar** — Run: `./gradlew :shared:test` · Expected: FAIL (no compila)
- [ ] **Step 3: Implementar `Messages.kt`, `Codec.kt`, `Pairing.kt`** — `decode` envuelve `decodeFromString` en `runCatching`. `parsePairUri` parsea a mano (sin `android.net.Uri`, para que siga siendo JVM puro).
- [ ] **Step 4: Ejecutar y verlo pasar** — Run: `./gradlew :shared:test` · Expected: PASS
- [ ] **Step 5: Commit** — `git add -A && git commit -m "feat(shared): protocolo, URI de emparejamiento y backoff"`

---

### Task 5: Lógica de la app en el celular (`NightController`)

**Files:**
- Create: `mobile/build.gradle.kts` (+ incluir `:mobile` en settings), `mobile/src/main/AndroidManifest.xml`
- Create: `mobile/src/main/java/com/gamenight/mobile/domain/Store.kt`, `NightController.kt`, `TvScreenMapper.kt`
- Test: `mobile/src/test/java/com/gamenight/mobile/domain/FakeStore.kt`, `NightControllerTest.kt`, `TvScreenMapperTest.kt`

**Interfaces:**
- Consumes: todo `:shared` (Tasks 1–4)
- Produces:
```kotlin
interface Store {
    suspend fun players(): List<Player>;        suspend fun savePlayer(p: Player)
    suspend fun templates(): List<GameTemplate>; suspend fun saveTemplate(t: GameTemplate)
    suspend fun openNight(): Night?;             suspend fun saveNight(n: Night)
    suspend fun nights(): List<Night>            // historial, más reciente primero
    suspend fun matches(nightId: String): List<Match>; suspend fun saveMatch(m: Match)
    suspend fun events(matchId: String): List<ScoreEvent>
    suspend fun addEvent(e: ScoreEvent);         suspend fun deleteEvent(id: String)
}

data class AppState(
    val night: Night? = null,
    val players: Map<String, Player> = emptyMap(),
    val matches: List<Match> = emptyList(),          // de la noche abierta
    val current: Match? = null,                       // SETUP o PLAYING
    val draw: RouletteDraw? = null,
    val pendingStarterId: String? = null,             // resultado de la ruleta aún no confirmado
    val events: List<ScoreEvent> = emptyList(),       // de `current`
    val lastPodium: List<Placement>? = null,          // visible tras terminar una partida
    val showChampion: Boolean = false,
    val targetPrompt: Boolean = false,
)
sealed interface Moment { data class Spin(val winnerId: String) : Moment
    data class Score(val playerId: String, val delta: Int) : Moment
    data class Lead(val playerId: String) : Moment }

class NightController(store: Store, scope: CoroutineScope,
                      clock: () -> Long = System::currentTimeMillis,
                      random: Random = Random.Default, newId: () -> String = { UUID.randomUUID().toString() }) {
    val state: StateFlow<AppState>
    val moments: SharedFlow<Moment>
    suspend fun restore()                                         // carga la noche abierta y su partida en curso
    suspend fun startNight(title: String, playerIds: List<String>)
    suspend fun addPlayerToNight(playerId: String)                // usa baselineForNewcomer
    suspend fun newMatch(template: GameTemplate, playerIds: List<String>)   // SETUP + calcula draw
    suspend fun spin()                                            // pickStarter -> pendingStarterId, emite Spin
    suspend fun startMatch()                                      // fija starterId, PLAYING
    suspend fun addScore(playerId: String, delta: Int)            // clampedDelta; delta efectivo 0 -> no guarda
    suspend fun undo()
    fun dismissTargetPrompt()
    suspend fun finishMatch()                                     // FINISHED + lastPodium
    fun dismissPodium()
    suspend fun closeNight()                                      // endedAt + showChampion
    fun dismissChampion()
}
fun AppState.totals(): Map<String, Int>
fun AppState.standings(): List<Standing>

fun toTvScreen(state: AppState): TvScreen?    // null = sin noche abierta (la TV queda en su pantalla de espera)
```
Reglas del mapper (spec §5): `showChampion` → `Champion`; `lastPodium != null` → `Podium`; `current` en SETUP con `draw` → `Roulette` (excluded = `draw.excluded`); `current` en PLAYING → `Scoreboard` (filas ordenadas por `placements`); si no, `NightIdle` (`lastMatch` = nombre del último juego terminado). `addScore` emite `Score`, y además `Lead` cuando cambia el único jugador en primer lugar. Cuando se alcanza `rules.targetScore` (y no estaba alcanzado antes), activa `targetPrompt`. `durationMinutes` = (endedAt − startedAt) / 60000.

- [ ] **Step 1: Montar `:mobile`**

Plugins `com.android.application`, compose y serialization; namespace y applicationId `com.gamenight.mobile`; depende de `:shared`, Compose BOM, activity-compose, lifecycle-viewmodel-compose, coroutines. Para pruebas: JUnit, `kotlin("test")`, coroutines-test. `FakeStore` guarda todo en mapas en memoria.

- [ ] **Step 2: Escribir la prueba que falla**

```kotlin
class NightControllerTest {
    // helper: controller con FakeStore sembrado con ana/leo/caro y template catan (buttons [1,5,10], target 10)
    @Test fun newMatch_inNewNight_allCandidates_andSpinPicksOne()
    @Test fun startMatch_recordsStarter_andNextMatchExcludesThem()          // draw.excluded == [starter]
    @Test fun addScore_updatesTotals_andEmitsScoreMoment()
    @Test fun addScore_newSoleLeader_emitsLead()
    @Test fun addScore_tieForFirst_doesNotEmitLead()
    @Test fun addScore_reachingTarget_setsTargetPrompt_once()
    @Test fun addScore_clampedToZero_storesClampedDelta()                    // total 3, -5 -> evento -3
    @Test fun undo_afterClampedSubtract_restoresPreviousTotal()             // vuelve a 3
    @Test fun undo_withNoEvents_isNoOp()
    @Test fun undo_afterFinish_isNoOp()
    @Test fun finishMatch_setsPodium_withSharedPlaces()
    @Test fun templateChangedAfterStart_matchKeepsOriginalButtons()
    @Test fun addPlayerToNight_getsMinimumBaseline()
    @Test fun restore_resumesPlayingMatchWithTotals()                        // controller nuevo sobre el mismo FakeStore
    @Test fun closeNight_setsEndedAt_andShowChampion()
}
class TvScreenMapperTest {
    @Test fun noNight_null()
    @Test fun openNightNoMatch_nightIdle()
    @Test fun setupWithDraw_roulette_withExcluded()
    @Test fun playing_scoreboard_rowsOrderedByPlace_lowestRule()
    @Test fun lastPodium_takesPrecedenceOverIdle()
    @Test fun showChampion_takesPrecedence_andComputesDuration()            // 130 min
}
```
Cada prueba arma el estado con las llamadas públicas del controller y comprueba con `assertEquals` el campo que la prueba nombra. Usa `clock` fijo, `Random(0)` e ids secuenciales para que todo sea determinista.

- [ ] **Step 3: Ejecutar y verlo fallar** — Run: `./gradlew :mobile:testDebugUnitTest` · Expected: FAIL (no compila)
- [ ] **Step 4: Implementar `Store.kt`, `NightController.kt` y `TvScreenMapper.kt`** — `state` es un `MutableStateFlow`; cada operación escribe primero en `Store` y luego actualiza el estado; `moments` es un `MutableSharedFlow(extraBufferCapacity = 16)`.
- [ ] **Step 5: Ejecutar y verlo pasar** — Run: `./gradlew :mobile:testDebugUnitTest` · Expected: PASS
- [ ] **Step 6: Commit** — `git add -A && git commit -m "feat(mobile): NightController y mapeo a pantallas de TV"`

---

### Task 6: Persistencia con Room

**Files:**
- Create: `mobile/src/main/java/com/gamenight/mobile/data/db/Entities.kt`, `Daos.kt`, `GameNightDb.kt`, `RoomStore.kt`, `Converters.kt`
- Create: `mobile/src/main/java/com/gamenight/mobile/GameNightApp.kt` (Application con el `NightController` único)
- Test: `mobile/src/androidTest/java/com/gamenight/mobile/data/RoomStoreTest.kt`

**Interfaces:**
- Consumes: `Store` (Task 5)
- Produces: `class RoomStore(db: GameNightDb) : Store`; `GameNightApp.controller: NightController` (llama a `restore()` al crear la app).

Tablas: `players`, `templates`, `nights`, `matches`, `score_events` (índice en `matchId`). Las listas, los mapas y `MatchRules` se guardan como JSON con `GameNightJson` en un `TypeConverter`. Los jugadores nunca se borran: se archivan (`archived = true`; spec §12).

- [ ] **Step 1: Escribir la prueba instrumentada que falla** — `RoomStoreTest` con BD en memoria: `savePlayer` + `players()` round-trip; `saveMatch` conserva `rules` y `startBaseline`; `addEvent`/`deleteEvent`; `openNight()` devuelve solo la noche con `endedAt == null`.
- [ ] **Step 2: Ejecutar y verlo fallar** — Run: `./gradlew :mobile:connectedDebugAndroidTest` (emulador o celular conectado) · Expected: FAIL
- [ ] **Step 3: Implementar entidades, DAOs, `RoomStore` y `GameNightApp`**
- [ ] **Step 4: Ejecutar y verlo pasar** — mismo comando · Expected: PASS. Sin dispositivo: `./gradlew :mobile:assembleDebug` debe compilar y la prueba se corre en la Task 13.
- [ ] **Step 5: Commit** — `git add -A && git commit -m "feat(mobile): persistencia con Room"`

---

### Task 7: Pantallas del celular

**Files:**
- Create en `mobile/src/main/java/com/gamenight/mobile/ui/`: `Nav.kt`, `HomeScreen.kt`, `PlayersScreen.kt`, `TemplatesScreen.kt`, `NewNightScreen.kt`, `NightScreen.kt`, `NewMatchScreen.kt`, `RouletteScreen.kt`, `ScoreboardScreen.kt`, `MatchEndScreen.kt`, `HistoryScreen.kt`, `SettingsScreen.kt`, `Theme.kt`
- Create: `mobile/src/main/java/com/gamenight/mobile/MainActivity.kt`, `data/SettingsStore.kt` (DataStore: `showSpotify = true`, `soundsOn = false`, `haptics = true`, TV guardada)
- Test: `mobile/src/test/java/com/gamenight/mobile/ui/ScoreButtonsTest.kt`

**Interfaces:**
- Consumes: `GameNightApp.controller`, `AppState`, extensiones `totals()` / `standings()` (Task 5)
- Produces: `fun scoreDeltaFor(button: Int, longPress: Boolean): Int` en `ScoreboardScreen.kt` (pulsación larga → `-button`); `SettingsStore` con `Flow<AppSettings>` y `data class AppSettings(showSpotify: Boolean, soundsOn: Boolean, haptics: Boolean, tvName: String?, tvHost: String?, tvPort: Int?, deviceToken: String?)`.

Contenido de cada pantalla y textos: spec §4, puntos 1 a 9. Detalles fijos:
- **Marcador**: una fila por jugador (color, emoji, nombre, total grande); botones de `current.rules.buttons`; tocar el total abre el teclado con signo; "Deshacer · Ana +5" siempre visible; `FLAG_KEEP_SCREEN_ON` mientras `current?.status == PLAYING`; si `targetPrompt`, diálogo "¿{líder} ganó?" con Terminar / Seguir jugando.
- **Ruleta**: botón "Girar", resultado con vibración (si `haptics`) y botón "Empezar partida". "Volver a girar" en el menú.
- **Inicio**: "Continuar noche" si `state.night != null`; chip de estado de la TV (conectada / buscando / sin emparejar, desde `TvLink.status`, Task 9; hasta entonces muestra "sin emparejar").
- "Partida rápida" llama a `startNight("Partida rápida · <fecha>", jugadores elegidos)` y salta a Nueva partida.

- [ ] **Step 1: Escribir la prueba que falla**

```kotlin
class ScoreButtonsTest {
    @Test fun tap_adds() = assertEquals(5, scoreDeltaFor(5, longPress = false))
    @Test fun longPress_subtracts() = assertEquals(-10, scoreDeltaFor(10, longPress = true))
}
```
- [ ] **Step 2: Ejecutar y verlo fallar** — Run: `./gradlew :mobile:testDebugUnitTest --tests '*ScoreButtonsTest'` · Expected: FAIL
- [ ] **Step 3: Implementar las pantallas, la navegación y `SettingsStore`**
- [ ] **Step 4: Ejecutar pruebas y compilar** — Run: `./gradlew :mobile:testDebugUnitTest :mobile:assembleDebug` · Expected: PASS y APK generado
- [ ] **Step 5: Probar a mano en emulador o celular** — crear 3 jugadores y 1 juego, iniciar noche, girar, sumar, mantener presionado para restar, deshacer, terminar, cerrar la noche. Matar la app a mitad de partida y comprobar "Continuar noche" con los mismos totales.
- [ ] **Step 6: Commit** — `git add -A && git commit -m "feat(mobile): pantallas de la noche, marcador y ajustes"`

---

### Task 8: Servidor y emparejamiento en la TV

**Files:**
- Create: `tv/build.gradle.kts` (+ incluir `:tv` en settings), `tv/src/main/AndroidManifest.xml` (leanback launcher, banner, permisos `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`; `uses-feature android.software.leanback required=true`, `touchscreen required=false`)
- Create: `tv/src/main/java/com/gamenight/tv/pairing/PairingState.kt`, `server/TvServer.kt`, `server/NsdAdvertiser.kt`, `server/LocalAddress.kt`, `ui/WaitingScreen.kt`, `ui/Qr.kt`, `ui/Theme.kt`, `TvActivity.kt`
- Test: `tv/src/test/java/com/gamenight/tv/pairing/PairingStateTest.kt`

**Interfaces:**
- Consumes: `Message`, `encode/decode`, `buildPairUri`, `DEFAULT_PORT`, `NSD_SERVICE_TYPE`, `PROTOCOL_VERSION` (Task 4)
- Produces:
```kotlin
sealed interface AuthResult { data class Accepted(val deviceToken: String) : AuthResult
    data object NeedsConfirmation : AuthResult; data class Rejected(val reason: RejectReason) : AuthResult }
class PairingState(storedDeviceToken: String?, random: SecureRandom = SecureRandom()) {
    val pairToken: String      // 16 bytes base64url, se regenera tras cada emparejamiento
    val code: String           // 4 dígitos "0000".."9999", se regenera igual
    fun verify(auth: Auth): AuthResult
    fun confirmReplace(): String   // tras OK en el control: emite y guarda un deviceToken nuevo
    val deviceToken: String?
}

sealed interface TvUiState {
    data class Waiting(val pairUri: String, val code: String, val message: String? = null) : TvUiState
    data class Confirming(val phoneName: String) : TvUiState
    data class Showing(val screen: TvScreen, val connected: Boolean) : TvUiState
}
class TvServer(context: Context, scope: CoroutineScope) {
    val ui: StateFlow<TvUiState>
    val moments: SharedFlow<Message>          // RouletteSpin, ScoreChanged, LeadChanged
    val settings: StateFlow<Settings>         // default Settings(showSpotify = true, soundsOn = false)
    fun start(); fun stop()
    fun confirmReplace(accept: Boolean)
}
```
Reglas de `verify`: protocolo distinto → `Rejected(PROTOCOL_MISMATCH)` y la UI muestra "Actualiza GameNight en el celular y la TV". `deviceToken` igual al guardado → `Accepted` (mismo token). Sin celular guardado y (`pairToken` correcto o `code` correcto) → `Accepted` con token nuevo. Con celular guardado y credenciales nuevas válidas → `NeedsConfirmation`. Cualquier otro caso → `Rejected(BAD_CREDENTIALS)`. Un solo socket activo: si llega uno nuevo autenticado, se cierra el anterior. Al desconectarse el celular, `Showing.connected = false`, sin cambiar la pantalla. El `deviceToken` se guarda en DataStore de la TV. Ktor: `embeddedServer(CIO, port = DEFAULT_PORT)` con `install(WebSockets)` y la ruta `/ws`. En TV `OK` sobre `Confirming` llama a `confirmReplace(true)`; `Back` llama a `confirmReplace(false)`.

- [ ] **Step 1: Escribir la prueba que falla**

```kotlin
class PairingStateTest {
    private fun auth(pair: String? = null, code: String? = null, dev: String? = null, v: Int = PROTOCOL_VERSION) =
        Auth(v, "Pixel", pair, code, dev)
    @Test fun unpaired_correctQrToken_accepted() { val s = PairingState(null); assertIs<AuthResult.Accepted>(s.verify(auth(pair = s.pairToken))) }
    @Test fun unpaired_correctCode_accepted() { val s = PairingState(null); assertIs<AuthResult.Accepted>(s.verify(auth(code = s.code))) }
    @Test fun wrongCode_rejected() { val s = PairingState(null); assertEquals(AuthResult.Rejected(RejectReason.BAD_CREDENTIALS), s.verify(auth(code = "x"))) }
    @Test fun knownDevice_acceptedWithSameToken() = assertEquals(AuthResult.Accepted("dev1"), PairingState("dev1").verify(auth(dev = "dev1")))
    @Test fun paired_newPhoneWithValidCode_needsConfirmation() { val s = PairingState("dev1"); assertEquals(AuthResult.NeedsConfirmation, s.verify(auth(code = s.code))) }
    @Test fun confirmReplace_issuesNewTokenAndOldOneStopsWorking() {
        val s = PairingState("dev1"); val t = s.confirmReplace()
        assertNotEquals("dev1", t); assertIs<AuthResult.Rejected>(s.verify(auth(dev = "dev1")))
    }
    @Test fun auth_withOtherProtocolVersion_isRejected() =
        assertEquals(AuthResult.Rejected(RejectReason.PROTOCOL_MISMATCH), PairingState("dev1").verify(auth(dev = "dev1", v = 99)))
    @Test fun code_isFourDigits() = assertTrue(PairingState(null).code.matches(Regex("\\d{4}")))
}
```
- [ ] **Step 2: Ejecutar y verlo fallar** — Run: `./gradlew :tv:testDebugUnitTest` · Expected: FAIL
- [ ] **Step 3: Implementar `PairingState`, `TvServer`, `NsdAdvertiser`, `LocalAddress`, `WaitingScreen` (QR con ZXing + código grande + "Abre GameNight en tu celular") y `TvActivity`**
- [ ] **Step 4: Ejecutar y verlo pasar** — Run: `./gradlew :tv:testDebugUnitTest :tv:assembleDebug` · Expected: PASS
- [ ] **Step 5: Probar con `websocat`** — instala en la TV, conéctate con `websocat ws://IP_TV:47800/ws` y manda `{"type":"auth","protocolVersion":1,"phoneName":"mac","code":"<código en pantalla>"}`. Expected: respuesta `{"type":"paired",...}`; luego manda un `snapshot` de `night_idle` y la TV lo registra en el log (las pantallas llegan en la Task 10).
- [ ] **Step 6: Commit** — `git add -A && git commit -m "feat(tv): servidor WebSocket, NSD y emparejamiento"`

---

### Task 9: Enlace celular → TV

**Files:**
- Create: `mobile/src/main/java/com/gamenight/mobile/link/TvLink.kt`, `link/TvDiscovery.kt`, `link/Transport.kt`, `ui/PairScreen.kt`
- Modify: `GameNightApp.kt` (crea `TvLink` y lo conecta a `controller.state` / `controller.moments` / `SettingsStore`), `HomeScreen.kt` y `SettingsScreen.kt` (estado y emparejar)
- Test: `mobile/src/test/java/com/gamenight/mobile/link/TvLinkTest.kt`

**Interfaces:**
- Consumes: `NightController.state/moments`, `toTvScreen` (Task 5), `SettingsStore` (Task 7), `encode/decode`, `parsePairUri`, `backoffDelayMs` (Task 4)
- Produces:
```kotlin
interface Transport {   // abstrae el WebSocket de Ktor para probar sin red
    suspend fun connect(host: String, port: Int): Connection?
}
interface Connection { val incoming: Flow<String>; suspend fun send(text: String); suspend fun close() }

enum class LinkStatus { UNPAIRED, CONNECTING, CONNECTED, AWAITING_TV_CONFIRMATION, REJECTED }
class TvLink(transport: Transport, scope: CoroutineScope, delayFn: suspend (Long) -> Unit = ::delay) {
    val status: StateFlow<LinkStatus>
    fun pairWithUri(uri: String)                       // QR
    fun pairWithCode(host: String, port: Int, code: String)
    fun connectSaved(host: String, port: Int, deviceToken: String)
    fun publish(screen: TvScreen?, settings: Settings) // guarda lo último y lo envía si está conectado
    fun moment(m: Message)                             // se envía solo si está conectado; si no, se descarta
    val pairedEvents: SharedFlow<Paired>               // para guardar deviceToken y tvName en SettingsStore
}
class TvDiscovery(context: Context) { val tvs: StateFlow<List<FoundTv>>; fun start(); fun stop() }
data class FoundTv(val name: String, val host: String, val port: Int)
```
Orden al conectar o reconectar: `Auth` → (al recibir `Paired`) `Settings` → `Snapshot` con la última pantalla (si `screen != null`). Si falla la conexión, reintenta con `backoffDelayMs(attempt)` sin límite; el contador se reinicia tras un `Paired`. `Rejected(BAD_CREDENTIALS)` borra la TV guardada y pasa a `UNPAIRED`; `AwaitingConfirmation` → `AWAITING_TV_CONFIRMATION`. Para escanear se usa `GmsBarcodeScanning.getClient(context)` (code scanner de Google: no pide permiso de cámara).

- [ ] **Step 1: Escribir la prueba que falla**

```kotlin
class TvLinkTest {
    // FakeTransport: falla las N primeras conexiones; FakeConnection registra lo enviado y deja inyectar recibidos.
    @Test fun firstConnect_sendsAuthThenSettingsAndSnapshotAfterPaired()
    @Test fun reconnect_resendsAuthSettingsAndSnapshotFirst()            // cerrar la conexión -> nueva con orden [auth, settings, snapshot]
    @Test fun failingConnect_retriesWithBackoff()                        // delays registrados == [1000, 2000, 4000]
    @Test fun publishWhileDisconnected_sendsLatestOnlyOnReconnect()      // publica A y B desconectado -> solo B tras reconectar
    @Test fun momentWhileDisconnected_isDropped()
    @Test fun rejectedBadCredentials_goesUnpaired()
    @Test fun awaitingConfirmation_status()
}
```
Cada prueba usa `runTest`, `delayFn` registrador y comprueba la lista decodificada de mensajes enviados (`decode(it)!!::class`) o `status.value`.
- [ ] **Step 2: Ejecutar y verlo fallar** — Run: `./gradlew :mobile:testDebugUnitTest --tests '*TvLinkTest'` · Expected: FAIL
- [ ] **Step 3: Implementar `Transport` (Ktor client websockets), `TvLink`, `TvDiscovery` (NsdManager), `PairScreen` (lista de TVs encontradas + "Escanear QR" + diálogo de código) y el cableado en `GameNightApp`**
- [ ] **Step 4: Ejecutar y verlo pasar** — Run: `./gradlew :mobile:testDebugUnitTest` · Expected: PASS
- [ ] **Step 5: Probar con la TV real** — emparejar por QR, luego olvidar la TV y emparejar con el código; apagar el Wi-Fi del celular 20 s y volver a encenderlo: el estado vuelve a CONNECTED solo.
- [ ] **Step 6: Commit** — `git add -A && git commit -m "feat(mobile): enlace con la TV, descubrimiento y emparejamiento"`

---

### Task 10: Pantallas de la TV: reposo y marcador

**Files:**
- Create en `tv/src/main/java/com/gamenight/tv/ui/`: `TvRoot.kt`, `NightIdleScreen.kt`, `ScoreboardScreen.kt`, `ReconnectOverlay.kt`, `BurnIn.kt`, `PlayerChip.kt`
- Modify: `TvActivity.kt` (`FLAG_KEEP_SCREEN_ON`, monta `TvRoot(server)`)
- Test: `tv/src/test/java/com/gamenight/tv/ui/BurnInTest.kt`

**Interfaces:**
- Consumes: `TvServer.ui`, `TvServer.moments` (Task 8); `TvScreen.*` (Task 4)
- Produces:
```kotlin
fun columnsFor(playerCount: Int): Int                 // >8 -> 2, si no 1
fun burnInOffset(step: Int): IntOffset                 // ciclo de 8 posiciones dentro de ±4 px; step avanza cada 3 min
const val DIM_AFTER_MS = 10 * 60_000L                  // reposo de la noche sin cambios -> atenuar
@Composable fun TvRoot(server: TvServer)               // enruta TvUiState a cada pantalla; la tarjeta de Spotify se agrega en la Task 12
```
Comportamiento (spec §5): el reposo muestra título, tabla (victorias / podios) y la última partida. En el marcador, `ScoreChanged` anima el número contando y muestra un "+5" flotante unos 1,2 s; `LeadChanged` hace subir la fila y muestra el aviso "¡{nombre} toma el liderato!" unos 2,5 s; con meta, "a N puntos de ganar" para el líder (`target − total`, solo si `winRule == HIGHEST`). `ReconnectOverlay` ("Reconectando…") aparece abajo sobre la pantalla actual cuando `connected == false`. Atenuar el reposo: capa negra al 40 % tras `DIM_AFTER_MS` sin un `Snapshot` nuevo.

- [ ] **Step 1: Escribir la prueba que falla**

```kotlin
class BurnInTest {
    @Test fun columns() { assertEquals(1, columnsFor(8)); assertEquals(2, columnsFor(9)) }
    @Test fun offsetsStayWithin4px_andCycle() {
        (0 until 16).map(::burnInOffset).forEach { assertTrue(abs(it.x) <= 4 && abs(it.y) <= 4) }
        assertEquals(burnInOffset(0), burnInOffset(8))
        assertEquals(8, (0 until 8).map(::burnInOffset).toSet().size)
    }
}
```
- [ ] **Step 2: Ejecutar y verlo fallar** — Run: `./gradlew :tv:testDebugUnitTest --tests '*BurnInTest'` · Expected: FAIL
- [ ] **Step 3: Implementar `BurnIn.kt`, `TvRoot`, `NightIdleScreen`, `ScoreboardScreen`, `ReconnectOverlay` y `PlayerChip`** — respeta los tamaños mínimos de las restricciones globales.
- [ ] **Step 4: Ejecutar y verlo pasar** — Run: `./gradlew :tv:testDebugUnitTest :tv:assembleDebug` · Expected: PASS
- [ ] **Step 5: Probar a mano con el celular** — sumar puntos y ver la animación y el cambio de líder; probar con 9 jugadores (dos columnas); apagar el Wi-Fi del celular y ver "Reconectando…".
- [ ] **Step 6: Commit** — `git add -A && git commit -m "feat(tv): reposo de la noche, marcador y protección de pantalla"`

---

### Task 11: Ruleta, podio, campeón y sonidos

**Files:**
- Create: `tv/src/main/java/com/gamenight/tv/ui/RouletteScreen.kt`, `PodiumScreen.kt`, `ChampionScreen.kt`, `Confetti.kt`, `tv/src/main/java/com/gamenight/tv/audio/Sounds.kt`, `tv/src/main/res/raw/spin.ogg`, `podium.ogg`, `champion.ogg`
- Modify: `TvRoot.kt`, `mobile/.../domain/NightController.kt` (cerrar el podio solo a los 8 s → `dismissPodium()`), `mobile/.../ui/RouletteScreen.kt` (vibración)
- Test: `tv/src/test/java/com/gamenight/tv/ui/RouletteMathTest.kt`, añadir `podium_autoDismissAfter8s` a `NightControllerTest`

**Interfaces:**
- Consumes: `TvScreen.Roulette/Podium/Champion`, `RouletteSpin` (Task 4); `TvServer.settings` (Task 8)
- Produces:
```kotlin
/** Ángulo final (grados, ≥ 4 vueltas completas) para que la flecha de arriba quede en el centro del sector del ganador. */
fun rouletteTargetAngle(players: List<String>, winnerId: String, turns: Int = 5): Float
class Sounds(context: Context) { fun play(clip: Clip, enabled: Boolean); fun release() }
enum class Clip { SPIN, PODIUM, CHAMPION }
const val PODIUM_DURATION_MS = 8_000L
```
`Sounds.play` no hace nada si `enabled == false`. Si está activo, pide `AudioFocusRequest(AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)` con `AudioAttributes(USAGE_ASSISTANCE_SONIFICATION)`, reproduce con `SoundPool` y suelta el foco al terminar. Los clips duran menos de 1,5 s y deben tener una licencia que permita usarlos (CC0 o creados a mano). La ruleta dibuja sectores con el color y el emoji de cada jugador; los `excluded` van atenuados al 35 %. Gira con `Animatable` y una curva que desacelera unos 4 s, termina con zoom al sector y muestra "¡Empieza {nombre}!". El celular vibra al recibir el resultado de `spin()` si `haptics`. El podio dura `PODIUM_DURATION_MS`, con confeti en Canvas (≤ 120 partículas, por rendimiento en la Onn). El campeón muestra trofeo, tabla final y "{n} partidas · {h} h {m} min".

- [ ] **Step 1: Escribir la prueba que falla**

```kotlin
class RouletteMathTest {
    @Test fun lands_onWinnerSectorCenter() {
        // 90° por sector, sector 0 empieza arriba y avanza en sentido horario; la rueda gira en sentido horario.
        // Centro de "c" = 2*90+45 = 225°, así que la rueda debe quedar girada 360-225 = 135°.
        val ps = listOf("a", "b", "c", "d")
        val angle = rouletteTargetAngle(ps, "c", turns = 5)
        assertEquals(135f, ((angle % 360f) + 360f) % 360f, 0.01f)
        assertTrue(angle >= 5 * 360f)
    }
}
```
Y en `NightControllerTest`: `podium_autoDismissAfter8s`, que tras `finishMatch()` avanza el tiempo virtual 8 000 ms y comprueba `lastPodium == null`.
- [ ] **Step 2: Ejecutar y verlo fallar** — Run: `./gradlew :tv:testDebugUnitTest :mobile:testDebugUnitTest` · Expected: FAIL
- [ ] **Step 3: Implementar la ruleta, el podio, el campeón, `Confetti`, `Sounds`, el cierre automático del podio y la vibración**
- [ ] **Step 4: Ejecutar y verlo pasar** — mismo comando · Expected: PASS
- [ ] **Step 5: Probar a mano** — girar con 2 y con 6 jugadores (los excluidos atenuados); terminar una partida y ver el podio 8 s; cerrar la noche y ver al campeón; con Spotify sonando, activar sonidos y comprobar que la música baja un instante y vuelve sola, y que con sonidos apagados la música no se toca.
- [ ] **Step 6: Commit** — `git add -A && git commit -m "feat(tv): ruleta, podio, campeón y sonidos opcionales"`

---

### Task 12: Tarjeta "Sonando" de Spotify

**Files:**
- Create: `tv/src/main/java/com/gamenight/tv/spotify/Spotify.kt` (copia de `../TVLauncher/app/src/main/java/com/minimal/tvlauncher/data/Spotify.kt`), `spotify/SpotifyCard.kt` (adaptada de `.../ui/SpotifyCard.kt`), `tv/src/main/res/drawable/ic_spotify.xml`
- Create: `tools/spotify_auth.py` (copia de `../TVLauncher/tools/spotify_auth.py`)
- Modify: `TvRoot.kt`, `tv/build.gradle.kts` (`testImplementation("org.json:json:20240303")`, `unitTests.isReturnDefaultValues = true`)
- Test: `tv/src/test/java/com/gamenight/tv/spotify/SpotifyTest.kt` (copia de `../TVLauncher/app/src/test/java/com/minimal/tvlauncher/SpotifyTest.kt`)

**Interfaces:**
- Consumes: `TvServer.settings.showSpotify` (Task 8), `TvUiState` (Task 8)
- Produces: `SpotifyRepository(context)`, `suspend fun nowPlaying(): SpotifyInfo?` (igual que en Vesper); `@Composable fun SpotifyCard(repo: SpotifyRepository, modifier: Modifier)` (siempre no interactiva); `fun spotifyCardVisible(ui: TvUiState, showSpotify: Boolean): Boolean`.

Cambios respecto a Vesper:
- Paquete `com.gamenight.tv.spotify`.
- Quitar el `CompositionLocal`; el repositorio se pasa como parámetro.
- La tarjeta pierde la rama interactiva y el `FocusTile`.
- Para la carátula usa un cargador simple (`HttpURLConnection` + `BitmapFactory`, con caché LRU de 8 entradas) en lugar de `LocalPosterLoader`.
- Agrega el logo de Spotify (16 dp) en la línea de estado.
- Paleta propia de GameNight.

`spotify_auth.py`: cambia la salida a `~/.gamenight/spotify.json` y la ruta de `adb push` del docstring a `/sdcard/Android/data/com.gamenight.tv/files/spotify.json`.

`spotifyCardVisible`: es `true` solo si `showSpotify` y `ui` es `Showing` con `NightIdle` o `Scoreboard`. Entra y sale con un fundido de 400 ms. La tarjeta sigue sin dibujar nada si `nowPlaying()` devuelve null.

- [ ] **Step 1: Copiar `SpotifyTest.kt`, cambiar el paquete y añadir la prueba de visibilidad que falla**

```kotlin
class SpotifyVisibilityTest {
    private val idle = TvUiState.Showing(TvScreen.NightIdle("S", emptyList(), null), connected = true)
    @Test fun idleAndScoreboard_visible() = assertTrue(spotifyCardVisible(idle, showSpotify = true))
    @Test fun disabled_hidden() = assertFalse(spotifyCardVisible(idle, showSpotify = false))
    @Test fun roulettePodiumChampion_hidden() {
        listOf(TvScreen.Roulette("U", "🃏", emptyList(), emptyList()), TvScreen.Podium("U", emptyList()), TvScreen.Champion("S", emptyList(), 1, 1))
            .forEach { assertFalse(spotifyCardVisible(TvUiState.Showing(it, true), true)) }
    }
    @Test fun waiting_hidden() = assertFalse(spotifyCardVisible(TvUiState.Waiting("u", "1234"), true))
}
```
- [ ] **Step 2: Ejecutar y verlo fallar** — Run: `./gradlew :tv:testDebugUnitTest` · Expected: FAIL
- [ ] **Step 3: Portar `Spotify.kt` y `SpotifyCard.kt`, agregar `spotifyCardVisible` y el logo, y montar la tarjeta en `TvRoot`** (arriba a la derecha, 300 × 52 dp, `padding(end = 48.dp, top = 21.dp)`)
- [ ] **Step 4: Ejecutar y verlo pasar** — mismo comando · Expected: PASS (incluye las pruebas portadas de Vesper)
- [ ] **Step 5: Autorizar y probar en la TV**

```bash
python3 tools/spotify_auth.py <CLIENT_ID_DE_VESPER>
adb -s IP:PUERTO push ~/.gamenight/spotify.json /sdcard/Android/data/com.gamenight.tv/files/spotify.json
```
Expected: con música sonando, la tarjeta aparece en el reposo y el marcador, se oculta en la ruleta, el podio y el campeón, y al desactivarla desde el celular desaparece. Vesper sigue mostrando su propia tarjeta (sus tokens no se tocaron).
- [ ] **Step 6: Commit** — `git add -A && git commit -m "feat(tv): tarjeta Sonando de Spotify portada de Vesper"`

---

### Task 13: Verificación en dispositivos

**Files:**
- Create: `README.md` (compilar, instalar por ADB en la TV y el celular, autorizar Spotify, ejecutar pruebas)

- [ ] **Step 1: Pruebas completas** — Run: `./gradlew :shared:test :mobile:testDebugUnitTest :tv:testDebugUnitTest` · Expected: PASS
- [ ] **Step 2: Prueba instrumentada de Room** (si no se corrió en la Task 6) — Run: `./gradlew :mobile:connectedDebugAndroidTest` · Expected: PASS
- [ ] **Step 3: Instalar** — `./gradlew :tv:assembleRelease :mobile:assembleRelease`; `adb -s IP_TV:PUERTO install -r tv/build/outputs/apk/release/tv-release.apk`; instala el de mobile en el celular.
- [ ] **Step 4: Recorrer la lista en la Onn 4K (spec §13)** y anotar el resultado de cada punto en el README:
  - Emparejar por QR y por código.
  - Reconexión tras 20 s sin Wi-Fi: la pantalla se mantiene, aparece "Reconectando…" y luego vuelve sola.
  - Convivencia con Spotify, en los dos casos: Spotify Connect desde el celular y la app de Spotify de la TV en segundo plano. La música no se corta con la app abierta ni con sonidos apagados.
  - Legibilidad a 3 m con 4 y 9 jugadores.
  - La ruleta y el confeti se ven fluidos a 1080p.
  - Matar la app del celular a mitad de partida → "Continuar noche".
  - Un segundo celular intenta emparejarse → la TV pregunta "¿Cambiar de celular?".
- [ ] **Step 5: Commit** — `git add -A && git commit -m "docs: README y verificación en dispositivos"`
