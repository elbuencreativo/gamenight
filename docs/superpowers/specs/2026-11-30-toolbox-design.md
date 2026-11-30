# GameNight como caja de herramientas · Diseño

Fecha: 2026-11-30 · Estado: aprobado por el usuario en conversación

## Intención

GameNight deja de registrar noches, juegos e historial. Pasa a ser una **caja de herramientas para la mesa**: el celular controla una herramienta y la TV (Teatro) la muestra en grande para todos. Se conservan la conexión celular↔TV, las actualizaciones desde GitHub, el sistema de diseño Neón y la tarjeta de Spotify.

## Herramientas

1. **Contador de puntos.** Configuración: número de jugadores con − y + (mínimo 1); por jugador, nombre (opcional, por defecto "Jugador N"), color y puntaje inicial; campo "Puntuación inicial" con "Aplicar a todos". Juego: una tarjeta por jugador con su lugar, nombre, total y botones +1 +2 +5 +10 +50 / −1 −2 −5 −10 −50; tocar el total permite escribir; Deshacer; **Reiniciar puntos**; **Fin de la partida** → ganador y podio en la TV. Los negativos siempre están permitidos y gana el puntaje más alto. Los jugadores **no se guardan** como lista; si la app se cierra a mitad de partida, el contador recupera su estado al volver.
2. **Primer jugador.** Número de jugadores y nombres opcionales ("Jugador N"). Al girar, la TV muestra una **tragaperras** de un carrete vertical de nombres (inspirada en Regalo Robado): arranca rápido, frena con un tic por nombre, tiembla al detenerse y revela el nombre en grande. Puro azar, sin rotación justa. El celular muestra "Mira la TV…" hasta la revelación.
3. **Tirar dados.** d4, d6, d8, d10, d12 y d20. Tocar un dado lo agrega al grupo; tocarlo en el grupo lo quita; modificador con − y +. Al lanzar, en la TV los dados se agitan girando (inspirado en Marvel RPG), caen uno a uno con su número y aparece el total grande con el modificador. El celular muestra el resultado al terminar la animación.
4. **Reloj de turno.** Dos modos:
   - **Tiempo fijo:** campo de duración (segundos); cuenta hacia abajo con el número grande en la TV y en el celular.
   - **Aleatorio:** cada turno dura entre 15 y 45 s al azar. **Ni la TV ni el celular muestran los segundos**: solo una barra que late cada vez más rápido.
   - Botones **Siguiente turno** (arranca de nuevo; en aleatorio, con otro tiempo) y **Reiniciar conteo** (vuelve al inicio del turno actual).
   - Sonido en la TV: tic-tac que se acelera (en aleatorio durante todo el turno; en fijo, los últimos 10 s) y **buzzer** al llegar a cero, con destello en pantalla. Interruptor propio "Sonidos del reloj", encendido por defecto.

## TV

Muestra la herramienta abierta en el celular. Desde el menú principal del celular muestra la pantalla de espera ("Celular conectado · elige una herramienta"). Tarjeta de Spotify visible en espera, contador, dados y reloj; oculta en la tragaperras y el podio. Transiciones Neón entre pantallas.

## Audio y Spotify

El tic-tac suena sobre la música sin pedir foco de audio. El buzzer (y los sonidos opcionales existentes) piden foco transitorio con "duck": Spotify baja un instante y vuelve.

## Se elimina

Noches, partidas, plantillas de juegos, historial, rotación justa, campeón de la noche, búsqueda en BoardGameGeek y la base de datos Room.

## Arreglo

El texto negro de la 0.4.0: el `Scaffold` transparente dejaba el contenido sin color de texto. Se fija `contentColor` y los colores de la barra superior.

## Enfoques

1. **Rehacer sobre la base actual (elegido):** se conservan `:shared` (protocolo, colocaciones), `:updater`, `:design`, la conexión y Spotify; se reemplaza el dominio de noches por un estado por herramienta.
2. Empezar una app nueva: tiraría lo ya probado en Teatro (emparejamiento, reconexión, actualizaciones, Spotify).

## Decisiones del constructor

- Protocolo versión 2 (celular y TV deben actualizarse juntos; la TV avisa "Actualiza GameNight" si no coinciden).
- El reloj se sincroniza enviando el tiempo restante; la TV cuenta localmente desde que lo recibe.
- El estado del contador se guarda en DataStore como JSON; Room se elimina.
- Versión 0.5.0.
