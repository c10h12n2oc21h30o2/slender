# Slender dobla esquinas, más sustos y páginas a la vista: entrega (Slender 1.22.0)

Pedido por Two el 2026-12-31, tras el repaso general: «si empieza, haz también "lo que puede esperar" y busca más cosas», «revisa
que las páginas se coloquen bien en las paredes interiores y a la vista y altura de jugadores, y revisa también el mapa del
merodeador». Las specs: `docs/superpowers/specs/2026-12-31-dobla-esquinas-design.md` y
`docs/superpowers/specs/2026-12-31-mas-sustos-por-mapa-design.md`.

## Qué hay

### Slender

- **Dobla esquinas.** Bajo techo se quedaba en la primera pared; ahora va por el camino hasta ti. A la misma velocidad de
  siempre, quieto si lo miras y sin nadar. De cerca se le oyen los pasos, y las puertas que cruza se abren solas.
- **Dificultad para dos.** Entre la de uno solo y la de grupo (`game.duo`). Y sigue a los que quedan vivos: el último ya no se
  enfrenta a lo que era para cuatro.

### Sustos

Cada mapa tiene ahora **tres sustos propios** en vez de uno, y en cada partida salen en otro orden. Los nuevos:

| Susto | Qué pasa | Dónde |
|---|---|---|
| Huellas | Aparecen solas en el suelo y vienen hacia ti | Terrenos, Gran Comedor, Mazmorras, Ala Este, Torres |
| Puerta | Llaman. Si miras, se abre y no hay nadie | Sanatorio, Mazmorras, Ala Este, Aulas |
| Vueltas | Algo corre a tu alrededor hasta que se para | Bosque, Maizal |
| Murciélagos | Salen en tromba de donde está él | Bosque, Terrenos, Patio, Torres |
| Clase | Unos alumnos de espaldas; si los miras, se giran todos a la vez | Gran Comedor, Aulas |
| Pacientes | Lo mismo, en bata | Sanatorio |
| Armaduras | Lo mismo, con armaduras | Patio |
| Corro | Lo mismo, con espantapájaros | Maizal |

`/slender susto <cuál> [jugador]` (admin) lanza el que quieras a quien esté en una partida; el tabulador los enseña.

### Páginas

Revisadas las 145 de los diez mapas con copias de los mapas: a qué altura están, en qué pared y desde cuántos sitios se ven.

- El bosque, el sanatorio y el maizal estaban bien.
- **En Hogwarts se han movido 52 de 95.** Muchas estaban detrás de estanterías, dentro de un retrete, entre trampillas o en
  huecos entre rocas, y solo se veían pegándose a ellas. Ahora están en una pared lisa de la misma sala o del pasillo de al
  lado, a la altura de los ojos, y casi todas se ven desde 40 sitios o más. «Peñas del jardín» pasa a ser «Muro del jardín».

### Mapa del Merodeador

- **Te lleva por los pasillos.** Antes señalaba en línea recta, a través de las paredes, y la página «más cercana» podía estar
  tres pisos más arriba. Ahora es la más cercana andando, la distancia es la que vas a andar y la flecha sigue el camino.
- Si está en otro piso, lo dice: «(5 arriba)». El libro de La Noche Entera lo cuenta en la página 34.

### Arreglado de paso

- Un inventario guardado que no se puede leer se aparta con otro nombre en vez de borrarse.
- Con Lumos, Slender ya no puede suplantar a nadie mientras está desterrado.
- Las cabezas que no caben se guardan, la carta dice qué objeto has conseguido, el menú de premios se cierra al empezar la
  fase, el atril avisa si no tienes casa y `/slender noche dar` explica cada fallo.
- Un baúl ya no cae donde aparece quien revive, los objetos no se quedan congelados en la pantalla final y la nube de polvo se
  va con su dueño.
- Mientras se construye un mapa ya no se puede entrar en él. Antes, quien entraba se quedaba con el mapa viejo hasta reiniciar.

### Instituto entero, por dentro

Los cuatro edificios, cada sala con su historia. En el A, 16 salas y los pasillos en la planta baja; arriba, la
biblioteca, el laboratorio, el seminario, cinco aulas, la exposición del pasillo y la enfermería. En el B, la fiesta del
vestíbulo, el comedor, la cocina, música, plástica, cinco aulas y los aseos. En el C, el salón de actos, los tres talleres,
informática, la secretaría, los departamentos, trece aulas y una sala sin puerta: allí te esperan a ti. En el
polideportivo, la pista se ha hundido y debajo del agua está el pueblo; en los vestuarios, la alineación y una ducha ocupada.
La spec, sala por sala: `docs/superpowers/specs/2026-12-31-instituto-interiores-design.md`.

De paso: todas sus luces estaban marcadas como «parpadean solas», y por eso ni se apagaban al acercarse él ni funcionaba el
susto del apagón. Ahora la mitad son normales, una de cada cuatro parpadea y una de cada cuatro está fundida.

Para estrenarlo:

- **Su puerta se abre sola** al construirlo. Se había perdido al borrar el mapa en octubre, aunque el arco sigue en la estación.
- **Las 20 páginas**, a la altura de los ojos y con sitio delante: no se mueve ninguna. A las 21 pilas se llega andando; dos
  estaban tapadas por la hierba y se han movido.
- **Más pilas en los mapas muy grandes.** Con seis, la más cercana a una página quedaba a 104 bloques andando de media. En el
  instituto salen ahora 11; en los demás mapas, las seis de siempre (`game.batteries-per-game`).
- **El camino a la salida gasta menos procesador.** En el PC, para el instituto: la primera vez, de 4,0 a 2,9 s; las siguientes,
  de unos 3 a poco más de 1 s. Da lo mismo que antes, sitio por sitio, en 1.074 mundos al azar y en el propio instituto. Mientras
  se calcula, el servidor no se para.

## Instalar

1. Copia `Slender.jar` a `plugins/` y reinicia. `/version Slender` debe decir **1.22.0**.
2. **Hay que reconstruir las siete secciones de Hogwarts** para que las páginas cambien de sitio, sin nadie jugando:
   `/slender build hw_terrenos`, `hw_comedor`, `hw_mazmorras`, `hw_ala_este`, `hw_patio`, `hw_aulas` y `hw_torres`.
   Los demás mapas no se tocan.
3. Para estrenar el instituto, también sin nadie jugando: `/slender build instituto`. Tarda menos de un minuto en el PC y algo
   más en el portátil, y al acabar deja abierto su arco de la estación.
4. El paquete de sonidos es el mismo: nadie se lo vuelve a bajar y `Slender-Geyser.jar` puede quedarse como está.
5. El config se completa solo con `game.duo` y `slender.dobla-esquinas`.

## Desviaciones respecto a las specs

- Las huellas, el grupo y las puertas llevan reglas de más, salidas del ensayo. Están al final de su spec.

## Arreglado al ensayar

En un servidor aparte, con un cliente de verdad:

- Las chispas de Ravenclaw daban un error cada dos segundos, porque aún pedían las páginas a una función que ya no estaba.
- En las escaleras se te ponía encima sin poder cogerte.
- El libro de la Noche no tenía la nota de la 1.22.
- Al entrar en el instituto a medio construir, la partida solo encontraba 21 lámparas de 180: de ahí lo de no dejar entrar.
- En la primera planta del instituto: los niños del escondite inglés eran sábanas tan finas que no parecían nadie, los tanques
  del laboratorio estaban a oscuras y dos fotos de la exposición no se distinguían.
- En el edificio B: los paraguas parecían sombreros, el cuerpo de barro primero un poste y luego un animal, y las piernas del
  guardarropa no se veían.
- En el edificio C: el traje parecía un animal de cuatro patas, las fotos del cuarto oscuro iban de derecha a izquierda, los
  sustitutos eran bultos de lana y las cabezas de la sala sin puerta no asomaban por la ventana.
- En el polideportivo: las vigas tapaban el marcador, el pueblo no se distinguía bajo el agua y los vestuarios no tenían luz.
- Un cartel de la primera planta del edificio A colgaba del aire. Lo encontró la prueba nueva de los carteles.

## Probar en el servidor

- [ ] En el instituto: el pueblo bajo el agua, visto desde un móvil, y si 11 pilas son bastantes.
- [ ] Con un móvil: los grupos de figuras, las huellas y las puertas que se abren solas.
- [ ] Dos jugadores: que se note más fácil que con cuatro.
- [ ] El Mapa del Merodeador en una noche de verdad.
