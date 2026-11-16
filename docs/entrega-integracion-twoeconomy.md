# Entrega: integración de Slender con TwoEconomy (1.12.5-shopapi-dev2)

Sobre el fuente 1.12.5 (commit `28aa932`). Compilado aquí, ese fuente da un jar **idéntico byte a byte** al
`Slender.jar` instalado (262 de 262 ficheros), así que es exactamente la versión del servidor.
Diseño común de las tres piezas: `DISENO.md` (va con el parche de TwoEconomy).

## Qué hay

- **Diario de partidas** (`stats/`): `MatchRecorder` mira cada `Game` por la interfaz nueva `GameObserver` y, al
  acabar, escribe un `MatchRecord` en `registro/partidas.jsonl` (`MatchJournal`): una línea JSON con CRC, número de
  secuencia e id de partida (UUID creado al empezar). E/S en un hilo propio; el del servidor no toca el disco.
- **Estadísticas** (`StatsBook`): se calculan plegando el diario al arrancar y con cada partida nueva. No hay un
  segundo fichero que pueda quedar desacompasado.
- **API de solo lectura** en `SlenderPlugin`, con tipos del JDK: `progressApiVersion()`, `progressSnapshot(UUID)`,
  `matchApiVersion()`, `finishedMatches(afterSeq, limit)`. Evento `SlenderMatchEndEvent` al apuntar cada partida.
- **Cosméticos** (`cosmetics/`): `EquippedClient` pregunta a TwoEconomy por reflexión qué lleva cada uno y
  `HubCosmetics` lo pinta en la estación (cada 10 ticks, con topes), al cruzar la salida y al acabar la partida.
- **Guardado atómico** (`io/AtomicFiles`): instantáneas, noches, obras de la fase y mapas.
- **Libro de la guía**: página nueva «Tu registro».
- **31 pruebas nuevas**: 296 en total, todas en verde con `./build.sh` (1.12.5 sin tocar: 265).

## Instalar

Ver `docs/INSTALACION.md`, «Novedades 1.12.5-shopapi-dev1» y «…-dev2». Primero en la copia de TEST.

## Cambios en clases que ya existían

Todo lo demás son ficheros nuevos. Al pasar la integración de 1.9.0 a 1.12.5 solo hubo cuatro conflictos, todos de
una línea (la lista de subcomandos, la versión, un mensaje y `gameFor`), porque los enganches son añadidos.

| Fichero | Qué se añade |
|---|---|
| `game/Game.java` | campos `observer` y `adminForced`; accesores `observer(...)`, `roster()`, `pagesCollected()`, `totalPages()`, `adminForced()`, `forceStartByAdmin()`; y seis llamadas de una línea: al final de `start()`, en `escape()`, en `kill()`, en `leave()` tras quitar al participante, al final de `end()` y al principio de `reset()` |
| `game/GameManager.java` | campo y `observer(...)`; `gameFor` se lo pasa a cada `Game` nueva |
| `SlenderPlugin.java` | `startIntegration()` / `stopIntegration()`, los cuatro métodos de la API, `recorder()` y `cosmetics()`; una línea en `loadAll()` |
| `hub/HubManager.java` | una línea en `enter()`: `plugin.cosmetics().entered(jugador)` |
| `night/NightManager.java` | en `NIGHT_WON`, una línea: `plugin.recorder().nightWon(online)` |
| `listener/GameListener.java` | una línea en `onQuit` |
| `command/SlenderCommand.java` | subcomando `stats`; `start` llama a `forceStartByAdmin()` |
| `player/SnapshotStore.java`, `night/NightStore.java`, `map/MapStore.java` | sus `save` escriben con `AtomicFiles.write` |
| `config.yml`, `plugin.yml`, `libros/guia.txt` | sección `integracion`, 6 mensajes, versión, texto de uso, una página |

Con `observer` a `null`, `Game` se comporta exactamente como antes.

## Desviaciones respecto a la spec

- **No se usa SQLite.** El diario es un fichero de solo añadir: Slender no tenía base de datos y así no hace falta
  ninguna librería ni puede quedar una transacción a medias. Nada bloquea el hilo principal.
- **Los títulos no van en el chat ni en el TAB.** Se anuncian al llegar a la estación y al acabar la partida, para no
  pisar a otros plugins que tocan nombres.
- **Auras dentro de la partida: apagadas de serie.** Se pueden encender solo para el coop suelto. En asim delatarían a
  quien se esconde del jugador que hace de Slender; en LA NOCHE ENTERA romperían la suplantación (fase 6) y la poción
  multijugos: quien lleva aura no es Él.
- **Las notas del parche del libro de la noche no se han tocado**: es una versión de prueba. Al publicarla, añadir su
  página.

## Arreglado en la revisión

- **Guardado a prueba de apagones** (no era de la integración; salió revisando 1.12.5): `SnapshotStore.save`,
  `NightStore.save` y `MapStore.save` escribían directamente sobre el fichero. Un corte a media escritura lo dejaba
  roto, y con la instantánea rota `HubManager.goHome` vaciaba el inventario del jugador.
- Los perdidos de LA NOCHE ENTERA (que ven la fase como espectadores) no cuentan como participantes de esa fase.
- Una partida de la que se van todos sin llegar al final queda apuntada como anulada.
- Una línea del diario a medio escribir se descarta al leer y la siguiente partida no se pega a ella.

En 1.12.5-shopapi-dev2 (lo que había quedado anotado):

- **`NightStore.latestFor`** leía y descifraba todas las noches guardadas en el hilo del servidor cada vez que se abría
  el menú. Ahora lleva un índice en memoria (de quién es cada noche, de cuándo, y la fecha y el tamaño de su fichero):
  mira la lista de la carpeta, lee solo los ficheros nuevos o cambiados y carga del disco únicamente la noche elegida.
  Lo que se copia, borra o edita a mano se sigue viendo. Tres pruebas nuevas en `NightStoreTest`.
- **`Game.beaconStep`** calcula el centro de la salida y la columna de chispas una vez por huida (se olvida al empezar
  y al reiniciar la partida), en vez de consultar la altura del terreno cada medio segundo.

## Visto en la revisión y no tocado

- **Corrección: los nombres de mundo no están obsoletos.** En la versión anterior de este documento decía que
  `getWorld().getName()` está marcado como obsoleto en 26.x a favor de `getKey()`. Era un dato que no había
  comprobado. Compilando con `-Xlint:deprecation,removal` contra paper-api 26.3 (builds 140 y 218), ni
  `World#getName()` ni `Bukkit.getWorld(String)` dan aviso. No hay nada que cambiar.
- **Avisos del compilador contra la API real:** cinco de «obsoleto» y ninguno de «para eliminar»
  (`Player.isOnGround`, `ChunkGenerator.shouldGenerateBedrock`, `Registry.BANNER_PATTERN`, `Skull.setPlayerProfile`,
  `Registry.ART`). Siguen funcionando en 26.3; no se han tocado.
- No hay `PlayerMoveEvent` en todo el plugin y los bucles van a 2 y 10 ticks: bien para ustwo.

## Probar en el server

1. Partida coop entera con escape → `/slender stats` suma 1 partida y 1 escape; el fichero tiene una línea más.
2. `/slender stop <mapa>` a mitad → no suma nada.
3. Salir del servidor a mitad de partida → la partida sigue para los demás y a ti te cuenta como abandonada.
4. Asim con 3: al Slender le cuentan sus cazados.
5. LA NOCHE ENTERA: cada fase ganada suma una; la noche completa, otra. Casas, objetos y baúles, como siempre.
6. Con un aura equipada en TwoEconomy: se ve en la estación y **no** dentro de la partida. En Bedrock también.
7. Con `en-partida-coop: true`: se ve en un coop suelto; no en asim ni en la noche.
8. Entrar por el portal de Multiverse y salir: inventario y sitio de vuelta como en 1.12.5.
9. Matar el servidor con una partida en marcha y arrancar: se recupera el inventario y esa partida no cuenta.
10. spark en ustwo con 6–8 jugadores en la estación con auras: sin picos.
11. LA NOCHE ENTERA con dos noches guardadas de grupos distintos: cada uno ve en el menú «continuar» la suya, y la más
    reciente si está en varias. Guardar, salir, volver a entrar y abrir el menú: sigue siendo la misma.
12. En la huida (última página cogida): la columna de chispas sale sobre la salida como antes, también en una segunda
    partida seguida en otro mapa.
