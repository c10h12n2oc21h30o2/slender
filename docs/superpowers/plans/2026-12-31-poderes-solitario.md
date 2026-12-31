# Poderes propios en solitario (1.21.0) · Plan

> Se ejecuta en esta misma sesión, tarea a tarea, con la prueba delante (vista fallar) y sin commits hasta que Two lo pida.

**Objetivo:** quien empieza solo la fase 4 o la 6 de LA NOCHE ENTERA se encuentra un poder nuevo: Slender le quita la cabeza y
su propio doble le sigue los pasos.

**Arquitectura:** las reglas van en clases puras (`logic`), lo que se ve y se oye en dos clases finas de `game` sobre
`ScareKit`, y `night/SoloPowers` decide cuándo. `Game` pregunta a la fase antes de matar. `NightPowers` no se toca.

**Técnica:** Paper 26.3, Java 25, `javac` + JUnit 5 (`tools/rapido.sh`), banco de ensayo con cliente real.

**Diseño:** `docs/superpowers/specs/2026-12-31-poderes-solitario-design.md`

## Lo que vale para todo

- Solo si la fase empieza con **un** superviviente. En grupo, ni una diferencia.
- Cabeza: fases 4 a 7, una vez por fase, **30 s**, despierta a **18–32** bloques andando, se recoge a **1,6** bloques.
- Doble: fases 6 y 7, **22** bloques detrás, **4,0** bloques/s, se deshace con **2 s** de luz, dura **30 s**, estática **+30** sin
  pasar de **90**, enfriamiento **120 s**, probabilidad **0,03** por segundo.
- Ajustes en `noche.sin-cabeza` y `noche.doble`; los de serie del código y del `config.yml` son los mismos.
- Textos para jugadores en `messages`, en español. Comentarios cortos en español; nombres en inglés.
- Sin voces nuevas: `susurro.2` «Ven», `.5` «Estoy aquí», `.7` «Date la vuelta», `.9` «Más cerca», `.14` «Ya falta poco».

## Dónde puede doler (cada línea lleva su prueba)

1. Lo atrapan antes de que se sepa el camino, o donde no hay suelo conocido → muerte de siempre, no se queda colgado (T3, T7).
2. Se va o se acaba el tiempo durante la escena → la fase termina bien y nadie se queda de espectador a oscuras (T3, T7).
3. Lo atrapan y le puede la estática en el mismo paso → una sola vez (T3).
4. Lo atrapan en un callejón durante la huida → despierta lo más lejos de la salida que se pueda (T1).
5. Lo mueven de golpe (rescate, orilla, la propia cabeza) con el doble detrás → el doble se va, no atraviesa medio mapa (T4).

## Tareas

### T1 · Lo que se anda hasta un sitio

**Archivos:** `logic/WayOut.java`, `logic/WayOutTest.java`

**Da:** `Optional<WayOut.Approach> to(double x, double y, double z, double limit)`; `Approach.place(): double[]{x,y,z}`,
`Approach.cells(double min, double max): List<Cell>` con `Cell(double x, double y, double z, double walk, double toExit)`, y
`Approach.from(double x, double y, double z): Optional<Way>`.

- [ ] Pruebas: `theWalkToAPlaceGoesAroundWalls` (rodea la pared; en recta son menos), `noWayFromBelowALedge` (desde un foso de 2 no se
  sube; desde arriba sí se baja), `cellsKeepTheirDistanceToTheExit`, `nothingWhereNobodyWalks` (vacío), `laddersAreClimbed`.
- [ ] Verlas fallar, programar (Dijkstra al revés desde el sitio, con las reglas de `Walk.moves`: subir ≤ 20/16, bajar ≤ 48/16,
  diagonal solo con las dos esquinas libres, escala = misma columna a 16), verlas pasar.

### T2 · La carrera

**Archivos:** `logic/HeadRace.java`, `logic/HeadRaceTest.java`

**Da:** `new HeadRace(double seconds, double start)`, `Event step(double now, double away, double walk)` con
`Event(Kind kind, String line)` y `Kind {NOTHING, CALL, FOUND, LOST}`, `int left(double now)`, `TOUCH = 1.6`.

- [ ] Pruebas: `itCallsAtOnceAndThenEveryFewSeconds`, `closeItSaysCloser`, `theLastTenSecondsSoundDifferent` (una vez),
  `walkingOverItEndsTheRace`, `timeRunsOut` (a los 30 s justos, no antes), `leftCountsDown`.

### T3 · Fase 4 en la partida

**Archivos:** `night/NightSettings.java`, `config.yml`, `game/SurvivorState.java`, `game/PhaseHooks.java`, `game/Game.java`,
`game/ScareScheduler.java`, nuevo `game/LostHead.java`, nuevo `night/SoloPowers.java`, `night/NightPhase.java` y sus pruebas.

**Da:** `NightSettings.Headless(double seconds, double near, double far)`; `SurvivorState.away` e `in()`;
`PhaseHooks.onCaught(Game, Player, String): boolean`, `canCollect(Game, Player): boolean`, `busy(UUID): boolean`,
`status(Game, Player): Component`; `Game.knockOut(Player, Location awake, Runnable onWake)` y
`Game.approach(Location, double): Optional<WayOut.Approach>`; `ScareScheduler.cut(Player, long)`.

- [ ] Pruebas: valores de serie = `config.yml`; `awayIsNotAliveForAnyoneButStillIn`; los métodos nuevos de `PhaseHooks` no hacen nada
  por defecto; mensajes presentes; `WakeSpotsTest`: en la huida, la más lejana a la salida; fuera de ella, mejor las que no la ven.
- [ ] Programar y ver pasar todo lo de `game`, `night` y `config`.

### T4 · Por dónde ha pasado y el doble

**Archivos:** `logic/Trail.java`, `logic/Twin.java` y sus pruebas.

**Da:** `Trail(double keep)`, `Trail.Step(double x, double y, double z, float yaw, float pitch, boolean crouched)`, `add(Step)`, `start()`,
`end()`, `at(double along): Step`, `breaks(): int`; `Twin(double along, double speed, double light, double lasts, double now)`,
`Event step(double now, boolean lit, double away, double end)` con `Event {WALK, LIT, FADE, TOUCH, GONE}`, `along()`, `fading()`.

- [ ] Pruebas: `itWalksTheSamePath` (dobla la esquina, no la corta), `standingStillAddsNothing`, `aJumpAcrossTheMapStartsOver`,
  `itOnlyRemembersTheLastBlocks`; `walkersKeepAheadAndStandersDoNot`, `lightStopsItAndTwoSecondsUndoIt`, `lookingAwayGivesItTimeBack`,
  `itReachesYou`, `itGivesUp`.

### T5 · Fase 6 en la partida

**Archivos:** `night/NightSettings.java` (`Lookalike(double cooldown, double chance, double behind, double speed, double light,
double duration, double staticBump)`), `config.yml`, nuevo `game/TwinBody.java`, `night/SoloPowers.java`, `game/ScareScheduler.java`
(`showing(UUID)`).

- [ ] Pruebas: valores de serie; `Twin.bump(double value, double wanted)` no pasa de 90; mensajes presentes.

### T6 · Libros, notas y versión

`plugin.yml` 1.21.0; `libros/noche.txt` (nota del parche, páginas de la fase 4 y la 6, índice); `docs/INSTALACION.md`;
`docs/entrega-1.21.0-poderes-en-solitario.md`.

### T7 · Ensayo con cliente real

Fase 4 sola: recogerla, no llegar, morir la segunda vez, irse a media escena y que se acabe el tiempo. Fase 6 sola: alumbrarlo, que te
alcance, que se canse. Fase 4 y 6 con dos jugadores. Fotos de la cabeza y del doble. Móvil simulado: que lo vea y lo oiga.

### T8 · Todas las pruebas y los archivos

`suite.sh`, `build.sh` limpio, copia en la carpeta de entregas. Nada de subir ni instalar.
