# Ambiente propio en cada mapa y nadie atrapado (1.19.0)

**Fecha:** 30-12-2026 · **Pedido por Two:** la segunda entrega de la revisión de miedo («Empieza la entrega 2»): que quien
caiga donde no hay salida vuelva a un sitio seguro, y ambiente en cada mapa: hora y niebla que cambian con las páginas,
fondo sonoro, lámparas que se apagan cuando ronda, puertas que se cierran solas y un susto propio sacado del diario de
Filch. Además, algo nuevo para las fases 4 y 6 de la noche en solitario.

## Qué se quiere

- Que nadie se quede encerrado: hoy, en Terrenos, quien cae al lago (23 bloques más abajo) no puede subir y no vuelve.
- Que cada mapa se distinga de los demás con los ojos cerrados y con los ojos abiertos.
- Que se vea **mejor** que hoy, no peor: Two se quejó de demasiada oscuridad.

No se quiere: cambiar las reglas, la dificultad ni los mapas, reconstruir nada, ni descargas. El paquete de recursos propio
(voces, estática de verdad, la figura en el móvil) sigue siendo la entrega 3.

## Lo medido antes de decidir

- Casillas andables desde las que no se llega a la salida: Mazmorras 444, Torres 347, Aulas 268, Ala Este 73, Comedor 3,
  bosque 1, Terrenos 75 140 (el lago). Todas las páginas de los diez mapas están en sitios con salida.
- Cielo abierto: bosque, maizal, sanatorio y Terrenos, casi todo; los interiores de Hogwarts, entre el 0 y el 22 %.
- La barra de jefe que ya se usa puede encender en el cliente una bruma de verdad (de 10 a 96 bloques) y se le puede dar a
  cada jugador su hora. Con las dos, los interiores también cambian: la bruma toma el color del cielo (dorada a las 12300,
  rojiza a las 13000, negra a las 18000) y se ve más lejos que hoy. Comprobado en el cliente 26.3.
- Lámparas a mano: de 13 (bosque) a 282 (Patio). Puertas de madera: de 1 (bosque) a 317 (Aulas).

## Formas de hacerlo

| | Pros | Contras |
|---|---|---|
| Cambiar los mapas (más luces, zonas marcadas a mano) | control total | reconstruirlos en el servidor; los mapas propios se quedan sin nada |
| Paquete de recursos | lo más vistoso | descarga: entrega 3 |
| **Mirar el mapa al empezar y cambiar solo lo que ve cada jugador**, elegida | no se toca ni se reconstruye nada; vale para mapas propios; si algo falla, no queda rastro | lo que se ve no siempre es lo que hay (una vela «apagada» sigue encendida para el servidor) |

Al empezar la partida ya se fotografía el mapa para buscar el camino a la salida; de la misma foto salen las lámparas y las
puertas que hay cerca de donde se puede andar.

## Vuelta a un sitio seguro

- `logic/WayOut.place(x, y, z)`: con salida, sin salida o no se sabe (en el aire, encima de algo raro). Solo cuenta el sitio
  que pisa; «no se sabe» nunca es motivo para mover a nadie.
- `logic/Rescue` (pura): cinco segundos seguidos sin salida → a negro, un arrastre y aparece donde estaba unos segundos antes
  de caer: «Algo te ha sacado de ahí.» En Terrenos, igual desde el lago; si no hay ningún sitio apuntado, la orilla.
- Solo se apunta como seguro un sitio con salida.
- Si algún punto de inicio o alguna página de la partida está en un sitio sin salida (un mapa propio con un mecanismo que el
  plugin no entiende), no se mueve a nadie en esa partida y queda dicho en el registro.
- `ambiente.rescate-segundos: 5`; con 0, nunca.

## La hora y la bruma

- `logic/Dusk` (pura): se empieza al anochecer (12300) y cada página baja el sol, poco a poco, hasta la noche cerrada (13650).
  Al abrirse la salida el cielo se pone rojo (12900) y todo se oscurece un punto hacia el rojo.
- En LA NOCHE ENTERA la noche es una sola: la fase 1 empieza al anochecer y la 7 acaba en lo más negro.
- `logic/Mist` (pura): `ambiente.niebla`: `poca` (sin bruma, de 8 a 5 trozos), `normal` (bruma, de 7 a 4, como hoy) y `mucha`
  (bruma, de 5 a 3).
- La hora es de cada jugador, no del mundo: varias partidas a la vez no se estorban. Al irse, vuelve la del mundo.

## Las lámparas

- `logic/Lamps` (pura): cómo se ve cada una apagada. Los faroles se vuelven azules; antorchas, velas, hogueras, lámparas y
  calabazas se apagan; el fuego desaparece. Lo que no tiene versión apagada se queda igual.
- `game/MapLamps`: cuando **Slender de verdad** está a menos de 14 bloques de una lámpara, se apaga para todos, y vuelve tres
  segundos después de que se vaya. Es también un aviso: si las llamas se ponen azules, anda cerca.
- Al coger una página se apagan, una tras otra, las que hay a 10 bloques, y ya no vuelven: el mapa se va quedando a oscuras
  por donde ya se ha buscado, no por donde falta buscar.
- El poder de apagar luces de la fase 2 vale ahora para todas las lámparas, no solo para las diez del mapa.
- Son cambios que solo existen en las pantallas: en el mundo no se toca ningún bloque. Al recibir de nuevo un trozo de mapa se
  le vuelven a mandar las suyas.

## Las puertas

- `game/MapDoors`: al cruzar una puerta abierta, de vez en cuando se cierra de golpe a la espalda; y el ruido de puerta de
  antes ahora mueve una de verdad si hay alguna cerca. Solo las de madera, que se abren con la mano, y nunca con alguien
  encima.
- Esta sí cambia el bloque (si no, el jugador chocaría con lo que no ve). Al acabar la partida, cada puerta vuelve a como
  estaba al empezar, también las que abrieron los jugadores.

## El fondo sonoro

`logic/Bed` (pura): un sonido largo y flojo por mapa, por debajo de las ambientaciones que ya hay, que va con el jugador y
**se corta antes de un susto**: viento en el bosque, el maizal, Terrenos y las Torres (cada uno a su tono), zumbido en el
sanatorio, un retumbar en las Mazmorras, murmullos en el Ala Este y las Aulas, y aire hueco en el Comedor y el Patio.

## Un susto propio por mapa

Es una carta más de la baraja de sustos de la 1.17: mismo ritmo, mismo `game.scares`, solo lo ve quien lo sufre y no mata.
Sale siempre entre los dos primeros de la partida, si cabe. Si Slender de verdad se acerca, se corta.

| Mapa | De dónde sale | Qué pasa |
|---|---|---|
| Terrenos | «Bajo a la orilla con el farol» | Un farol a lo lejos: Filch, de espaldas. Al acercarse, no es Filch. |
| Comedor | «Las velas bajan solas. Alguien se sienta en la mesa de profesores» | Las luces se apagan una a una hacia ti. Si se ve la mesa, está sentado en el sillón; si no, delante. |
| Mazmorras | «El eco devuelve pasos que no son míos» | Tus pasos tienen eco. Te paras, y el eco no. |
| Ala Este | «He oído mi nombre entre la música» | El gramófono, lento; se corta; y alguien dice tu nombre. |
| Patio | «Las armaduras me siguen con la cabeza» | Una armadura que está más cerca cada vez que dejas de mirarla. |
| Aulas | «Al acercarme ya no era un alumno» | Un alumno de espaldas, llorando, al fondo del pasillo. |
| Torres | «Que no suba detrás de mí» | Alguien cae desde arriba y se queda en el suelo: eres tú. |
| Bosque | «LOS ÁRBOLES SE MUEVEN» | Un árbol seco que se acerca cuando no lo miras. |
| Maizal | «LOS ESPANTAPÁJAROS MIRAN» | Un espantapájaros que hace lo mismo, siempre de cara. |
| Sanatorio | «NO APAGUÉIS LAS LUCES» | Las luces, una a una, y él. |
| Mapas propios | | Las luces, si hay; si no, el eco. |

Cinco motores para los diez: eco, luces en cadena, cosas que se acercan sin que las mires, alguien que no lo es, y dos
escenas sueltas (el gramófono y la caída). La parte que decide (cuándo se mueve, cuándo se para el eco, en qué orden caen las
luces) va en clases puras con test; `game/OwnScares` y los suyos solo lo enseñan.

En solitario, el gramófono (fase 4) y el alumno (fase 6) son lo nuevo de las dos fases cuyos poderes necesitan a otro jugador.

Bedrock: todo lo de la tabla se ve o se oye (maniquíes, armaduras, bloques y sonidos); solo cambia la figura final, que allí
es El Hueco. La bruma puede que no.

## Config

```yaml
ambiente:
  hora: true
  niebla: normal
  luces: true
  puertas: true
  fondo: true
  susto-propio: true
  rescate-segundos: 5
```

## Cómo se comprueba

Tests de las clases puras; los diez mapas volcados: que inicios, páginas, pilas y altares tengan salida según `place`. En el
ensayo aislado con el cliente real: fotos de la hora y la bruma en interiores y fuera, película de cada susto propio, caer al
lago y a un hoyo, lámparas y puertas antes, durante y después, partidas enteras aceleradas en los diez mapas y lo que cuesta
por tick. En el móvil solo lo puede mirar Two.

## Volver atrás

Solo el jar. No hay migración ni cambios en los mapas; las claves nuevas del config las ignora la versión anterior.
