# Sistema de diseño "Neón" · Diseño

Fecha: 2026-11-29 · Estado: aprobado por el usuario (dirección C, "moderno, vidrio y neón")

## Intención

GameNight se ve hoy con una paleta azul noche y ámbar, sin un sistema formal, y las animaciones de la TV se sienten flojas. El usuario quiere un lenguaje visual **moderno** compartido por el celular y la TV, y que el movimiento tenga más personalidad. Eligió entre tres direcciones (táctico, táctil, moderno) la **C: vidrio y neón**, y aprobó la maqueta con paleta, tipografía, pantallas y estilo de movimiento.

## Objetivos

- Un único sistema (colores, tipografía, formas, componentes y movimiento) usado por las dos apps.
- Restilizar todas las pantallas de la TV y del celular con ese sistema.
- Transiciones entre pantallas de la TV y animaciones de ruleta, puntos y podio rehechas en el estilo Neón.

## No objetivos

- Cambiar flujos, reglas o protocolo (solo apariencia y movimiento).
- Temas por noche (Fantasía, Sci-Fi, Racing): siguen en "Ideas para después"; el sistema debe dejar la puerta abierta (tokens en un solo lugar).

## Anti-objetivos

- Que el brillo compita con la lectura a 3 m: los números siguen siendo lo más legible de la pantalla.
- Animaciones que traben la Onn 4K o que retrasen el juego (todo dura 250–600 ms salvo la ruleta y el podio, que ya tienen su tiempo).
- Rebotes de caricatura: resortes suaves.

## Lo que el usuario aprobó (maqueta)

- **Paleta:** fondo radial `#140A33` → `#07071A` → `#021B2B`; magenta `#FF4FD8` (acento), cian `#3EE0FF` (líder y foco), violeta `#7C5CFF` (secundario), verde `#3DFFA8` (suma), rojo `#FF4F6A` (resta), oro `#FFD166` (1.er lugar); texto `#F4F0FF`, texto atenuado `#A9A3C9`; vidrio `rgba(255,255,255,.07)` con borde `rgba(255,255,255,.14)`.
- **Tipografía:** Outfit (OFL), ExtraBold para números y títulos, Regular para texto.
- **Componentes:** tarjeta de vidrio; borde brillante cian para el líder; texto en degradado magenta→cian para títulos y nombres destacados; botón principal en degradado magenta→violeta con halo; avatares de jugador con halo de su color.
- **Pantallas:** las de la maqueta (TV: ruleta, marcador, podio, campeón; celular: inicio y marcador). El resto sigue el mismo lenguaje.
- **Movimiento:** la pantalla nueva entra deslizándose, escalada y desenfocada, y se enfoca; destello que recorre el borde del líder; estela de luz en la ruleta; números que se encienden en verde o rojo al cambiar; podio iluminado desde abajo.

## Enfoques considerados

1. **Módulo `:design` compartido (elegido).** Una librería Android con tokens y componentes Compose que usan `:mobile` y `:tv`. Un solo lugar para cambiar el look, y la base para los temas por noche.
2. Copiar el tema en cada app: más rápido al principio, pero el celular y la TV se separarían con el tiempo.
3. Solo tokens en `:shared` (valores sin Compose): `:shared` es Kotlin puro y no puede tener componentes Compose; se quedaría a medias.

## Decisiones del constructor (mías)

- La fuente variable de Outfit se incluye como recurso con `FontVariation` para los pesos (Android 8+, cubre minSdk 26).
- El desenfoque de las transiciones usa `Modifier.blur` (Android 12+); en versiones anteriores se omite sin romper nada. La Onn tiene Android 14.
- El celular usa `MaterialTheme` alimentado por los tokens, para que las pantallas que no se rediseñan a mano también tomen el estilo.
- Los colores de jugador existentes se conservan; el halo usa ese mismo color.
