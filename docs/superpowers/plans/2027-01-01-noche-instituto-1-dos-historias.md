# Noche del instituto, entrega 1: el modo noche admite dos historias

> Se ejecuta en esta misma sesión, sin subagentes, con pruebas primero. Sin commits hasta que Two lo pida.

**Objetivo:** que el modo noche reciba su historia como un dato, sin que Hogwarts cambie en nada.

**Arquitectura:** `NightStory` (puro) dice qué secciones, niveles, misiones, textos y sala tiene cada noche. Cada `NightState` guarda la suya. Las
reglas siguen pidiendo «fase» y `NightPlan` la traduce a nivel. La fase deja de pedir un `HogwartsBuilder` y pide un `PhaseMap`.

**Con:** Java 25, paper-api 26.3, JUnit 5. Nada nuevo.

**Diseño:** `docs/superpowers/specs/2027-01-01-noche-instituto-design.md` (secciones 5, 7, 8, 9 y 10).

## Para todas las tareas

- Hogwarts, idéntico: mismas páginas, tiempos, poderes, misiones, textos, menú y ficheros (salvo la línea `historia`).
- `INSTITUTO` existe como dato, pero no se puede jugar: no hay obra ni botón. Eso es de las entregas 2 y 4.
- `config.yml` no cambia. La versión sigue en 1.22.0 hasta la entrega 5.
- No se toca el servidor.

## Lo que más fácil se rompe

1. Una noche guardada con la 1.22 (sin `historia`): se abre como Hogwarts. → tarea 3
2. Una noche con una historia que este jar no conoce, o con una fase que su historia no tiene: se ignora con aviso, no rompe la sala. → tarea 3
3. Quien tiene una noche de cada historia: cada puerta continúa la suya, aunque la otra sea más reciente. → tarea 3
4. Hay una noche en marcha y se abre la otra puerta: dice dónde está la que hay, no ofrece unirse. → tarea 5
5. Falta un texto propio de la historia: sale el de siempre, no la clave en rojo. → tarea 4

---

### Tarea 1: fijar Hogwarts tal como es hoy

**Ficheros:** crear `src/test/java/dev/two/slender/night/HogwartsNightTest.java` y `src/test/java/dev/two/slender/stats/NightWonTest.java`.

- [x] Prueba con la ficha entera de la noche, sacada del código de la 1.22.0 (`902f4b4`) **antes** de cambiar nada: por fase y número de jugadores,
  páginas y segundos; agresividad, estática, poderes, frecuencias y umbral de correr; para 40 semillas, misión, fases y fase de la Snitch; qué misiones
  fallan y cuándo; el avance de la fase 1 a ganar; la hora del cielo; y el mapa que se guarda en disco.
- [x] Prueba de `MatchRecorder.nightWon`: apunta mapa `hogwarts`, modo `coop`, fase 7 y los jugadores.
- [x] Pasan con el código sin tocar. De aquí en adelante solo puede cambiar cómo se llama a las cosas, nunca lo esperado.

### Tarea 2: la historia

**Ficheros:** crear `night/NightStory.java` y `NightStoryTest`; cambiar `NightPlan`, `NightRules`, `NightState`, `MissionModel`, `logic/Dusk` y sus pruebas.

```java
public record NightStory(String id, List<String> sections, List<Integer> levels, String texts, BlockPos room,
                         Hunt norris, Hunt cromos, Hunt braseros, int snitchFirst, int snitchLast) {
    /** El objeto sale en {count} fases entre first y last, y hacen falta {goal}. */
    public record Hunt(int first, int last, int count, int goal) { }
    public static final NightStory HOGWARTS, INSTITUTO;
    public static final List<NightStory> ALL;
    public int phases();
    public String sectionOf(int phase);
    public int level(int phase);
    public Hunt hunt(MissionType t);
    public static Optional<NightStory> byId(String id);
    public static Optional<NightStory> ofSection(String mapId);
    public static int phaseOf(String mapId);          // 0 si no es una sección
}
```

| | HOGWARTS | INSTITUTO |
|---|---|---|
| id · textos | `hogwarts` · sin prefijo | `instituto` · `instituto-` |
| secciones | las 7 de `HogwartsMaps.IDS` | `ins_patio`, `ins_b`, `ins_a`, `ins_c`, `ins_arriba` |
| niveles | 1 a 7 | 1, 3, 4, 6, 7 |
| Norris / Lúa | 2–6, una, 1 | 2–4, una, 1 |
| cromos / orla | 1–7, siete, 5 | 1–5, cinco, 4 |
| braseros / velas | 2–7, cuatro, 4 | 2–5, tres, 3 |
| Snitch / luz | 3–7 | 2–5 |
| sala | `HubBuilder.ORIGIN` | `(-1700, 64, 0)`: a 300 bloques de la estación, a su misma altura |

**Firmas que cambian:** `NightPlan(NightSettings, NightStory)` (todo lo que recibe una fase usa `story.level(fase)`; `timeScale` sigue yendo por sección);
`NightState.create(NightStory, UUID, String, Random)` y campo `story`; `MissionModel.create(NightStory, MissionType, Random)` y
`restore(NightStory, MissionType, List, Set, boolean)`; `NightRules.afterPhase` gana al pasar `s.story.phases()`; `Dusk.night(phase, phases, done)`.
Desaparece `NightPlan.ORDER`.

- [x] Pruebas que fallan: la tabla de páginas del instituto (21, 28, 35 y 44 en total), su reloj con 2–3 jugadores (62 min; Hogwarts, 86), qué poder estrena
  cada fase, misiones y Snitch dentro de sus fases con 500 semillas, y que se gana en la fase 5.
- [x] Programarlo. La tarea 1 sigue pasando.

### Tarea 3: guardado

**Ficheros:** `NightCodec`, `NightStore` y sus pruebas.

- `NightCodec` escribe `historia`; si falta, es `hogwarts`. Historia desconocida o fase fuera de 1…`phases()` → `IllegalArgumentException` (el almacén ya
  lo convierte en aviso y la ignora).
- `NightStore.latestFor(UUID, NightStory)`; el índice apunta también la historia.

- [x] Pruebas que fallan: los puntos 1, 2 y 3 de arriba.
- [x] Programarlo.
- [x] Con una **copia** de las noches del servidor: todas se abren, como Hogwarts, y al volver a escribirlas solo se añade `historia`.

### Tarea 4: textos por historia

**Ficheros:** `config/Msg.java`, `MsgTest` (nuevo), `GameManager.gameFor`.

- `Msg.under(String prefix)`: busca `prefix + clave` y, si no está, `clave`. Con prefijo vacío devuelve el mismo objeto.
- `GameManager.gameFor` da a la partida los textos de la historia de ese mapa, así que `g.msg()` ya sirve para toda la fase.

- [x] Prueba que falla: el punto 5. Programarlo.

### Tarea 5: fase, sala y puerta

**Ficheros:** crear `map/PhaseMap.java`; cambiar `HogwartsBuilder`, `NightPhase`, `NightManager`, `NightRules`, `hub/Sala`, `HubManager.door`, `MatchRecorder`,
`SlenderCommand` y `SalaTest`.

```java
public interface PhaseMap extends MapBuilder {
    BlockPos altarWorld();
    int floorCount();
    BlockPos floorWorld(int i);
    List<BlockPos> spawnCellsWorld();
}
```

- `Sala.absolute(BlockPos origin, Zone rel)`. `NightManager` usa la sala de la historia activa; la puerta de salida se mira en las dos.
- `NightManager.openMenu(Player, NightStory)`, `newNight`, `continueNight`. `NightRules.elsewhere(NightState active, NightStory door)`: el punto 4; contesta
  con el `noche-ocupada` de la historia que está en marcha.
- `MatchRecorder`: la fase sale de `NightStory.phaseOf`; `nightWon(List<Player>, NightStory)` apunta su id y su número de fases.
- `/slender noche fase`: completa hasta las fases de la noche activa.

- [x] Prueba que falla: `elsewhere` y `nightWon` con las dos historias. Programarlo.

### Tarea 6: comprobarlo

- [x] Todas las pruebas y compilación limpia.
- [x] En el servidor de ensayo, con las noches copiadas: continuar una guardada, jugar una fase, saltar a la 7, ganarla y mirar el diario, la sala y el
  registro. Sin errores.

## Queda para después, a propósito

- Iconos de objetos y figuras de la misión (`NightItems`, `HeadItems`, la gata, los braseros): entrega 4, con sus textos.
- Fondo sonoro y sustos propios (`Mood`, `OwnScares`), `/slender build noche-instituto` y la lista de mapas: entrega 2, cuando existan las zonas.
- El botón del arco: entrega 4.
- El sombrero de la sala (`NightManager.ensureHat`) solo sabe estar en un sitio: entrega 4, al hacer la garita.

## Cómo quedó (2027-01-01)

- 689 pruebas bien, también con la compilación limpia.
- Las 11 noches guardadas del servidor (en una copia) se abren como Hogwarts y solo ganan la línea `historia`.
- En el ensayo, el mismo guion con la 1.22.0 instalada y con este jar da lo mismo línea a línea, salvo las dos opciones del voto, que son al azar:
  continuar por la puerta una noche vieja, ganar la fase 3, premios, saltar a la 7, ganar la noche y lo que queda en el diario. También noche nueva, irse por
  la puerta de la sala y terminarla a mitad de fase.
