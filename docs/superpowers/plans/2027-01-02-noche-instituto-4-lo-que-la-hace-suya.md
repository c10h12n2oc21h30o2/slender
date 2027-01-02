# Noche del instituto, entrega 4: lo que la hace suya

**Meta:** que se pueda empezar desde la estación y que no quede nada de Hogwarts: garita, textos, taquillas, misiones, timbre, tres sustos y botón del arco.

**Diseño:** `docs/superpowers/specs/2027-01-01-noche-instituto-design.md`, §5 a §10 y §12.4.
Two, 2027-01-02: «Haz el paso 4 y luego detente: Garita, textos, taquillas, misiones, timbre, tres sustos y botón del arco».

## Cómo

Las reglas de la noche no se duplican. Lo que cambia entre las dos es un dato: los textos ya van con prefijo (`instituto-`), y los iconos, sonidos y bloques de las
misiones pasan a una tabla por historia (`Props`). Lo nuevo de verdad, el timbre, es una clase pura (`BellRule`) que la fase consulta.

## Reglas que no se tocan

- Hogwarts sale igual: `HogwartsNightTest` con los mismos números, los mismos iconos y los mismos textos.
- La estación no hay que rehacerla. El paquete de sonidos no cambia.
- En Bedrock no se ven los Display: lo que haya que ver lleva partículas o bloque, y un cartel que lo explique.
- El timbre nunca mata por sí solo, y no castiga a quien ya tiene un problema encima.
- «Hay demasiada oscuridad»: la garita, bien iluminada.
- Sin commit, sin instalar.

## Qué podría fallar y nadie miraría

1. El tablón corta el diario en los primeros dos puntos: «Parte de ronda, 22:45: …» saldría partido. Prueba con los cinco textos del instituto y los siete de Hogwarts.
2. Un texto de Hogwarts que se quede sin su versión: la prueba recorre todos los mensajes y falla si alguno que se usa en la noche del instituto nombra algo de Hogwarts.
3. El timbre suena mientras uno huye de él: `BellRule` espera, y si empieza la caza a media escucha, se suspende sin castigo.
4. Uno entra o revive durante los 8 segundos: se mide desde donde aparece, no desde donde cayó.
5. El servidor se cae con casas encendidas o platos quitados: pasan por el mismo registro que el caldero (`place`) y se deshacen al arrancar.

## Tareas

1. **Garita** (`hub/Garita.build(Builder)`), con las zonas y el tablón de `Sala`. `BuildManager.buildRoom(NightStory, …)`; objetivo `garita` en `/slender build`, incluido en
   `noche-instituto`. `NightManager.built` mira también que la garita esté en pie (`Garita.standing(World, BlockPos)`). Prueba `GaritaTest`: sobre un `Blueprint`, mismas zonas libres que
   la Sala, ocho carteles del tablón, atril, puerta, suelo entero, sin salirse de la caja, luz ≥ 8 en todo el suelo, y sin un solo bloque de Hogwarts (velas del altar, aparte).
2. **Botón del arco:** `MenuGui.openModes` pone en el hueco 13 la noche del mapa (`NightStory.ofMap("instituto")`); `click` abre `night().openMenu`.
3. **`night/Props`**: icono de cada objeto, de la carta de la misión, de la luz, del perchero y bloques de la misión de las velas. `Props.of(story)`. Prueba: los de Hogwarts son los de siempre; los
   del instituto, todos distintos entre sí.
4. **Textos:** todas las claves `instituto-…`; `NightMenu.board` recibe el título del diario; `NightMenu.diary(texto)` quita la cabecera. Prueba `InstitutoTextsTest`.
5. **Misiones:** la gata, la orla, las velas y la luz de la laguna en `NightPhase`, desde `Props`.
6. **`night/BellRule`** (puro) y `BellSettings.from(noche-instituto.timbre)`: `step(now, wait, players) → Step(cue, heard)`, con `RING`, `LISTEN`, `HEARD`, `CALM`, `DROPPED`. `NightStory.bellFrom()`.
   Prueba `BellRuleTest`: suena entre 150 y 240 s; espera; oye a partir de 1,5 bloques; agachado no cuenta; premio de 20 s; se suspende; no suena en la huida.
7. **Sustos:** `Mood` gana cinco mapas y los sustos `ROLL` y `GLASS`; `RollCallAct`, `GlassAct`. El pueblo: `PhaseMap.houses()`, `bell()`, `plates()`; lo lleva `VillageLights` desde `NightPhase`.
8. **Agua:** quien la pisa vuelve al principio de la fase; la cabeza que cae en ella va al caldero.
9. Todas las pruebas, compilación limpia, ensayo (obra con la orden real, entrada por el arco, noche entera, los tres sustos, el timbre, fotos, Hogwarts) y documentos.

## Cómo quedó (2027-01-02)

- 774 pruebas bien, con la compilación limpia (en la entrega 3 eran 727). Nueve fallos metidos a propósito en lo nuevo, y los nueve los cazan.
- **Se entra por el arco** del instituto: la noche está en el hueco del medio de «Elige modo». Si falta la garita o una zona, dice qué hay que construir y no empieza nada.
- **En el ensayo:** la obra con `/slender build noche-instituto` (unos cinco minutos), la noche entera ganada sin errores, y Hogwarts, continuada y ganada, igual que antes.
- **El timbre,** medido: no suena con él suspendido; quieto o agachado, «Los pasos siguen de largo» y 20 s de calma; andando, «Te ha oído» y va a por uno.

Lo que enseñaron las fotos y las pruebas no veían:

- **Las casas encendidas no se distinguían desde arriba.** Las ventanas dan a los lados, bajo el agua. Ahora cada casa tiene cuatro claraboyas a ras del agua y lumbre en la
  chimenea, que echa humo. La prueba nueva pide que cada una se vea desde una décima parte, al menos, del suelo junto a las ventanas.
- **Al conserje del cristal no se le veía.** Tres causas: iba de azul marino; con la ventana de lado, lo tapaba la pared; y el agua que quedaba entre él y el cristal lo
  oscurecía todo, por mucha luz que se pusiera. Ahora lleva bata gris, sale en la ventana más cercana desde la que se le vea la cara (`Panes.seen`) y su hueco va sin
  agua y con luz, solo para quien mira (`Pane.hollow`).
- **Una lámpara marina de la planta inundada acababa en piedra:** el agua la trataba como un farol colgante (`Flood.WHOLE`).
- **Quien caía al agua de fuera en la fase 4 se quedaba en ella.** Ahora vuelve a donde estaba a los cinco segundos, y la cabeza que cae en ella, al caldero (`PhaseMap.flooded`).
- Al pasar de una historia a la otra quedaba un perchero olvidado en la sala anterior.

Queda por decir a una persona: si el timbre asusta o cansa, si a Xosé se le ve en el móvil, y si el humo del pueblo se nota sin que nadie lo diga.
