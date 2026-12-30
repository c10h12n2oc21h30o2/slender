# Paquete propio: voces, estática de verdad y la figura en el móvil (1.20.0)

**Fecha:** 30-12-2026 · **Pedido por Two:** la tercera entrega de la revisión de miedo («Empieza ya»): un paquete de recursos
propio con voces, estática de verdad y la figura en Bedrock. Se hace y se ensaya en el PC; subirlo e instalarlo se pregunta
aparte.

## Qué se quiere

- Que Slender **hable**: susurros al oído, una voz que lee cada página, alguien debajo del ruido de la tele.
- Que la estática sea estática: ruido de tele que se ve y se oye, más fuerte cuanto más lo miras, y no texturas del juego
  estiradas ni el siseo de una hoguera.
- Que en el móvil se vea la misma figura que en Java (la «B»), y no un muñeco.
- Que quien no acepte el paquete juegue exactamente como en la 1.19.

No se quiere: cambiar reglas, dificultad ni mapas; tapar más la pantalla mientras se explora (Two se quejó de demasiada
oscuridad); usar sonidos de otros; abrir puertos.

## Lo medido antes de decidir

- El servidor ya manda dos paquetes a los de Java: el de URSSZombies (obligatorio) y las 10 partes de AnimeAbilities, estas al
  entrar. Mandar el nuestro en ese mismo momento es una sola recarga para el jugador; mandarlo al entrar en la estación
  serían otros 10 o 20 segundos de pantalla de carga.
- El repositorio `slender` ya es público: el paquete puede ir dentro y descargarse de ahí. No hace falta crear otro ni abrir
  un puerto (los de fuera entran por un túnel que solo lleva el del juego).
- Páginas: 122 frases distintas, de una a ocho palabras. Están en tres sitios: el config, las secciones de Hogwarts y el código
  de los demás mapas.
- Bedrock (Geyser 2.12.2, el mismo del servidor, leído por dentro): los sonidos propios llegan al móvil con el mismo nombre
  si su paquete los define. Al muñeco lo pinta siempre como a un jugador, pero un soporte de armadura se puede cambiar por una
  entidad propia, que es lo que ya hace AnimeAbilities. La extensión reconoce una entidad por su identificador.
- Voces: este PC tiene tres voces de Windows en español (Helena, Laura y Pablo) y un reconocedor de voz con el que comprobar
  que lo que dicen se entiende.

## Formas de hacerlo

| | Pros | Contras |
|---|---|---|
| Grabar o bajar voces y ruidos | más reales | licencias, y descargas de sitios ajenos |
| Un paquete obligatorio | todos igual | echa a quien no lo acepte |
| Hablar con la extensión por un puerto, como AnimeAbilities | manda cualquier dato | otro puerto, otra clave, otra cosa que se cae |
| **Todo fabricado aquí, optativo, y las señales en el identificador de la entidad**, elegida | nada ajeno; sin puertos ni claves; si falta algo, se juega como en la 1.19 | las señales solo van del servidor al móvil |

## El paquete de Java

- Espacio de nombres `slender`: `sounds.json`, los `.ogg` (mono, para que se oiga de dónde vienen) y las imágenes de la estática.
- Se publica en `paquete/Slender-<sha1>.zip` del repositorio, que es de donde lo baja cada jugador; `Slender.jar` solo lleva
  su huella (`paquete/sha1.txt`). Al arrancar, el plugin mira si está publicado; si no lo está, no lo manda, lo deja dicho en
  el registro y vuelve a mirar cada cinco minutos.
- Se manda al entrar al servidor, optativo y sin quitar los demás, a partir de Java 1.20.3 (los de antes solo pueden llevar un
  paquete del servidor y perderían los otros). Quien lo carga queda apuntado; a quien no, todo le suena y se le ve como en la
  1.19 (`Packs.has`).
- Si a alguien lo cambian de mundo nada más entrar, el juego le cierra el aviso sin que conteste. Al llegar a Slender se le
  ofrece otra vez.

## Lo que se oye

Con paquete, cada momento cambia el ruido del juego por el suyo. Sin él, el de siempre.

| Momento | Con paquete |
|---|---|
| Coger una página | una voz la lee, como en una cinta vieja; cada página, siempre la misma voz |
| Queda una página | «Queda una», al oído |
| Susurros entre sustos | una frase al oído, de una baraja de 14 |
| Respiración en la nuca | la suya: aspira, espera y suelta |
| Grito lejano, risa | grito propio; una caja de música que se queda sin cuerda |
| Estática | ruido de tele en cuatro fuerzas y, a veces, una voz de radio debajo |
| Mirarlo | una nota que sube sin parar mientras no apartas la vista |
| Verlo de golpe | tres golpes propios; el de la cara, un alarido |
| Muerte | alarido, corte de señal y silencio |
| Se abre la salida | una sirena lejana |
| Susto propio del mapa | una frase en su guion: «¿Qué haces fuera de la cama?» en Terrenos, «Siéntate» en el Comedor… |

- `logic/Tones` (pura): la lista de sonidos propios (`paquete/sonidos.tsv`) con su nombre, lo fuerte que está grabado cada uno,
  lo que dura y cuándo acaba de hablar, para que todos lleguen con el volumen pedido; y qué archivo lee cada frase, por el
  texto. Una frase cambiada en el config no tiene voz y no suena. Un test la compara con los archivos de los dos paquetes.
- **Que se entienda**: a cada uno le habla una sola voz, y la que empieza calla a la otra (`logic/Speech`). Mientras alguien
  habla, el susto espera: ni cruje nada encima ni se descubre. El alumno y Filch empiezan a hablar de más lejos, para que quien
  se acerca andando oiga la frase entera. Si aun así llega el golpe, la voz se corta ahí.
- Los sonidos propios llevan subtítulo en ocho idiomas, para quien juega con ellos puestos.
- Todas las voces salen de las de Windows, tratadas aquí: susurro (se cambia la voz por aire y se conserva la boca), cinta
  vieja, megafonía, niño.

## Lo que se ve

- Cuatro fuerzas de nieve de tele, con rayas y saltos de imagen, y cuatro fotogramas de cada una. Las dos primeras solo
  ensucian los bordes: el centro se sigue viendo. La luz media de los cuatro fotogramas es la misma, así que cambiar entre ellos
  no da destellos (se mantiene la regla de la 1.18 para los cambios fuertes: ocho ticks como mínimo).
- **La silueta**: con estática alta, algún fotograma suelto lleva la figura dentro del ruido.
- La muerte termina con el ruido subiendo hasta tapar y la cara llenándolo antes del negro. El ruido se queda dos ticks sobre
  el negro: el juego tarda algún fotograma en pintarlo y se veía la sala vacía.

## El móvil

- `Slender-Geyser.jar`, una extensión para Geyser con el paquete de Bedrock dentro: los mismos sonidos, la figura con su
  esqueleto y sus animaciones, y la bruma de la estática.
- **El saludo**: cuando alguien de Bedrock entra en el mundo de Slender, el plugin le enseña una entidad invisible con un
  identificador reservado. La extensión la reconoce, la quita y contesta con la orden `/slender movil <versión>`. Hasta que
  contesta, y si no contesta, ese jugador ve el muñeco y oye los sonidos del juego, como ahora.
- **La figura**: al que ha contestado se le enseña un soporte de armadura con otro identificador reservado, que la extensión
  cambia por `slender:hueco`. La postura es la misma que calcula el plugin para los de Java (cuánto se abren los tentáculos, la
  cabeza ladeada, las manos y lo que se agacha) y viaja en los grados de la cabeza y del cuerpo del soporte
  (`logic/PhonePose`); el móvil hace el movimiento de una postura a otra y el vaivén de los tentáculos.
- **La estática**: un identificador por fuerza; la extensión pone la bruma gris y el temblor de cámara que toca. `logic/Haze`
  decide cuándo decírselo: con poca estática, nada; la bruma nueva se pone antes de quitar la vieja, para que no asome lo de
  detrás. Al morir se quita el borde rojo del mundo, que en el móvil es otra bruma y competía con esta.

## Órdenes y config

- `/slender paquete`: quién lo tiene puesto, si está publicado, y `reenviar [jugador]` (admin).
- `/slender oir [grupo|sonido]`: lista para escucharlos de uno en uno (admin).
- `/slender ver [jugador]`: la figura delante de ese jugador, solo para él, con todas sus posturas, y luego las tres fuerzas de
  estática y la cara (admin). Es la forma de mirarla en un móvil sin tener que jugar.
- `/slender movil`: la usa la extensión; a un jugador de Java no le hace nada.
- Config nueva, sin cambiar `config-version`: `paquete.enviar`, `paquete.url`, `paquete.voces`, `paquete.figura-movil`.

## Cómo se fabrica

`tools/paquete/` (Python): voces, ruidos, imágenes y figura salen de ahí y se guardan en `packs/java` y `packs/bedrock`.
`build.sh` los empaqueta siempre igual, para que el mismo contenido dé el mismo `sha1`, y genera `Slender.jar`; con
`GEYSER_JAR=<un Geyser-Standalone.jar>`, también `Slender-Geyser.jar`.

## Qué se comprueba

- Tests: la lista de sonidos y los archivos coinciden en los dos paquetes; todos los `.ogg` son mono; hay imagen para cada
  fotograma; las 122 frases tienen voz; la figura de Bedrock mide lo mismo que la de Java.
- Voces: el reconocedor de Windows tiene que acertar la frase entre todas las demás. En partida, el cliente de Java escribe en
  un archivo lo que suena y se mide cuánto sobresale cada frase de lo demás mientras se dice.
- En el PC, con un cliente de Java de verdad: qué suena (con los subtítulos) y qué se ve, con paquete y sin él.
- Con el Geyser del servidor y un cliente de Bedrock de mentira: que llegan el saludo, la figura, los sonidos y la bruma.

**No puedo comprobar** cómo se ve y se oye en un móvil de verdad: eso lo tiene que mirar Two.
