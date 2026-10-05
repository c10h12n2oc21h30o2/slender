# Casas y objetos (proyecto B) — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Casas de Hogwarts con kit y pasiva, objetos con niveles (4 kits y 2 raros), baúles, carta y voto al ganar una fase, y un Slender que sube con el poder del grupo y contrarresta cada objeto, solo en LA NOCHE ENTERA (Slender 1.10.0).

**Architecture:**
- Paquete nuevo `dev.two.slender.night.items`. Las reglas (niveles, inventario, Sombrero, botín, cartas, voto, poder y contras) son puras y tienen tests.
- Los efectos en el juego van en `ItemEffects`, llamado desde `NightPhase` a través de tres enganches nuevos de `PhaseHooks` (`targetable`, `staticRate`, `onUseItem`). Con `hooks == null`, `Game` no cambia.
- Lo de cada jugador (`Loadout`) vive en `NightState` y se guarda con él; una fase anulada lo recarga como el resto.

**Tech Stack:** Java 25 (`javac --release 25`), Paper 26.3 API, JUnit 5 (`./build.sh`).

**Spec:** `docs/superpowers/specs/2026-10-05-objetos-y-casas-design.md`

## Global Constraints

- Versión del plugin **1.10.0** (`plugin.yml`). Rama `objetos-casas`, sale de `noche-entera`.
- Nada cambia fuera de LA NOCHE ENTERA: cada cambio en `Game`, `Director`, `StaticModel` o `Ritual` deja el comportamiento de antes con los valores por defecto (factor 1.0, todos objetivo, sin destierro, 8 s de ritual).
- Rutas: el código va en `src/main/java/dev/two/slender/`, los tests en `src/test/java/dev/two/slender/`.
- Casas y colores: Gryffindor rojo, Ravenclaw azul, Hufflepuff amarillo, Slytherin verde. Kits: Varita (Lumos Máxima), Mapa del Merodeador, Chocolate, Polvo peruano. Raros: Capa de invisibilidad, Poción multijugos.
- Niveles: objeto de casa 1–3, pasiva 1–2. Encontrados: como mucho 2. Kit: 1 carga por fase (+1 con el voto "+1 carga de kits", +n con "Ranas de chocolate").
- Números por defecto: los del bloque de §11.4 de la spec, copiados tal cual a `config.yml` (`noche.objetos` y `noche.poder`).
- Poder: `extra = Σ(nivel_objeto − 1 + nivel_pasiva − 1)`, `escalones = ⌊extra / 4⌋`, agresividad `+0,25·escalones`, estática `×(1 + 0,02·escalones)`.
- Guardado: listas sin puntos en la clave (`casas`, `niveles`, `encontrados`, `cartas`, `voto-opciones`, `voto-ganador`), como en §9 de la spec. Una noche de la 1.9 (sin estas claves) se carga sin errores.
- Textos nuevos: claves `objeto-*` en `config.yml`, en español.
- Huecos de la barra en la fase: 0 linterna, 1 kit, 2–3 encontrados. En la sala, hueco 7 "Recompensa" mientras haya algo por elegir.
- Un objeto que no puede usarse avisa y no gasta, salvo el Polvo con Slender a ≤ 4 bloques (gasta y no protege).

## Review Focus

1. **Jugadores que no son objetivo** (Capa, Poción, dentro de una nube): el `Director` no los elige ni los atrapa, Perseguir y Suplantar tampoco; si todos los vivos son "no objetivo", Slender se queda sin objetivo sin errores. Test `GameTargetingTest` (Task 6) sobre el filtro puro.
2. **Fase anulada:** las cargas, los encontrados gastados o cogidos de un baúl y las cartas vuelven a como estaban al empezar (se recarga `NightState`). Test `LoadoutTest.copyIsIndependent` y comprobación en la lista del servidor.
3. **Barra:** al revivir (caldero) el kit y los encontrados siguen en sus huecos y no se duplican; las cabezas no ocupan 1–3 si están libres por haber gastado algo. Test `HotbarTest` (Task 7).
4. **Limpieza:** al acabar la fase o al salir un jugador no queda invisibilidad, `Mannequin` de la poción, nube, barra del mapa ni baúl. `onCleanup` y `onLeave` (Task 10) y la lista del servidor.
5. **Menú de recompensa:** dos jugadores votan a la vez; uno sale de la sala sin elegir (carta guardada para cuando vuelva o al azar al empezar la fase); reinicio con cartas pendientes. Tests `GroupVoteTest` y `RewardCardsTest.pendingSurvivesCodec` (Tasks 3 y 5).

---

### Task 1: `House`, `ItemType` y `ItemSettings`

**Files:**
- Create: `night/items/House.java`, `night/items/ItemType.java`, `night/items/ItemSettings.java`
- Modify: `night/NightSettings.java` (campo `ItemSettings items`), `src/main/resources/config.yml` (bloques `noche.objetos` y `noche.poder`, mensajes `objeto-*`)
- Test: `night/items/HouseTest.java`, `night/items/ItemSettingsTest.java`

**Interfaces:**
- Produces:
  - `enum House { GRYFFINDOR, RAVENCLAW, HUFFLEPUFF, SLYTHERIN }`: `ItemType kit()`, `String color()` (MiniMessage: `red`, `blue`, `yellow`, `green`), `String key()` (`gryffindor`…, para los mensajes `objeto-casa-<key>` y `objeto-pasiva-<key>`).
  - `enum ItemType { VARITA, MAPA, CHOCOLATE, POLVO, CAPA, POCION }`: `boolean rare()`, `House house()` (null en los raros), `String key()` (`varita`… para `objeto-<key>`).
  - `record ItemSettings(...)`, con `static ItemSettings defaults()` y `static ItemSettings from(ConfigurationSection noche)`; accesos por nivel: `double lumosRange(int)`, `double lumosAbsence(int)`, `double lumosStatic()`, `double lumosWard()`, `double mapSeconds(int)`, `double mapStatic()`, `double chocolateRelief(int)`, `double chocolateRadius(int)`, `double dustRadius(int)`, `double dustSeconds(int)`, `double dustSeparation()`, `double dustMemory()`, `double dustTooClose()`, `double capeSeconds()`, `double capeBreak()`, `double potionSeconds()`, `double potionEnd()`, `int chests()`, `double chestRare()`, pasivas `double courage(int)`, `double wit(int)`, `double loyaltyRitual(int)`, `double loyaltyBattery(int)`, `double cunning(int)`, poder `int levelsPerStep()`, `double powerAggression()`, `double powerStatic()`.
  - `NightSettings.items()`.

- [ ] **Step 1: Tests**
  - `HouseTest`: cada casa tiene su kit (`GRYFFINDOR.kit() == VARITA`, `RAVENCLAW → MAPA`, `HUFFLEPUFF → CHOCOLATE`, `SLYTHERIN → POLVO`); `CAPA.rare()` y `POCION.rare()` true con `house() == null`; ningún kit es raro.
  - `ItemSettingsTest`: `defaults()` da los valores de §11.4 (`lumosRange(3) == 20`, `lumosAbsence(3) == 15`, `dustSeconds(1) == 8`, `loyaltyRitual(2) == 4`, `levelsPerStep() == 4`); `from(jarConfig.noche)` es igual a `defaults()`; un nivel fuera de rango se acota (`lumosRange(9) == 20`, `lumosRange(0) == 12`); una lista con menos niveles de la cuenta usa el valor por defecto.
- [ ] **Step 2:** FAIL. **Step 3:** implementar (listas con `getDoubleList`, como `NightSettings`). **Step 4:** PASS.
- [ ] **Step 5:** Commit `feat(objetos): casas, tipos de objeto y ajustes`.

### Task 2: `Loadout` y `SortingHat`

**Files:**
- Create: `night/items/Loadout.java`, `night/items/FoundItem.java`, `night/items/SortingHat.java`
- Test: `night/items/LoadoutTest.java`, `night/items/SortingHatTest.java`

**Interfaces:**
- Produces:
  - `record FoundItem(ItemType type, int level)`.
  - `Loadout(House house)`: `House house()`, `int itemLevel()` (1–3), `int passiveLevel()` (1–2), `boolean upgradeItem()`, `boolean upgradePassive()` (false si ya está al máximo), `List<FoundItem> found()`, `boolean addFound(FoundItem)` (false con 2), `boolean removeFound(int index)`, `int charges()`, `void recharge(int bonus)` (`charges = 1 + bonus + extraCharges`, y `extraCharges = 0`), `boolean useCharge()`, `int extraCharges()`, `void addExtraCharge()`, `List<RewardCard> pendingCards()`, `void offer(List<RewardCard>)`, `void clearCards()`, `Loadout copy()`, `static final int MAX_FOUND = 2`.
  - `SortingHat`: `static House assign(Collection<House> taken, Random r)` — al azar entre las que no están en `taken`; si están las 4, al azar entre las menos repetidas.

- [ ] **Step 1: Tests**
  - `LoadoutTest`: empieza en 1/1 con 0 encontrados; `upgradeItem` sube a 3 y la cuarta vez es false; `upgradePassive` hasta 2; `addFound` hasta 2 y la tercera false; `recharge(1)` con una carga extra da 3 y deja `extraCharges` a 0; `useCharge` hasta 0 y luego false; `copyIsIndependent`: cambiar la copia no cambia el original.
  - `SortingHatTest`: con `{}` y semillas distintas salen las 4 casas; con `{GRYFFINDOR, RAVENCLAW, HUFFLEPUFF}` siempre `SLYTHERIN`; con las 4 y `GRYFFINDOR` repetida, nunca `GRYFFINDOR`.
- [ ] **Step 2:** FAIL. **Step 3:** implementar. **Step 4:** PASS.
- [ ] **Step 5:** Commit `feat(objetos): inventario por jugador y Sombrero`.

### Task 3: `ChestLoot`, `RewardCards`, `GroupVote` y `GroupPower`

**Files:**
- Create: `night/items/ChestLoot.java`, `night/items/RewardCard.java`, `night/items/RewardCards.java`, `night/items/GroupBonus.java`, `night/items/GroupVote.java`, `night/items/GroupPower.java`
- Test: `ChestLootTest`, `RewardCardsTest`, `GroupVoteTest`, `GroupPowerTest` (en `night/items/`)

**Interfaces:**
- Produces:
  - `ChestLoot`: `static FoundItem roll(House house, double rareChance, Random r)` — con `r.nextDouble() < rareChance` un raro (Capa o Poción al 50 %), si no un kit de otra casa a nivel 2.
  - `enum RewardCard { UPGRADE_ITEM, UPGRADE_PASSIVE, RARE, OTHER_ITEM, FROGS }`.
  - `RewardCards`: `static List<RewardCard> draw(Loadout l)` (3 cartas, en el orden de §7.3 de la spec, saltando las que no valen y rellenando con `FROGS`); `static Optional<FoundItem> apply(Loadout l, RewardCard c, Random r)` (aplica la mejora o el relleno y devuelve el encontrado si lo hay, ya añadido; limpia las cartas pendientes).
  - `enum GroupBonus { EXTRA_CHEST, SLOWER_SLENDER, KIT_CHARGE, SPARKLES }`.
  - `GroupVote`: `static List<GroupBonus> options(Random r)` (2 distintas), `GroupVote(List<GroupBonus> options)`, `boolean vote(UUID who, int option)` (false si ya votó o la opción no existe), `GroupBonus winner(Random r)` (más votos; empate o sin votos, al azar entre las empatadas), `List<GroupBonus> options()`.
  - `GroupPower`: `static int steps(Collection<Loadout> players, int levelsPerStep)`, `static double aggression(int steps, double perStep)`, `static double staticFactor(int steps, double perStep)`.

- [ ] **Step 1: Tests**
  - `ChestLootTest`: con `rareChance = 0` nunca sale un raro ni el kit de la propia casa, y siempre nivel 2; con `1.0` siempre `CAPA` o `POCION`, y en 2000 tiradas las dos salen.
  - `RewardCardsTest`: nuevo → `[UPGRADE_ITEM, UPGRADE_PASSIVE, RARE]`; con objeto a 3 → `[UPGRADE_PASSIVE, RARE, OTHER_ITEM]`; con todo al máximo y 2 encontrados → `[FROGS, FROGS, FROGS]`; `apply(UPGRADE_ITEM)` sube el nivel; `apply(FROGS)` suma una carga extra; `apply(RARE)` deja un raro en `found()`; tras `apply`, `pendingCards()` vacía.
  - `GroupVoteTest`: `options` da 2 distintas; dos votos a la opción 1 y uno a la 0 → gana la 1; empate 1–1 con 200 semillas → salen las dos; sin votos → una de las dos; votar dos veces el mismo jugador → false; opción 5 → false.
  - `GroupPowerTest`: 3 jugadores con 3/2 → `steps == 2`; `aggression(2, 0.25) == 0.5`; `staticFactor(2, 0.02) == 1.04`; jugadores nuevos → 0 escalones.
- [ ] **Step 2:** FAIL. **Step 3:** implementar. **Step 4:** PASS.
- [ ] **Step 5:** Commit `feat(objetos): baúles, cartas, voto de grupo y poder`.

### Task 4: `ItemCounters`

**Files:**
- Create: `night/items/ItemCounters.java`
- Test: `night/items/ItemCountersTest.java`

**Interfaces:**
- Produces `ItemCounters(double lumosWard, double dustSeparation, double dustMemory)`:
  - `boolean lumosReady(double now)`, `void lumosUsed(double now)`;
  - `boolean dustAllowed(Vec3 at, double now)` (false si hay una nube a < separación creada hace < memoria), `void dustUsed(Vec3 at, double now)`;
  - `void clear()`.

- [ ] **Step 1: Tests:** tras `lumosUsed(10)`, `lumosReady(39)` false y `lumosReady(40)` true. Nube en (0,0,0) a t = 0: otra a (5,0,0) en t = 20 → false; a (11,0,0) → true; a (5,0,0) en t = 31 → true.
- [ ] **Step 2:** FAIL. **Step 3:** implementar. **Step 4:** PASS.
- [ ] **Step 5:** Commit `feat(objetos): contras de Slender`.

### Task 5: Guardado en `NightState` y `NightCodec`

**Files:**
- Modify: `night/NightState.java` (`Map<UUID, Loadout> loadouts`, `List<GroupBonus> voteOptions`, `GroupBonus nextBonus`, y `NightState copy()` no hace falta: se recarga del disco), `night/NightCodec.java`
- Test: `night/NightCodecTest.java` (añadir)

**Interfaces:**
- Consumes: Tasks 2–3.
- Produces: claves `casas`, `niveles`, `encontrados`, `cartas`, `voto-opciones`, `voto-ganador` (formatos de §9 de la spec). `NightState.loadouts` (LinkedHashMap), `voteOptions` (lista, vacía si no hay voto), `nextBonus` (null si no hay).

- [ ] **Step 1: Tests:** `itemsRoundTrip` (dos miembros con casas, niveles 3/2 y 2/1, una carga extra, un encontrado `CAPA:1` y otro `MAPA:2`, cartas pendientes `[RARE, FROGS, UPGRADE_PASSIVE]`, opciones de voto y ganador → igual tras ida y vuelta); `pendingSurvivesCodec`; `loads19Save`: un mapa sin ninguna clave nueva carga con `loadouts` vacío, sin opciones y `nextBonus == null`.
- [ ] **Step 2:** FAIL. **Step 3:** implementar. **Step 4:** PASS.
- [ ] **Step 5:** Commit `feat(objetos): guardado de casas y objetos`.

### Task 6: Enganches en `Game`, `Director`, `StaticModel` y `Ritual`

**Files:**
- Modify: `game/PhaseHooks.java`, `game/Game.java`, `game/Director.java`, `logic/StaticModel.java`, `night/Ritual.java`, `night/NightPowers.java`
- Create: `game/Targeting.java`
- Test: `logic/StaticModelTest.java` (añadir o crear), `night/RitualTest.java` (añadir), `game/PhaseHooksContractTest.java` (añadir), `game/GameTargetingTest.java`

**Interfaces:**
- Produces:
  - `PhaseHooks`: `default boolean targetable(UUID id) { return true; }`, `default double staticRate(UUID id) { return 1.0; }`, `default boolean onUseItem(Game g, Player p, ItemStack item) { return false; }`.
  - `Targeting.filter(List<Player> alive, Predicate<UUID> targetable)` → lista sin los que no son objetivo (pura salvo el tipo `Player`; el test usa la variante `filterIds(List<UUID>, Predicate<UUID>)`).
  - `Game`: el `Director` recibe solo los objetivo (`targetableSurvivors()`, pública); `stat.update(0.1, look, dist, hooks.staticRate(id))`; `public boolean useItem(Player, ItemStack)` → `hooks.onUseItem` si está en marcha.
  - `Director`: `void banish(long untilTick)` (quita el cuerpo; hasta ese tick, `tick` no hace aparecer ni mover a Slender, como `suspended`), `boolean banished(long tick)`.
  - `StaticModel`: `void update(double dt, boolean look, double dist, double rate)` (la subida × rate; la bajada no), `void relieve(double fraction)` (`value *= 1 − fraction`).
  - `Ritual.tryStart(carrier, owner, now, ownerCanReturn, double seconds)` (la duración de ese ritual); la sobrecarga sin `seconds` usa la del constructor.
  - `NightPowers`: el umbral de "oír correr" es `plan.sprintThreshold(phase) + bonus.applyAsDouble(id)` con un `ToDoubleFunction<UUID> sprintBonus` nuevo en el constructor (0 por defecto); Perseguir y Suplantar eligen solo entre `g.targetableSurvivors()`.

- [ ] **Step 1: Tests**
  - `StaticModelTest`: con rate 0.5 sube la mitad que con 1.0 en el mismo tiempo; la bajada sin mirar es igual con cualquier rate; `relieve(0.4)` de 50 deja 30; `relieve(1.0)` deja 0.
  - `RitualTest.customSeconds`: `tryStart(..., true, 4)` → DONE a los 4 s.
  - `PhaseHooksContractTest`: los tres enganches nuevos tienen los valores por defecto de arriba.
  - `GameTargetingTest`: `filterIds([a, b, c], id -> id != b)` → `[a, c]`; con todos fuera → lista vacía.
- [ ] **Step 2:** FAIL. **Step 3:** implementar (`Game.playStep` y `NightPowers` usan `targetableSurvivors()` donde eligen objetivo o atrapan; el resto sigue con `aliveSurvivors()`). **Step 4:** PASS (todos los tests de antes siguen en verde).
- [ ] **Step 5:** Commit `feat(objetos): enganches de objetivo, estática, uso de objetos y destierro`.

### Task 7: `NightItems` y la barra

**Files:**
- Create: `night/items/NightItems.java`, `night/items/Hotbar.java`
- Modify: `listener/GameListener.java` (clic derecho con un objeto de la noche → `game.useItem`)
- Test: `night/items/HotbarTest.java`, `night/items/NightItemsTest.java`

**Interfaces:**
- Produces:
  - `NightItems`: claves PDC `slender:objeto`, `slender:nivel`, `slender:origen`; `static ItemStack kit(Loadout l, Msg msg)` (material por tipo: `STICK`, `MAP`, `COOKIE`, `GUNPOWDER`; con 0 cargas, `GRAY_DYE` con el mismo PDC), `static ItemStack found(FoundItem f, int index, Msg msg)` (raros: `PHANTOM_MEMBRANE` y `POTION`), `static Optional<ItemType> typeOf(ItemStack)`, `static int levelOf(ItemStack)`, `static String originOf(ItemStack)`, `static Optional<Integer> foundIndex(ItemStack)`, `static ItemStack reward(Msg)` (hueco 7 de la sala), `static boolean isReward(ItemStack)`.
  - `Hotbar` (pura): `static final int KIT = 1, FOUND_0 = 2, FOUND_1 = 3, REWARD = 7`; `static int foundSlot(int index)`; `static List<Integer> freeForHeads()` (4…8).
  - `GameListener.onInteract`: tras el enganche de bloque, si el objeto de la mano es de la noche y el jugador está en una partida → `useItem`, y se cancela el evento.

- [ ] **Step 1: Tests**
  - `HotbarTest`: `foundSlot(0) == 2`, `foundSlot(1) == 3`; `freeForHeads()` no contiene 0–3.
  - `NightItemsTest`: las claves son `objeto`, `nivel` y `origen`; `NightItems.material(ItemType)` (pura) da `STICK`, `MAP`, `COOKIE`, `GUNPOWDER`, `PHANTOM_MEMBRANE`, `POTION`.
- [ ] **Step 2:** FAIL. **Step 3:** implementar. **Step 4:** PASS.
- [ ] **Step 5:** Commit `feat(objetos): objetos en la barra`.

### Task 8: `ItemEffects` — los cuatro kits

**Files:**
- Create: `night/items/ItemEffects.java`, `night/items/MapArrow.java`
- Test: `night/items/MapArrowTest.java`

**Interfaces:**
- Consumes: Tasks 1, 4, 6, 7.
- Produces:
  - `MapArrow` (pura): `static String arrow(float yaw, double dx, double dz)` → una de `↑ ↗ → ↘ ↓ ↙ ← ↖` relativa a donde mira el jugador (yaw de Minecraft: 0 = sur, 90 = oeste).
  - `ItemEffects(NightSettings set, ItemCounters counters, Msg msg)`:
    - `boolean use(Game g, Player p, ItemType type, int level)`: true si se ha usado (gasta), false si no (avisa). Varita, Mapa, Chocolate y Polvo según §5.1–5.4 de la spec.
    - `void tick(Game g)` (barra del mapa, partículas de nubes, caducar efectos), `boolean targetable(UUID id)` (false dentro de una nube viva), `double staticRate(UUID id)` (× mapStatic con el mapa abierto), `void forget(UUID id)`, `void cleanup(Game g)`.
- Notas:
  - Lumos: alcance y vista con `g.sight().staticLook(p, body.center(), body.head())` y distancia ≤ `lumosRange(level)`; `counters.lumosReady`; efecto `g.director().banish(tick + lumosAbsence·20)` y `stat.relieve(lumosStatic)`.
  - Mapa: página más cercana de `g` entre las que quedan (`Game.remainingPageLocations()`, nueva y pública); sin páginas → no gasta. En nivel 3, segunda línea con la flecha y distancia al cuerpo de Slender si está en el mapa.
  - Chocolate: `relieve(chocolateRelief(level))` a ti y a los vivos a ≤ `chocolateRadius(level)`.
  - Polvo: `counters.dustAllowed`; si el cuerpo está a ≤ `dustTooClose`, la nube no protege al que la usa.

- [ ] **Step 1: Test** `MapArrowTest`: mirando al sur (yaw 0) con la página en +z → `↑`; en −z → `↓`; en +x (este) → `←`… (mirando al sur, el este queda a la izquierda); mirando al oeste (yaw 90) con la página en −x → `↑`.
- [ ] **Step 2:** FAIL. **Step 3:** implementar. **Step 4:** PASS.
- [ ] **Step 5:** Commit `feat(objetos): varita, mapa, chocolate y polvo peruano`.

### Task 9: Raros y pasivas

**Files:**
- Modify: `night/items/ItemEffects.java` (Capa y Poción), `night/NightPhase.java` (pasivas)
- Create: `night/items/Passives.java`
- Test: `night/items/PassivesTest.java`

**Interfaces:**
- Produces:
  - `Passives` (pura): `static double staticRate(Loadout l, ItemSettings s)` (Gryffindor `1 − courage(n)`; resto 1.0), `static double sprintBonus(Loadout l, ItemSettings s)` (Slytherin `cunning(n)`; resto 0), `static double ritualSeconds(Loadout carrier, double base, ItemSettings s)` (Hufflepuff `loyaltyRitual(n)`; resto base), `static double reviveBattery(Loadout carrier, double base, ItemSettings s)` (Hufflepuff `loyaltyBattery(n)`), `static double sparkles(Loadout l, ItemSettings s, boolean groupSparkles)` (Ravenclaw `wit(n)`; con el voto "chispas" al menos `wit(1)`; si no, 0).
  - Capa: `INVISIBILITY` 20 s sin partículas, no objetivo; se rompe si corre a ≤ `capeBreak` del cuerpo.
  - Poción: `INVISIBILITY` 15 s y un `Mannequin` con el perfil de Slender (`SlenderBody` usa el mismo), que sigue al jugador cada tick; no objetivo; acaba a ≤ `potionEnd` del cuerpo; al acabar, `director.lurePlayer(id, 1.0)`.

- [ ] **Step 1: Test** `PassivesTest`: Gryffindor nivel 2 → `staticRate == 0.75`; Slytherin nivel 1 → `sprintBonus == 2`; Hufflepuff nivel 2 → `ritualSeconds(…, 8, …) == 4` y `reviveBattery == 80`; Ravenclaw nivel 1 → `sparkles == 12`; Gryffindor con voto de chispas → 12; sin voto → 0.
- [ ] **Step 2:** FAIL. **Step 3:** implementar. **Step 4:** PASS.
- [ ] **Step 5:** Commit `feat(objetos): capa, poción y pasivas`.

### Task 10: `NightPhase` con objetos

**Files:**
- Modify: `night/NightPhase.java`, `night/NightManager.java` (pasa el bono de grupo y los `Loadout` a la fase)
- Test: `night/items/ChestSpotsTest.java`

**Interfaces:**
- Consumes: Tasks 1–9.
- Produces:
  - `NightPhase` implementa `targetable`, `staticRate` (pasiva × mapa × poder del grupo) y `onUseItem`; `aggression` suma `GroupPower.aggression` y −0,5 con `SLOWER_SLENDER`; `staticFactor` multiplica por `GroupPower.staticFactor`.
  - Al empezar: `recharge` de cada `Loadout` (bono `KIT_CHARGE` = 1) y kit y encontrados en la barra (no a los espectadores); baúles (3, o 4 con `EXTRA_CHEST`) con `ChestSpots.pick`; chispas de Ravenclaw cada 2 s (`player.spawnParticle(END_ROD)` solo para él).
  - Baúles: `chest[facing=…]` con `place()` (diario de obras), clic derecho de un vivo → `ChestLoot.roll`, `addFound`, baúl fuera (restaurando el bloque) o `objeto-lleno`.
  - Ritual con `Passives.ritualSeconds` del portador y pila con `Passives.reviveBattery`.
  - `onCleanup`: `effects.cleanup`, baúles, chispas. `onLeave`: `effects.forget`.
  - `ChestSpots` (pura): `static List<BlockPos> pick(int n, List<BlockPos> candidates, double minFromSpawn, List<BlockPos> spawns, double minBetween)`.

- [ ] **Step 1: Test** `ChestSpotsTest`: con candidatos en línea cada 5 bloques, `pick(3, …, 20, [origen], 15)` da 3 a ≥ 20 del origen y ≥ 15 entre ellos; si no caben, menos (sin error).
- [ ] **Step 2:** FAIL. **Step 3:** implementar. **Step 4:** PASS.
- [ ] **Step 5:** Commit `feat(objetos): baúles y objetos en la fase`.

### Task 11: Sombrero, menú de recompensa y voto en la sala

**Files:**
- Modify: `hub/Sala.java` (atril del Sombrero en (4, 1, 26) mirando al oeste y `static BlockPos hatStand()`), `night/NightManager.java`, `ui/MenuHolder.java` (`Type.REWARD`), `ui/MenuGui.java` (clics de `REWARD` → `NightManager`), `listener/GameListener.java` (clic en el atril en la sala; objeto "Recompensa")
- Create: `night/items/RewardMenu.java`
- Test: `hub/SalaTest.java` (añadir), `night/items/RewardMenuTest.java`

**Interfaces:**
- Produces:
  - `RewardMenu` (pura en lo que se puede): `static int[] cardSlots()` = `{11, 13, 15}`, `static int[] voteSlots()` = `{20, 24}`; `static Optional<Integer> cardAt(int slot)`, `static Optional<Integer> voteAt(int slot)`.
  - `NightManager`:
    - al activar la noche, si el atril falta (sala de la 1.9), lo pone; `ItemDisplay` del sombrero (casco de cuero marrón) encima, sin persistir;
    - en cada `tick` de la sala, un miembro presente sin `Loadout` recibe casa (`SortingHat.assign` con las de la noche), título y sonido, y se guarda;
    - tras `NEXT_PHASE`: para cada miembro, `offer(RewardCards.draw(l))`; `voteOptions = GroupVote.options`; al llegar a la sala se abre el menú y se da el objeto "Recompensa" (hueco 7) si queda algo por elegir;
    - clic en carta → `RewardCards.apply` y guardar; clic en voto → `vote`;
    - al empezar la fase: cartas pendientes al azar, `nextBonus = vote.winner`, mensaje `objeto-voto`, se vacían las opciones; el bono se pasa a `NightPhase` y se borra después de esa fase;
    - clic en el atril → ficha (`objeto-ficha`).
- [ ] **Step 1: Tests**
  - `SalaTest.hatStandInside`: el atril está dentro de la caja, fuera de las zonas y no pisa el tablón ni el spawn.
  - `RewardMenuTest`: `cardAt(13) == 1`, `voteAt(24) == 1`, `cardAt(20)` vacío.
- [ ] **Step 2:** FAIL. **Step 3:** implementar. **Step 4:** PASS.
- [ ] **Step 5:** Commit `feat(objetos): Sombrero, recompensa y voto en la sala`.

### Task 12: Admin, versión 1.10.0 y entrega

**Files:**
- Modify: `command/SlenderCommand.java` (`/slender noche dar <jugador> <objeto> [nivel]` y tab), `night/NightManager.java` (`status()` con casas y niveles; `give(...)`), `src/main/resources/plugin.yml` (`version: 1.10.0`), `docs/INSTALACION.md` ("Novedades 1.10: casas y objetos"), `docs/entrega-noche.md`
- Test: `night/items/GiveArgsTest.java`

**Interfaces:**
- Produces `GiveArgs` (pura): `static Optional<FoundItem> parse(String type, String level)` (nombre del objeto sin tildes ni mayúsculas, nivel 1–3; sin nivel → 2; raros siempre 1).

- [ ] **Step 1: Test** `GiveArgsTest`: `parse("varita", "3")` → VARITA 3; `parse("CAPA", null)` → CAPA 1; `parse("pocion", "2")` → POCION 1; `parse("escoba", "1")` vacío; `parse("mapa", "7")` vacío.
- [ ] **Step 2:** FAIL. **Step 3:** implementar comando, `status`, versión y documentación (qué es cada casa y objeto, cómo se consiguen, contras, comandos y `noche.objetos`; que hace falta `/slender build vestibulo` solo si se quiere el atril construido —si no, se pone solo—).
- [ ] **Step 4:** `./build.sh` → OK; `unzip -p build/Slender.jar plugin.yml` → 1.10.0.
- [ ] **Step 5:** Entrega en `IdeaProjects\slender\` (`Slender.jar`, `INSTALACION.md`, `codigo-1.8.zip` sin `libs/`, `build/` ni `tools/hogwarts/input`, y `slender-git.zip` con el historial y la etiqueta `v1.10.0`); doc del proyecto `casas-objetos/entrega.md` con la lista de comprobación de §13 de la spec.
- [ ] **Step 6:** Commit `release: Slender 1.10.0 con casas y objetos`.
