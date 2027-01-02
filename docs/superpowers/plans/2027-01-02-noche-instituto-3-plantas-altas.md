# Noche del instituto, entrega 3: plantas altas, pueblo y tejado

**Meta:** que la última fase tenga su propio sitio: la 2.ª y la 3.ª del A amuebladas, el pueblo bajo el agua de la pista roja y un tejado desde
el que se vea.

**Diseño:** `docs/superpowers/specs/2027-01-01-noche-instituto-design.md`, §4 («Las plantas altas de A») y §12.3.
Two, 2027-01-02: «Haz el paso 3 y luego detente: Plantas altas del A amuebladas, pueblo bajo el agua y tejado».

## Cómo

Las dos plantas se amueblan con `Interior`, igual que las demás: clases puras `RoomsA2` y `RoomsA3`. El pueblo es una clase aparte,
`SunkenVillage`, que se pone antes de echar el agua. Todo ello, solo en la copia de la fase 5.

## Reglas que no se tocan

- El instituto suelto sale idéntico bloque a bloque (`InstitutoSameTest`), y Hogwarts también (`HogwartsNightTest`).
- Nada de marcos que no sean páginas, ni Display: en Bedrock no se ven.
- Páginas: en pared interior, a la altura de los ojos, con cinco pasos libres delante y sin un cartel pegado.
- Ni un bloque de agua que se pise. Él mide tres bloques: cabe de pie en todas las salas.
- «Hay demasiada oscuridad»: cada sala tiene una luz fija. La séptima va sin lámparas, con la linterna de Xosé.
- Sin commit, sin instalar.

## Qué podría fallar y nadie miraría

1. Que un mueble tape una página, una pila o el caldero de la fase 5: las pruebas de interiores pasan a mirar también estas plantas.
2. Que el pueblo exista y no se vea desde arriba: se lanza una línea desde las ventanas a cada casa.
3. Que por la ventana abierta del 2.04 se pueda saltar: lleva barrera, y la prueba de «nadie sale de la zona» la cubre.
4. Que una casa deje un hueco seco bajo el agua: junto a cada ventana del pueblo tiene que haber agua.
5. Que lo que dicen los carteles no cuadre: se cuentan los uniformes, las orlas, las velas y los platos.

## Tareas

1. **`Interior` sirve para las plantas altas.** `static Interior upper(int floor, Sink sink)`: plano de `UpperA.plan()`, y las pilas, páginas y caldero de
   `InstitutoSections.DATA.get(4)`. Nuevo: `walls(x1, z1, x2, z2, String[]... capas)`, `inWall(x, h, z, estado)`, `frontDoor(x, z, tipo)`, `card(...)` (cartel de pie).
   Prueba: `InteriorTest` gana el edificio «alto» (plantas 2 y 3, se entra por (99, 12, 237), 17 páginas).
2. **`RoomsA2.furnish(Interior)`**, «Las mismas aulas»: barro hasta la altura de la cabeza en todas las paredes; dique de taquillas; punto de reunión; mapas;
   treinta uniformes; el examen de Xosé; sillas a la ventana; rondas de cinco en cinco; la barricada con la ventana abierta; cinco orlas.
3. **`RoomsA3.furnish(Interior)`**, «La ciudad»: el pasillo es una calle con fachadas, ventanas y puertas distintas; capilla, taberna, escuela, alcoba, telar,
   cocina y la séptima; plaza con pozo, lavadero y campanario. La mesa de la séptima, con ocho sitios (`SEATS`).
4. **`SunkenVillage`**: `HOUSES` (doce: una por página en la partida más larga), `lamps(i)` y la iglesia con su campana fuera del agua. Ventanas apagadas:
   las enciende la entrega 4.
5. **Tejado**: la terraza llega al borde este, con barandilla de reja por la que se ve el pueblo; puesto de Xosé, faroles hasta el faro; la salida, al pie del faro.
6. `suelo.gz` nuevo, compilación limpia, ensayo (obra, fotos, fase 5 completa y Slender cazando) y documentos.

## Se queda para la entrega 4

Encender una casa por página, tocar la campana y poner en la séptima tantos platos como jugadores: todo eso pasa durante la partida, con los otros sustos.

## Cómo quedó (2027-01-02)

- 727 pruebas bien, con la compilación limpia. Las nueve nuevas se han visto fallar metiendo en el código un fallo para cada una.
- **2.ª, «Las mismas aulas»** y **3.ª, «La ciudad»:** 14 salas, dos rellanos, dos pasillos, el punto de reunión, el lavadero y el campanario. Se llega andando a las
  17 páginas, a las pilas y al caldero, y Slender cabe de pie.
- **El pueblo:** doce casas con 72 ventanas apagadas (`SunkenVillage.lamps(i)`, para la entrega 4) y una iglesia cuya campana asoma del agua. Desde las ventanas a las que
  se llega andando se ve cada una de las doce.
- **El tejado** llega al borde del este con una barandilla de reja. La salida es ahora un cuadrado de 5 × 5 al pie del faro; antes era media terraza.
- Vistos en las fotos y cambiados: la laguna del suelo de mapas salía morada, y la santa de la capilla no parecía una figura.
- En el ensayo: la noche entera del instituto ganada, sin errores (en 132 s, cogiendo las páginas por orden de consola); una noche guardada de Hogwarts, continuada y ganada.
  El servidor, a 20 ticks por segundo y unos 2 ms por tick en la fase 5.
- **Slender arriba:** siete partidas con un jugador automático, a cámara rápida (cuatro aquí y tres en el A de abajo). En las cuatro últimas, con las apariciones apuntadas,
  se planta siempre a entre 28 y 34 pasos, igual en las dos zonas. El automático no lo esquiva: lo atrapó en las cuatro de arriba y en dos de las tres de abajo.
  Son pocas para hablar de dificultad: eso lo tiene que decir una persona.

Queda para la entrega 4: encender una casa por página, la campana, los platos según los jugadores, y todo lo que ya estaba apuntado en la 2.
