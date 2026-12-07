# GameNight

![GameNight](branding/gamenight-banner.png)

Caja de herramientas para la mesa de juegos: el **celular** (Android) controla y la **TV** (Google TV, "Teatro") lo muestra en grande. Seis herramientas:

- **Contador de puntos:** jugadores con nombre, color y puntaje inicial; +1 +2 +5 +10 +50 y negativos; fin de la partida con podio.
- **Primer jugador:** tragaperras en la TV.
- **Tirar dados:** d4–d20 con modificador; los dados ruedan en la TV.
- **Reloj de turno:** cuenta regresiva fija o aleatoria (15–45 s, sin mostrar los segundos) con tic-tac que se acelera al final y buzzer.
- **Reglas:** pregúntale a Gemini una regla de un juego; responde en español con fuentes de la web. Necesita tu clave de [Google AI Studio](https://aistudio.google.com) pegada en Ajustes del celular (queda solo en el teléfono; nunca en el repositorio ni en el APK).
- **Vida (Magic):** de 2 a 4 jugadores con nombre, vida inicial 20/30/40 y daño de comandante (que también resta vida); eliminación a 0 de vida o con 21 de un mismo comandante.

Funciona en la red local, sin cuentas ni nube, y no guarda historial. No se publica en Play Store: se instala desde [GitHub Releases](https://github.com/elbuencreativo/gamenight/releases/latest) o por ADB, y cada app busca sus propias actualizaciones.

- Especificación: [docs/SPEC.md](docs/SPEC.md)
- Plan de implementación: [docs/superpowers/plans/2026-11-29-gamenight-v1.md](docs/superpowers/plans/2026-11-29-gamenight-v1.md)

## Módulos

| Módulo | Qué es |
|---|---|
| `shared` | Kotlin puro: modelo, puntaje, rotación justa, tabla de la noche, protocolo celular↔TV |
| `mobile` | App del celular (`com.gamenight.mobile`): Room, `NightController`, pantallas, enlace con la TV |
| `design` | Sistema de diseño "Neón": colores, letra Outfit (OFL, ver `design/OFL.txt`), componentes de vidrio y neón y tiempos de animación; lo usan las dos apps |
| `updater` | Buscar, descargar (con verificación SHA-256) e instalar actualizaciones desde GitHub Releases; lo usan las dos apps |
| `tv` | App de Google TV (`com.gamenight.tv`): servidor WebSocket (puerto 47800), pantallas, sonidos, tarjeta de Spotify |

## Marca

Ícono: un d20 en línea champán con un punto de luz cian (`design/src/main/res/drawable/ic_launcher_*.xml`, ícono adaptativo compartido por las dos apps). Banner de la TV y PNG de marca: `swift tools/brand/make_assets.swift .`

## Compilar y probar

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :shared:test :mobile:testDebugUnitTest :tv:testDebugUnitTest
./gradlew :mobile:connectedDebugAndroidTest      # prueba de Room; necesita un dispositivo conectado
./gradlew :tv:assembleRelease :mobile:assembleRelease
```

Los APK quedan en `tv/build/outputs/apk/release/tv-release.apk` y `mobile/build/outputs/apk/release/mobile-release.apk` (firmados con la clave de depuración de esta Mac).

## Instalar

En la TV, activa la depuración inalámbrica y usa su `IP:puerto`:

```bash
adb connect 192.168.1.XX:5555
adb -s 192.168.1.XX:5555 install -r tv/build/outputs/apk/release/tv-release.apk
```

En el celular, con depuración USB o inalámbrica:

```bash
adb -s <celular> install -r mobile/build/outputs/apk/release/mobile-release.apk
```

## Actualizar

- **Celular:** Ajustes → **Buscar actualización** → **Instalar**. Si hay versión nueva, el inicio muestra "⬆️ Nueva versión".
- **TV:** busca sola al abrir GameNight y cada 12 h. Si hay versión nueva, aparece el aviso "⬆️ Versión … disponible · pulsa OK" abajo a la derecha en cualquier pantalla: pulsa **OK** en el control y luego **Actualizar**. En la pantalla de espera, OK también busca a mano.
- La primera vez Android pide permitir "instalar apps desconocidas" desde GameNight.
- Publicar una versión: sube `versionCode` y `versionName` en `tv/build.gradle.kts` y `mobile/build.gradle.kts`, haz commit y ejecuta `tools/publish_release.sh --notes "Qué cambió"`. Las actualizaciones deben ir firmadas con la misma clave (la de depuración de esta Mac).

## Emparejar

1. Abre GameNight en la TV: muestra un QR y un código de 4 dígitos.
2. En el celular toca **📺 Sin emparejar** y luego **Escanear QR de la TV**, elige la TV de la lista y escribe el código, o toca **Escribir IP y código de la TV** (la TV muestra su IP debajo del código).
3. La próxima vez el celular se conecta solo. Si otro celular intenta emparejarse, la TV pregunta "¿Cambiar de celular?" (OK acepta, Atrás rechaza).

## Spotify (solo TV)

GameNight usa la misma integración que Vesper, pero con **su propia autorización**: no copies el token de Vesper, porque Spotify puede rotarlo y una app dejaría sin acceso a la otra.

```bash
python3 tools/spotify_auth.py <CLIENT_ID>
adb -s IP:PUERTO push ~/.gamenight/spotify.json /sdcard/Android/data/com.gamenight.tv/files/spotify.json
```

GameNight se usa solo en la TV "Teatro". Si algún día se instala en otra TV, esa TV necesita **su propia** autorización (vuelve a correr el script antes de enviarla), por la misma razón. El Client ID puede ser el mismo de Vesper (su Redirect URI `http://127.0.0.1:8888/callback` ya está registrado). La TV mueve el archivo a su almacenamiento interno y lo borra. La tarjeta se activa o desactiva en **Ajustes** del celular.

## Verificación en dispositivos

| Punto | Resultado |
|---|---|
| Emparejar celular real con Teatro | ✅ |
| Emparejar por QR | Pendiente (necesita la cámara del celular) |
| Descubrimiento en la red (NSD) | ✅ visible como "GameNight · Teatro" tras corregir el nombre |
| Código real del celular (`TvLink` + OkHttp) contra la TV | ✅ conecta con el token guardado, marcador y "+4" |
| Pantallas: espera, reposo, ruleta, marcador, podio, campeón, "sin noche" | ✅ leídas en Teatro |
| "Reconectando…" al cortar la conexión, con código para otro celular | ✅ |
| Segundo celular → "¿Cambiar de celular?" (Atrás rechaza, OK acepta, el token viejo deja de servir) | ✅ |
| Atrás dos veces para salir | ✅ |
| Spotify sigue sonando con GameNight abierto (sonidos apagados) | ✅ app de Spotify de la TV |
| Sonidos encendidos: Spotify baja el volumen un instante y sigue | ✅ foco "duck", liberado a los 1,5 s |
| App del celular completa (pantallas, QR, Wi-Fi 20 s) | Pendiente (necesita un celular real) |
| Legibilidad a 3 m y fluidez | Pendiente (la Onn no permite capturas de pantalla) |
| Tarjeta de Spotify | ✅ en Teatro: canción, artista, logo y dispositivo; la TV importó y borró el archivo enviado |
| Buscar actualización en la TV (0.1 → 0.2.0 desde GitHub, verificación SHA-256, instalador de Android) | ✅ en Teatro |
| Buscar actualización en el celular | ✅ 0.2.0 → 0.2.1 desde Ajustes |
| Matar la app del celular a mitad de partida → "Continuar noche" | Cubierto por prueba unitaria |
| Prueba instrumentada de Room | ✅ 4/4 en Onn 4K (Android 14) |
