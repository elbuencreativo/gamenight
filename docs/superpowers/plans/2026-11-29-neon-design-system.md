# Sistema Neón Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task (el usuario pidió trabajar en esta sesión, sin subagentes).

**Goal:** Aplicar el sistema de diseño "Neón" a la TV y al celular desde un módulo compartido, con transiciones y animaciones rehechas.

**Architecture:** Nuevo módulo Android `:design` (tokens + componentes Compose + specs de movimiento) del que dependen `:mobile` y `:tv`. Las pantallas reemplazan `Palette`/`Theme` locales por los tokens. Sin cambios de protocolo ni de reglas.

**Tech Stack:** Compose (BOM 2026.11.01), fuente Outfit variable (OFL) con `FontVariation`, `Modifier.blur` (API 31+).

**Spec:** `docs/superpowers/specs/2026-11-29-neon-design-system-design.md`

## Global Constraints

- Colores exactos de la spec (`#FF4FD8`, `#3EE0FF`, `#7C5CFF`, `#3DFFA8`, `#FF4F6A`, `#FFD166`, fondo `#140A33`/`#07071A`/`#021B2B`, texto `#F4F0FF`/`#A9A3C9`).
- TV: texto ≥ 24 sp salvo la tarjeta de Spotify (ya aprobada a 9–12 sp); totales ≥ 64 sp.
- Movimiento 250–600 ms con resortes suaves (`DampingRatioLowBouncy` como máximo); la ruleta (6,5 s) y el podio (8 s) conservan sus tiempos.
- `Modifier.blur` solo si `Build.VERSION.SDK_INT >= 31`.
- Versión resultante 0.4.0 (versionCode 6) en ambas apps.

## Review Focus

1. **Legibilidad en la TV a 3 m** con brillo y vidrio: los números deben conservar contraste (texto claro sobre vidrio oscuro). Verificar en Teatro leyendo la pantalla.
2. **Rendimiento en la Onn**: el destello del líder y la estela de la ruleta no deben recomponer toda la pantalla en cada cuadro (dibujar en `drawWithContent`/`graphicsLayer`).
3. **Pantallas no rediseñadas a mano en el celular** (Jugadores, Juegos, Historial, Ajustes) deben tomar el estilo vía `MaterialTheme` y seguir legibles.
4. **Transición con reconexión**: la superposición "Reconectando…" y el aviso de actualización no deben animarse con la pantalla ni quedar debajo.

---

### Task 1: Módulo `:design` (tokens, tipografía, componentes, movimiento)

**Files:** `settings.gradle.kts`, `design/build.gradle.kts`, `design/src/main/AndroidManifest.xml`, `design/src/main/res/font/outfit.ttf` (+ `design/OFL.txt`), `design/src/main/java/com/gamenight/design/{NeonColors.kt,NeonType.kt,NeonMotion.kt,Components.kt}`, test `design/src/test/java/com/gamenight/design/NeonTokensTest.kt`

**Produces:**
```kotlin
object Neon { val Bg0; val Bg1; val Bg2; val Glass; val GlassLine; val Text; val Muted; val Magenta; val Cyan; val Violet; val Gain; val Loss; val Gold
              val BackgroundBrush: Brush; val TitleGradient: Brush; val PrimaryGradient: Brush }
val OutfitFamily: FontFamily
fun deltaColor(delta: Int): Color          // >=0 Gain, <0 Loss
object NeonMotion { const val SHORT = 250; const val MEDIUM = 400; const val LONG = 600; fun <T> soft(): SpringSpec<T> }
@Composable fun NeonBackground(modifier, content)
@Composable fun GlassCard(modifier, glow: Boolean = false, shape = RoundedCornerShape(16.dp), content)   // glow: borde cian con destello animado
@Composable fun GradientText(text, size: TextUnit, modifier, weight = FontWeight.ExtraBold)
@Composable fun HaloAvatar(color: Long, emoji: String, size: Dp)
@Composable fun NeonPrimaryButton(text, onClick, modifier)
```
- [ ] Test que falla: `deltaColor(5) == Neon.Gain`, `deltaColor(-1) == Neon.Loss`, `deltaColor(0) == Neon.Gain`; `NeonMotion.SHORT < MEDIUM < LONG` y `LONG <= 600`.
- [ ] Ver fallar (`./gradlew :design:testDebugUnitTest`), implementar, ver pasar, commit.

### Task 2: Celular con Neón

**Files:** `mobile/build.gradle.kts` (dep `:design`), `mobile/.../ui/Theme.kt` (colorScheme y tipografía desde tokens; fondo `NeonBackground` en `Page`), `HomeScreen.kt` (título degradado, chip de vidrio, "Nueva noche" con `NeonPrimaryButton`), `ScoreboardScreen.kt` (tarjetas `GlassCard`, líder con `glow`, botones +/− en `Neon.Gain`/`Neon.Loss`, "Fin de la partida" principal), `RouletteScreen.kt`, `MatchEndScreen.kt`, `NightScreen.kt` (avatares `HaloAvatar`).
- [ ] Compila; pruebas existentes en verde; revisar en el celular del usuario tras publicar.

### Task 3: TV con Neón

**Files:** `tv/build.gradle.kts` (dep `:design`), borrar `tv/.../ui/Theme.kt` (`Palette`) y usar `Neon`; restilizar `WaitingScreen`, `NightIdleScreen`, `ScoreboardScreen` (filas `GlassCard`, líder `glow`, número que se enciende con `deltaColor`), `RouletteScreen` (rueda con halo y estela de luz), `PodiumScreen` (bloque del 1.º con degradado oro→magenta y luz desde abajo), `ChampionScreen` (nombre en degradado), `ReconnectOverlay`, `SpotifyCard` (vidrio), `PlayerChip` → `HaloAvatar`, `TvText` con `OutfitFamily`.
- [ ] Compila; pruebas de `:tv` en verde.

### Task 4: Transiciones entre pantallas de la TV

**Files:** `tv/.../ui/TvRoot.kt`, test `tv/src/test/java/com/gamenight/tv/ui/TransitionTest.kt`
**Produces:** `fun screenKey(ui: TvUiState): String` (tipo de pantalla estable: "waiting", "confirm", "night_idle", "roulette", "scoreboard", "podium", "champion").
- [ ] Test: misma clave para dos `Scoreboard` con puntajes distintos; claves distintas entre `Roulette` y `Scoreboard`; `Waiting` y `Confirming` distintas.
- [ ] `AnimatedContent(targetState = ui, contentKey = ::screenKey)`: entra con deslizamiento corto + escala 0,96→1 + fundido + desenfoque 12→0 dp (API 31+), sale con fundido y escala 1→1,02. La superposición de reconexión y el aviso de actualización quedan fuera del `AnimatedContent`. Esto reemplaza el `Crossfade` (y elimina el doble dibujado).

### Task 5: Verificar, publicar 0.4.0 y actualizar

- [ ] `./gradlew :shared:test :updater:testDebugUnitTest :design:testDebugUnitTest :mobile:testDebugUnitTest :tv:testDebugUnitTest` en verde.
- [ ] Versión 0.4.0 / 6, commit, push, `tools/publish_release.sh`.
- [ ] Teatro: aviso "⬆️ Versión 0.4.0 disponible · pulsa OK" (lo pulsa el usuario o yo por ADB si me lo pide); leer pantallas con uiautomator para verificar textos.
