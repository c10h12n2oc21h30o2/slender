# Slender con forma propia y nieve de tele (1.18.0)

**Fecha:** 30-12-2026 · **Pedido por Two:** «y queda algo de la estática? la skin me convencía más algo con forma
extraña como slenderman que una skin normal». Vio dos muestras (imagen y vídeo) y eligió la **B**: encorvado, cuello
largo, la máscara de El Hueco ladeada, garras y ocho tentáculos.

## Qué se quiere

- Que Slender no sea un muñeco con skin, sino una silueta que no existe en Minecraft.
- Que la estática se vea: nieve de tele a pantalla completa, sin paquete de recursos.

No se quiere: cambiar la dificultad ni las reglas de la 1.17, ni obligar a nadie a bajarse nada. El paquete de recursos
propio (voces, estática de verdad y la figura en el móvil) sigue siendo la entrega 3.

## Formas de hacerlo

| | Pros | Contras |
|---|---|---|
| Otra skin | nada que programar | sigue siendo un muñeco; es lo que no convence |
| **Piezas (`Display`)**, elegida | forma libre, se mueve, sin descargas | Bedrock no las ve; ~90 entidades por figura |
| Modelo en un paquete de recursos | la mejor forma y vale para Bedrock | hay que aceptar una descarga: entrega 3 |

## La figura

- `logic/FigureShape` (pura): las piezas de una postura. `Pose(open, wave, tilt, reach, stoop)`: tentáculos abiertos,
  vaivén, cabeza ladeada, manos hacia delante y agachado bajo un techo de dos bloques. Siempre las mismas piezas y en el
  mismo orden: cambiar de postura es mover las que hay.
- `logic/FigureMotion` (pura): recogido mientras nadie lo mira; al mirarlo abre los tentáculos, los mece y ladea la
  cabeza; tras un salto, recogido otra vez.
- `game/SlenderFigure`: un `Display` por pieza, todas con el origen en sus pies. La máscara es una cabeza de jugador con
  la cara de la skin configurada (El Hueco si no hay ninguna).
- `game/SlenderBody` lleva las dos cosas: el muñeco de siempre, que ahora **solo ven los de Bedrock** y que sigue siendo la
  referencia para las reglas (dónde está, si lo miran, si te alcanza), y la figura, que ven los de Java.
- `logic/ClientKind` (pura) y `game/Clients`: con ViaVersion puede entrar un Java anterior a la 1.19.4, que no conoce las
  piezas; ve el muñeco, como los de Bedrock. También dice con qué ruta tiene cada versión las texturas de la nieve.
  Añadido al ensayar.
- Saltos: el cliente dibuja seguidos los movimientos de menos de 64 bloques. Un salto de Slender pasa un tick por debajo
  del suelo y sale en su sitio, para que no se le vea cruzar volando.
- Sustos: mientras espera solo existe la máscara (para que el cliente tenga ya la cara); el resto se crea al empezar el
  susto y se quita al acabar.
- Muerte: aparece recogido, abre los tentáculos, se lanza con las manos por delante y se queda mirando.
- `slender.figura: true` en el config; con `false`, como en la 1.17.

## La nieve

- El juego pinta a pantalla completa la textura que diga un objeto puesto en un hueco de armadura (como la calabaza). El
  plugin le manda al jugador objetos que solo existen en su pantalla y con texturas que ya trae el juego.
- `logic/Snow` (pura): qué capas tocan. Desde el 20 % motas sueltas; desde el 45 %, ráfagas; desde el 70 %, más seguidas;
  desde el 85 %, casi todo el rato. En los sustos, motas mientras lo ves (para no taparlo) y un golpe de nieve cuando
  desaparece; y al final de la muerte, hasta el negro.
- **Seguridad:** las capas que cambian el brillo de la pantalla cambian como mucho cada 8 ticks (2,5 veces por segundo).
  Más de tres destellos por segundo pueden dar un ataque a quien tenga epilepsia fotosensible.
- `static.nieve: true` en el config. Bedrock no la ve; el resto de la estática (siseo, letras, mareo) sigue igual para todos.

## Cómo se comprueba

Tests de las tres clases puras; en el ensayo aislado: fotos y películas de cada susto, la muerte y la estática del 0 al
100 %, partidas enteras en varios mapas, coste por tick con varias figuras a la vez y que no quede ninguna pieza suelta al
acabar. En el móvil solo lo puede mirar Two: que se siga viendo el muñeco y que no aparezca nada raro.

## Volver atrás

Solo el jar. No hay migración: las dos claves nuevas del config las ignora la versión anterior.
