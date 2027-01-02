# Noche del instituto, entrega 2: las cinco zonas

> Se ejecuta aquí mismo, tarea a tarea, con pruebas antes que código. Sin commits hasta que Two lo pida.

**Objetivo:** las cinco fases del instituto construidas: copias, cierres, agua, páginas, pilas, calderos, inicios y salidas.

**Cómo:** `Campus` es el instituto de siempre sacado a una pieza común. `InstitutoSection` (un `PhaseMap`) pinta el campus y encima lo suyo, que sale de un
dato: `InstitutoSections`. El agua la pone `Flood` rellenando desde fuera sobre lo ya construido. Las pruebas miran la obra de verdad, bloque a bloque, con
`Blueprint`: un `Builder` que apunta en vez de construir.

**Diseño:** `docs/superpowers/specs/2027-01-01-noche-instituto-design.md`, §3, §4 y §9.

## Reglas que valen para todo

- El instituto suelto y Hogwarts no cambian **ni en un bloque** (`InstitutoSameTest`, sacado de la 1.22.0 antes de tocar nada).
- Java 25, sin dependencias nuevas. Versión 1.22.0 hasta la entrega 5. Nada se instala.
- Coordenadas del plano en todo (suelo de la calle, y = 1; planta n, pies en y = 2 + 5n). Página a 3 + 5n.
- Las secciones no salen en `catalog()`, ni se puede entrar en ellas sueltas.

## Lo que se decide aquí (y no estaba en el diseño)

- **Fase 5:** la planta baja del A también se inunda. Así, por el hueco de la escalera se ve el agua «en el último escalón»; el hueco lleva barrera.
- **Fase 2:** el patio interior del B no tenía puerta. Se abren dos, al norte y al sur: es zona de juego y queda seco.
- **Fase 1:** fuera casi no hay paredes. Se añaden tablones de anuncios con tejadillo y farol, que dan sitio de página y luz. Ninguna página de fuera queda a oscuras.
- **Plantas 2.ª y 3.ª:** el mismo reparto que la 1.ª (siete salas por planta). En la 2.ª son las mismas aulas; en la 3.ª serán las siete casas. Aquí van vacías.
- `/slender build noche-instituto` se adelanta a esta entrega (sin la garita): sin él no se pueden construir.

## En qué fijarse

1. Quien salta la reja o la barrera del patio no sale de la zona.
2. El agua no entra por una puerta, una ventana o el paso cubierto.
3. Una página, pila o baúl al otro lado de la puerta de salida, a la que solo se llega al acabar.
4. Construir una fase con una noche en marcha en esa fase: se rechaza, como hoy.
5. El plugin arranca aunque falte o esté roto el fichero de suelos: se avisa y siguen los demás mapas.

## Tarea 1. La pieza común

- `Builder` deja de ser `final`. Prueba: `Blueprint` (en test) y `InstitutoSameTest` con la huella de la 1.22.0.
- `Campus.paint(Builder b, Map<String, FloorPlan> plans) -> Schematic`: pegar, plantas, muebles, exterior y farolas, **en el mismo orden** que hoy.
  `InstitutoBuilder.build` lo usa.
- Comprobar: `InstitutoSameTest` sigue bien.

## Tarea 2. Los datos de cada zona

- `InstitutoSections.Section`: `id, name, icon, phase, bounds{x1,z1,x2,z2}, fallY, water, spawns, pages, batteries, altar, gate, gateBlock, exit (Zone)`.
- `InstitutoSections.all() -> List<MapBuilder>`, ids los de `NightStory.INSTITUTO.sections()` y en ese orden.
- `InstitutoSection implements PhaseMap`: `origin` = (1000·(fase−1), 64, 12000); `radius` 232; `slenderCanStand`; suelo de `maps/instituto/suelo.gz`.
- Pruebas (`InstitutoSectionsTest`): ids y orden; 12 páginas o más (14 en la última); 10 pilas o más; nada construido fuera de `clearBox`; los orígenes no se
  pisan entre sí ni con Hogwarts.

## Tarea 3. Cierres, pasos y agua

- `InstitutoSeals`: saco y tablón en las ocho puertas; paso cubierto de 6 bloques en las fases 2, 3 y 4; barrera sobre la reja y valla en la calle en la fase 1.
- `Flood(Zone box, Cells cells, List<BlockPos> from)`; `static Kind kind(String state)`: `EMPTY` (se llena), `POROUS` (se anega), `SHUT` (para). Cristal y puerta paran.
  `boolean run(int cells)` avanza y dice si ha acabado. `Builder.flood(...)` lo encola; `BlockQueue.floodJob` lo hace por tandas en el mundo.
- Pruebas (`FloodTest`): no cruza cristal ni puerta; anega la reja; no sube de nivel; quita la mitad de arriba de la hierba alta; acaba en tandas igual que de una vez.
- Prueba en las cinco obras: ni una casilla de agua dentro de los planos en las fases 2 a 4, ni en la zona de juego de la 5; agua en el patio al nivel que toca.

## Tarea 4. Plantas altas de A

- `A2.txt`, `A3.txt`, `A4.txt` (la terraza del tejado) y `UpperA.plan()`: A0 + A1 con la escalera nueva + A2 + A3 + A4. `UpperA.ROOMS`: siete por planta.
- Prueba: `plan().problems()` vacío; ninguna sala sin una lámpara encendida; se llega de la 1.ª al faro.

## Tarea 5. Páginas, pilas, calderos, inicios y salidas

- Sitios elegidos sobre la obra con una lista de candidatos y revisados uno a uno.
- Pruebas (`InstitutoSectionsTest`), sobre la obra de verdad y con el `WayOut` del juego:
  - se llega andando desde el inicio a cada página, pila y caldero **con la puerta cerrada**, y a la salida solo con la puerta abierta;
  - cada página está a la altura de los ojos, con pared detrás, sin cartel encima y con cinco pasos libres delante;
  - dos páginas de la misma planta, a 8 bloques o más; en una sala no hay más de dos;
  - las de fuera tienen luz a 6 bloques o menos;
  - no se sale de `bounds` andando ni saltando;
  - ocho inicios libres, todos unidos.

## Tarea 6. El suelo

- `FloorTable.read/write` (`maps/instituto/suelo.gz`): por sección, las casillas a las que se llega con la puerta cerrada, en seco.
- Prueba: el fichero es el que sale de la obra; si no, la prueba deja el bueno en `build/suelo.gz` y lo dice.

## Tarea 7. Enchufarlo

- `SlenderPlugin`: las cinco entran en `builds()`, no en `catalog()`. `/slender join` no las conoce. `build noche-instituto` = las cinco.
- Pruebas: `catalog` sin secciones aunque estén construidas; `expandBuildTargets("noche-instituto")`; `NightStory` y los mapas dicen los mismos ids.

## Tarea 8. En el ensayo

- Construir las cinco, mirar tiempo y tamaño, entrar en cada fase con `/slender noche`, fotos desde dentro y desde fuera, y pasar de una a otra por su salida.

## Queda para después

- Muebles de las plantas altas, pueblo y tejado (3); garita, textos, misiones, timbre, sustos, `Mood`, botón del arco (4).

## Cómo quedó (2027-01-01)

- 718 pruebas bien, con la compilación limpia. El instituto suelto sale idéntico bloque a bloque, y una noche guardada de Hogwarts se continúa y se gana igual.
- **70 sitios de página** (13 en cada una de las tres primeras fases, 14 en la cuarta y 17 en la última) y 52 pilas. Con la puerta cerrada se llega andando a
  todo; a la salida, solo con la puerta abierta; y nadie sale de la zona. Lo prueban `InstitutoSectionsTest` e `InstitutoFloorTest` sobre la obra de verdad.
- 17 de las 70 páginas no tenían cerca ninguna lámpara fija (fundidas o que parpadean): cada página lleva encima una luz invisible de nivel 8. En el patio hay 18 farolas más,
  4 tablones con farol y 6 faroles en el suelo.
- En la última fase se empieza mirando al agua y a la escalera; al principio se empezaba de cara a una pared.
- **Un fallo de antes, arreglado:** al construir sobre terreno nuevo, el servidor se paraba más de 10 s por mapa, porque cada trozo se sujetaba antes de haber
  llegado. En el portátil habría sido peor. Ahora se sujeta al llegar (`Terrain`, `TerrainTest`), y el plano, que eran otros 4 s, se dibuja aparte. Construyendo
  las cinco en el PC no hay ni un aviso de parada: unos 30 s por zona, a 19,9 ticks por segundo. Vale para todos los mapas.
- Si una obra falla, se dice (`build-failed`) y se puede volver a intentar; antes se quedaba en «ya se está generando otro mapa» hasta reiniciar.
- Las cinco ocupan 66 MB en el disco.
- `/slender build all` también construye estas cinco: unos tres minutos más.
- En el ensayo: una noche entera, de la fase 1 al amanecer, cada una por su salida; cinco filas de fase y una de noche ganada en el diario; ningún error.
  Para eso se puso un suelo provisional donde irá la garita: **sin ella no se puede jugar**, y tampoco hay botón para empezarla. Las dos cosas son de la entrega 4.

Queda igual para después: los textos siguen siendo los de Hogwarts (Filch, las casas, los braseros), el sombrero de la sala y los iconos.
