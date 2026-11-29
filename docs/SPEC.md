# GameNight · Especificación v1

App para noches de juegos de mesa: un **celular Android** lleva el control y una **app de Google TV** muestra todo en grande. La TV dice quién empieza, enseña los puntos en vivo, celebra a los ganadores y muestra qué suena en Spotify. Nada en la app compite con la música.

Fecha: 2026-11-29 · Estado: borrador para revisar

---

## 1. Decisiones tomadas

| Tema | Decisión |
|---|---|
| Unidad central | La **Noche de juego**. Las partidas viven dentro de una noche. |
| Quién empieza | **Ruleta con rotación justa** (sección 6). |
| Control | **Un solo celular** controla. La TV solo muestra y no se maneja con el control remoto. |
| Fuente de verdad | El celular guarda el estado y la TV lo dibuja. |
| Conexión | Wi-Fi local, sin nube ni cuentas. |
| Audio | Primero lo visual. La TV no suena por defecto (sección 10). |
| Spotify | Tarjeta "Sonando" **solo en la TV**, con la misma integración de la API de Spotify que usa Vesper (sección 11). |

## 2. Alcance

**Entra en v1**
- Jugadores guardados (nombre, color, emoji).
- Juegos guardados como plantillas (botones de puntos, quién gana, meta).
- Crear, jugar y cerrar una Noche de juego con varias partidas.
- Ruleta con rotación justa en la TV.
- Puntos: +1/+5/+10 (o los botones de la plantilla), negativos, teclado y deshacer.
- Podio por partida y "Campeón de la noche" al cerrar.
- Emparejar celular y TV por QR o con un código de 4 dígitos.
- Tarjeta de Spotify en la TV.
- Historial básico de noches pasadas, solo lectura.

**Queda fuera de v1**: varios celulares, equipos, puntaje por categorías, foto del ganador, estadísticas y rivalidades, orden completo de turnos, sonidos personalizados, modo sin TV con interfaz propia, nube y respaldo.

## 3. Modelo de datos (vive en el celular)

```
Player        id, name, color, emoji, archived
GameTemplate  id, name, emoji, buttons: [Int] (default [1,5,10]),
              winRule: HIGHEST | LOWEST, targetScore: Int?, allowNegative: Boolean
Night         id, title, startedAt, endedAt?, playerIds: [id]
Match         id, nightId, templateId, playerIds: [id], starterId?,
              startedAt, endedAt?, status: SETUP | PLAYING | FINISHED
ScoreEvent    id, matchId, playerId, delta: Int, at
```

- El puntaje de un jugador es la **suma de sus ScoreEvent**. Deshacer borra el último evento, y por eso no hace falta guardar el total.
- Una partida puede usar un subconjunto de los jugadores de la noche (alguien llega tarde o se salta un juego).
- "Partida rápida" crea por detrás una Noche con el título "Partida rápida · fecha".

## 4. Celular: pantallas y flujo

1. **Inicio**
   - Noche en curso, si la hay, con el botón "Continuar".
   - Botones "Nueva noche" y "Partida rápida".
   - Estado de la TV: conectada, buscando o sin emparejar.
   - Acceso a Historial, Jugadores, Juegos y Ajustes.
2. **Nueva noche**: título, editable y con la fecha por defecto. Se eligen los jugadores de la lista guardada y se pueden crear nuevos ahí mismo.
3. **Noche**
   - Tabla de la noche y lista de partidas jugadas.
   - Botones "Nueva partida" y "Cerrar noche".
4. **Nueva partida**
   - Se elige el juego entre las plantillas o se crea uno nuevo.
   - Se confirma quién juega (todos marcados por defecto).
   - Botón "Girar ruleta".
5. **Ruleta**
   - Botón grande "Girar". La TV hace la animación y el celular muestra el resultado y vibra.
   - Botón "Empezar partida".
6. **Marcador** (la pantalla que más se usa)
   - Una fila por jugador: color, nombre y total grande.
   - Botones de la plantilla, por ejemplo **+1 +5 +10**.
   - Mantener presionado un botón resta el mismo valor (−1, −5, −10).
   - Tocar el total abre un teclado para sumar o restar un número.
   - "Deshacer" siempre visible, con el último cambio ("Ana +5").
   - Menú: historial de la partida, cambiar jugadores, "Terminar partida".
   - La pantalla no se apaga mientras haya partida en curso.
7. **Fin de partida**
   - Confirmar el podio, con empates permitidos.
   - Botón "Siguiente partida" y regreso a la Noche.
8. **Cerrar noche**: confirmación. La TV muestra al Campeón de la noche y el celular el resumen.
9. **Ajustes**
   - Emparejar o cambiar de TV.
   - Sonidos en la TV (apagado por defecto).
   - Tarjeta de Spotify en la TV (encendida por defecto).
   - Vibración.

## 5. TV: estados de pantalla

La TV solo dibuja lo que manda el celular. El control remoto solo sirve para salir.

| Estado | Qué muestra |
|---|---|
| **Esperando celular** | Logo, QR, código de 4 dígitos y "Abre GameNight en tu celular". |
| **Reposo de la noche** | Título de la noche, tabla general (victorias y podios) y la última partida. Es la pantalla entre partidas. |
| **Ruleta** | Rueda con los jugadores de la partida; los excluidos por rotación se ven atenuados. Gira, frena y se acerca al elegido: "¡Empieza Ana!". |
| **Marcador** | Nombre y emoji del juego, jugadores ordenados por puntaje con números enormes y el líder resaltado. Si hay meta: "a 5 puntos de ganar". |
| **Podio** | 1.º, 2.º y 3.º con confeti, unos 8 s, y vuelve al reposo de la noche. |
| **Campeón de la noche** | Animación grande con trofeo, tabla final y resumen ("3 partidas · 2 h 10 min"). |
| **Celular desconectado** | Superposición discreta "Reconectando…" sobre la última pantalla, que se mantiene visible. |

**Reglas visuales de la TV**
- Se lee a 3 metros: texto mínimo de 24 sp y totales de 64 sp o más. A lo sumo 8 jugadores sin achicar.
- Cada jugador tiene siempre su color y su emoji.
- Momentos en vivo en el marcador:
  - Cuando un puntaje cambia, el número sube animado y aparece un "+5" flotante.
  - Cuando alguien toma el primer lugar, la fila sube con un aviso breve: "¡Leo toma el liderato!".
- Para no marcar pantallas OLED, la interfaz se desplaza unos píxeles cada pocos minutos y en el reposo de la noche el brillo baja tras 10 min sin cambios.
- La pantalla no se apaga mientras la app está abierta.

## 6. Ruleta con rotación justa

La regla: **todos empiezan una vez antes de que alguien repita, y nadie empieza dos partidas seguidas.**

Para calcular los candidatos de una partida nueva en una noche:

1. Toma los jugadores de la partida.
2. Cuenta cuántas veces empezó cada uno **en esta noche**.
3. Quédate con los que tienen el **conteo mínimo**.
4. Si quedan dos o más y uno de ellos empezó la partida anterior, quítalo.
5. Elige uno al azar entre los candidatos.

Detalles:
- En una noche nueva todos tienen conteo 0, así que todos son candidatos.
- Un jugador que llega tarde entra con el conteo mínimo actual, para que no acapare los turnos de inicio.
- Si la partida tiene un solo jugador, empieza ese jugador y no hay ruleta.
- **El celular decide el resultado** y se lo manda a la TV, que hace una animación que frena en el elegido. Así el resultado no depende de la animación y se puede repetir si la TV se reconecta.
- "Volver a girar" está disponible en el menú, por si alguien se equivocó al elegir jugadores. No cuenta como inicio hasta que se pulsa "Empezar partida".
- La lógica vive en el módulo compartido y tiene pruebas unitarias.

## 7. Puntos y fin de partida

- **Botones**: los de la plantilla, por defecto [1, 5, 10]. Mantener presionado resta. Si `allowNegative = false`, el total no baja de 0.
- **Teclado**: escribes un número con signo y eliges el jugador.
- **Deshacer**: quita el último ScoreEvent de la partida. Se puede deshacer varias veces seguidas.
- **Meta**: si la plantilla tiene `targetScore`, al alcanzarla el celular pregunta "¿Ana ganó?" y deja elegir entre Terminar o Seguir jugando. Nunca termina la partida solo.
- **Quién gana**: con `winRule` HIGHEST gana el puntaje más alto y con LOWEST el más bajo. Los empates comparten lugar y el podio lo muestra.
- **Tabla de la noche**:
  - Se ordena por victorias (1.º lugar). El desempate son los podios (top 3) y después la suma de lugares.
  - Si sigue el empate, hay campeones compartidos.

## 8. Conexión celular ↔ TV

- **La TV es el servidor**: WebSocket en un puerto fijo (por ejemplo 47800) y anuncio en la red local por NSD (`_gamenight._tcp`).
- **Emparejamiento**:
  1. La TV muestra un QR con `gamenight://pair?host=IP&port=PUERTO&token=XXXX` y el código de 4 dígitos.
  2. El celular escanea el QR, o encuentra la TV por NSD y pide el código.
  3. El celular guarda la TV (nombre y token) y la próxima vez se conecta solo.
- **Un solo controlador**: la TV acepta un celular a la vez. Si otro celular intenta emparejarse, la TV muestra "¿Cambiar de celular?". Se acepta con OK en el control, que es el único uso del control remoto.
- **Mensajes** (JSON, kotlinx.serialization, con `protocolVersion`):

  Del celular a la TV:
  - `Snapshot`: estado completo de lo que la TV debe mostrar. Se envía con cada cambio; es pequeño, así que no hacen falta diferencias.
  - `Moment`: animaciones puntuales, como `RouletteSpin(candidates, excluded, winnerId)`, `ScoreChanged(playerId, delta)`, `LeadChanged`, `MatchPodium`, `NightChampion`.
  - `Settings`: tarjeta de Spotify sí o no, y sonidos sí o no.

  De la TV al celular:
  - `Hello(tvName, protocolVersion)` y `Ack`.
- **Reconexión**:
  - El celular reintenta con espera creciente (1, 2, 4… hasta 10 s) y al volver envía un `Snapshot` completo.
  - Los `Moment` que se perdieron no se repiten, salvo el podio y el campeón si todavía están vigentes.
- **Sin TV**: el celular funciona igual. La TV es opcional.

## 9. Arquitectura técnica

```
:shared   Kotlin puro: modelo, protocolo, rotación justa, reglas de puntaje/podio (+ tests)
:mobile   Compose · Room · CameraX + ML Kit (QR) · cliente WebSocket (Ktor client)
:tv       Compose for TV (androidx.tv) · servidor WebSocket (Ktor server, CIO) · NSD · SpotifyRepository
```

- Kotlin y Jetpack Compose en las dos apps. Las dos van en un solo proyecto Gradle con tres módulos.
- minSdk 26 en las dos. TV de prueba: Onn 4K con Android 14, salida 1080p (igual que Vesper).
- La TV no persiste nada de las partidas; solo guarda el celular emparejado y los tokens de Spotify.
- Las animaciones (ruleta, confeti, podio) son de Compose (Canvas y animate*). Sin Lottie en v1, para no sumar peso en un hardware modesto.

## 10. Audio: convivir con Spotify

- **La TV no hace ningún sonido por defecto** y no pide foco de audio, así que no puede pausar ni bajar a Spotify.
- **Si se encienden los sonidos** en Ajustes:
  - Son clips cortos, menos de 1,5 s: ruleta, podio y campeón.
  - Piden foco con `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`: Spotify baja el volumen un momento y vuelve solo.
  - Usan `USAGE_ASSISTANCE_SONIFICATION`.
- **El celular confirma con vibración**, no con sonido.
- **Prueba obligatoria en la semana 1**: comprobar que Spotify sigue sonando con GameNight TV en primer plano, en dos casos:
  - Spotify Connect desde el celular hacia la TV.
  - La app de Spotify de la TV puesta en segundo plano.

## 11. Tarjeta "Sonando" de Spotify (solo TV)

Igual que en Vesper: una tarjeta alargada con lo que suena en la cuenta de Spotify, **en cualquier dispositivo** (la TV, un parlante, el celular).

**Qué se reutiliza de Vesper** (`TVLauncher/app/src/main/java/com/minimal/tvlauncher/`)
- `data/Spotify.kt`: se copia casi tal cual al módulo `:tv`.
  - `SpotifyInfo(title, subtitle, coverUrl, device, playing)`.
  - `parsePlayback()`: lee `GET /v1/me/player?additional_types=episode`. Para canciones usa los artistas; para podcasts, el nombre del programa.
  - `pickCover()`: elige la imagen más pequeña que tenga al menos 150 px.
  - `SpotifyRepository`:
    - Renueva el access token con el refresh token (PKCE, sin secreto, en `accounts.spotify.com/api/token`).
    - Ante un 401 invalida el token, ante un 429 respeta `Retry-After` y un 204 significa que no suena nada.
    - Si la autorización fue revocada (400 o 401 al renovar), borra los tokens y la tarjeta se oculta.
- `ui/SpotifyCard.kt`: la misma lógica (consulta cada 5 s, carátula y tres líneas de texto). En GameNight se usa siempre en su versión **no interactiva** (`interactive = false`).
- `SpotifyTest.kt`: las mismas pruebas de `parsePlayback` y `pickCover`.
- Permisos (scopes): `user-read-playback-state user-read-currently-playing`, solo lectura.

**Autorización** (el mismo flujo de Vesper)
1. Usar el mismo Client ID de la app de Spotify de Vesper; el Redirect URI `http://127.0.0.1:8888/callback` ya existe.
2. En la Mac, ejecutar `tools/spotify_auth.py <CLIENT_ID>`. Es una copia del de Vesper, con la salida en `~/.gamenight/spotify.json` para no tocar el archivo de Vesper.
3. Enviar el archivo a la TV:
   ```bash
   adb -s IP:PUERTO push ~/.gamenight/spotify.json /sdcard/Android/data/<paquete-tv>/files/spotify.json
   ```
4. La app lo mueve a su almacenamiento interno y borra el archivo enviado. El token nunca va en el APK ni en el repositorio.

> **Importante:** no copiar el refresh token de Vesper. Spotify puede rotar el refresh token al renovarlo y, si dos apps comparten uno, la renovación de una puede invalidar la de la otra. Hay que autorizar GameNight por separado: cada autorización da su propio token y los dos siguen válidos.

**Dónde se ve en la TV**
- Arriba a la derecha, 300 × 52 dp, en **Reposo de la noche** y **Marcador**.
- Se oculta en **Ruleta**, **Podio** y **Campeón de la noche** para no restarles protagonismo, y reaparece con un fundido al terminar.
- Fondo de superficie al 70 % y texto atenuado: informa sin competir con los puntos.
- Línea de estado: "Sonando" o "En pausa", más el dispositivo ("En pausa · Parlante sala").
- Sin autorización, sin red o sin nada sonando: **no se dibuja nada**, ni siquiera un hueco.
- Se activa o desactiva desde Ajustes del celular (mensaje `Settings`).
- Incluir el logo de Spotify en la tarjeta, como piden las guías de marca para mostrar metadatos y carátulas de Spotify.

**Más adelante (fuera de v1)**: autorizar desde el celular con PKCE y mandar el token a la TV por la conexión local, para no depender de ADB.

## 12. Casos límite

- **El celular se queda sin batería a mitad de partida**: la TV mantiene la última pantalla con "Reconectando…". Al volver, el estado sigue intacto en Room.
- **La TV se reinicia**: muestra "Esperando celular" y el celular se reconecta solo y manda un `Snapshot`.
- **Se borra un jugador** que está en noches pasadas: se archiva, no se borra, y el historial sigue mostrando su nombre.
- **Se cambia una plantilla** a mitad de partida: la partida en curso conserva los botones con los que empezó.
- **Más de 8 jugadores**: la TV pasa a dos columnas.
- **Cerrar la app** del celular con una noche abierta: al reabrir aparece "Continuar noche".

## 13. Plan de pruebas

- Unitarias en `:shared`: rotación justa (noche nueva, llegada tardía, partida de un jugador, repetición tras ronda completa), puntaje con deshacer, empates y podio, LOWEST frente a HIGHEST, metas.
- Unitarias en `:tv`: las pruebas de Spotify portadas de Vesper.
- Manuales en la Onn 4K:
  - Emparejar por QR y por código.
  - Reconexión tras apagar el Wi-Fi.
  - Convivencia con Spotify (sección 10).
  - Legibilidad a 3 m.
  - Rendimiento de la ruleta y el confeti a 1080p.

## 13b. Cambios de la versión 0.3.0

- **Puntos:** botones fijos +1 +5 +10 y −1 −5 −10 en el marcador del celular (sin mantener presionado). Los negativos siempre están permitidos. Al crear un juego solo se pregunta si gana el más alto o el más bajo.
- **Fin de la partida / Cancelar partida:** siempre visibles en el marcador. Cancelar descarta los puntos, no da podio y no cuenta para la rotación.
- **Rotación justa oculta:** la regla sigue funcionando, pero ni el celular ni la TV atenúan ni explican quién quedó fuera; solo tras el resultado se atenúan los demás sectores.
- **Drama en la TV:** la ruleta gira lenta mientras espera, la flecha golpea en cada sector, frena con suspenso y revela con destello; el celular muestra "Mira la TV…" hasta que la TV revela (7 s). El podio se revela por partes (3.º, 2.º, "Y el ganador es…", 1.º con foco y confeti). Los puntos iluminan la fila (verde/rojo), el número salta, el cambio sube flotando y las restas sacuden la fila; el líder lleva 👑.
- **BoardGameGeek:** al crear un juego se busca en BGG (API XML2 con token de aplicación registrada, uso no comercial; el token se pega en Ajustes). Se guardan nombre, portada, jugadores y duración. En "Nueva partida" los juegos que sirven para los jugadores de hoy van primero; la ruleta de la TV muestra la portada.

## 14. Ideas para después

- **Temas visuales de la noche (solo TV).** Al crear la noche se elige un tema que cambia el look de la TV: paleta, fondo, tipografía de títulos, estilo de la ruleta y del confeti. Ejemplos: **Fantasía** (pergamino, dorados, runas), **Sci-Fi** (neón, rejilla, brillo cian), **Racing** (bandera a cuadros, velocímetro, semáforo de salida). El celular manda el tema en `Settings` o en el `Snapshot`; la TV lo aplica sin cambiar la distribución de las pantallas. Fondos y adornos propios o de licencia libre.

## 15. Preguntas abiertas

1. ¿Nombre final y estilo visual? ¿Paleta propia, o una prima de Vesper?
2. ~~¿Play Store?~~ Resuelto: no se publica en Play Store. Se instala directo y se actualiza desde GitHub Releases (`elbuencreativo/gamenight`). Se usa solo en la TV "Teatro".
3. ¿Plantillas precargadas con juegos comunes, o la lista empieza vacía?
