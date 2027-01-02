# Instalar Slender (v1.23.0)

1. Copia `Slender.jar` a la carpeta `plugins/` del servidor (desde tu PC):
   `scp C:\Users\kivi2\IdeaProjects\slender\Slender.jar USUARIO@IP:RUTA_DEL_SERVIDOR/plugins/`
   Y `Slender-Geyser.jar` a la carpeta `extensions/` de Geyser: con él, en el móvil se ve la figura y se oyen las voces.
2. Reinicia el servidor (no uses /reload) y Geyser. `/version Slender` debe decir **1.23.0**.
3. No hace falta importar `slender` en Multiverse: el plugin crea y carga el mundo él solo en cada arranque.
   (Si aun así lo quieres en Multiverse: `/mv import slender normal --generator Slender --skip-folder-check`,
   pero entonces Multiverse puede forzar modo supervivencia en ese mundo.)
4. (Opcional) Grupo propio de Multiverse-Inventories para `slender`:
   `/mvinv create-group slender slender all`
   El plugin ya guarda y devuelve tu inventario al entrar y salir, así que esto es solo una capa extra.
5. Slender sale ya con su figura de tentáculos y la máscara de El Hueco (`docs/el-hueco.png`), que va dentro del
   plugin: no hay que hacer nada. Los de Bedrock ven la misma figura si Geyser lleva `Slender-Geyser.jar`; si no, a El
   Hueco entero.
   (Opcional) Para ponerle otra skin, aunque el servidor sea offline / AuthMe (la figura usa solo la cara):
   1. Con una cuenta de Java **comprada** (tuya o de un amigo), en el launcher oficial → Skins → añade la que quieras
      (modelo clásico) y póntela.
   2. En el servidor (o en consola): `/slender skin <nombre de esa cuenta>`.
   3. Esa cuenta ya puede volver a su skin de siempre: Slender se queda con la nueva.
   - Otras formas: entrar desde Bedrock con la skin puesta y escribir `/slender skin` sin nombre,
     o https://mineskin.org pegando *value* y *signature* en `slender.skin` del config.
   - Con `slender.body: enderman` en el config, los que no ven la figura ven un Enderman (y todos, si además pones
     `slender.figura: false`).
6. Genera el vestíbulo y los mapas (uno detrás de otro): `/slender build all`
   (solo el vestíbulo: `/slender build vestibulo`). Con las 7 secciones de Hogwarts y las 5 zonas de la
   Noche del instituto, `all` tarda unos 30–40 min.

## Novedades 1.23.0: la Noche del instituto

Para tenerlo: cambia el jar, reinicia y, **sin nadie jugando**, `/slender build noche-instituto` (3 min en el PC,
algo más en el portátil). Construye sus cinco zonas y la garita en su propio sitio del mundo `slender`: no toca la estación, ni los
mapas, ni Hogwarts. El config se completa solo, las noches de Hogwarts guardadas siguen valiendo y el paquete de sonidos es el mismo:
nadie tiene que bajárselo otra vez, y `Slender-Geyser.jar` puede quedarse como está.

- **Otra historia para el modo noche**, de cinco fases: el patio y el pabellón, los edificios B, A y C, y las plantas de arriba del A
  con el tejado. Se entra por el arco **INSTITUTO** de la estación: en «Elige modo», la vela del centro. Hasta que se construya, el
  botón dice qué orden falta.
- **Solo hay una noche en marcha a la vez**, contando la de Hogwarts. Cada uno puede tener guardada una de cada.
- **El agua sube** en cada fase, por fuera. Quien cae en ella vuelve a un sitio seguro a los 5 s.
- **El timbre**, desde la fase 2: suena 4 s y escucha 8. Quien se mueva de pie queda oído y la siguiente aparición va a por esa
  persona. Nunca mata por sí solo.
- **La garita de Xosé**, en vez de la Sala; **taquillas** en vez de casas, con los mismos números; y sus propias misiones.
- **Tres sustos nuevos** en la noche y el pueblo del fondo, que se enciende casa a casa.
- **Libro nuevo:** `/slender libro instituto [jugador]` (30 páginas). La guía y «La Noche Entera» también cambian; los ya repartidos, no.
- **Para ajustarlo**, en el config: `noche-instituto.timbre` (`cada-min: 0` lo quita). Lo demás sale de `noche`, igual para las dos.
- **Órdenes de admin:** `/slender noche fase N` admite de 1 a 5 en el instituto y de 1 a 7 en Hogwarts; `/slender build garita` la
  reconstruye sola.

Si hubiera que volver a la 1.22.0: esa versión no conoce esta noche, así que las noches del instituto guardadas saldrían como de
Hogwarts. Aparta antes de `plugins/Slender/noches/` los ficheros que digan `historia: instituto`, y de `plugins/Slender/maps/` los `ins_*.yml`.

## Novedades 1.22.0: Slender dobla esquinas, tres sustos por mapa y las páginas a la vista

Para tenerlo: cambia el jar y reinicia. El config se completa solo y el paquete es el mismo: nadie tiene que bajárselo otra vez.
Para que las páginas de Hogwarts cambien de sitio, **reconstruye sus siete secciones** sin nadie jugando:
`/slender build hw_terrenos`, y lo mismo con `hw_comedor`, `hw_mazmorras`, `hw_ala_este`, `hw_patio`, `hw_aulas` y `hw_torres`.

- **Slender dobla esquinas.** Bajo techo se paraba en la primera pared; ahora va por los pasillos hasta ti, a la velocidad de
  siempre. De cerca se le oye venir y las puertas que cruza se abren solas. Si lo miras, sigue quieto.
- **Dificultad para dos**, entre la de uno y la de grupo. Y cuando solo queda uno vivo, se le trata como a quien juega solo.
- **Tres sustos propios por mapa** en vez de uno, y en cada partida en otro orden: huellas que vienen hacia ti, una puerta a la
  que llaman, algo que corre a tu alrededor, murciélagos, una clase de espaldas, pacientes, armaduras y espantapájaros.
- **`/slender susto <cuál> [jugador]`** (admin) lanza uno a quien esté en una partida. Con el tabulador salen todos.
- **Las páginas de Hogwarts se ven.** 52 de las 95 estaban tras muebles, en retretes o entre rocas, y ahora están en una pared
  a la altura de los ojos. En los otros tres mapas ya estaban bien.
- **El Mapa del Merodeador te lleva por los pasillos** a la página que quede más cerca andando, y dice si está arriba o abajo.
  El libro de La Noche Entera lo cuenta en la página 34; los que ya estén repartidos no cambian.
- **No se entra en un mapa mientras se construye.** Antes, quien entraba durante un `/slender build` se quedaba en un mapa a
  medio hacer, y la partida seguía con el mapa viejo hasta reiniciar.
- **El instituto, listo para estrenar.** Todas sus salas son nuevas y cada una cuenta algo distinto. Constrúyelo sin nadie jugando
  con `/slender build instituto`: al acabar, su arco de la estación se abre solo.
- **Más pilas en los mapas muy grandes**: 11 por partida en el instituto. En los demás siguen siendo las de
  `game.batteries-per-game`.
- **Para ajustarlo**, en el config: `game.duo` y `slender.dobla-esquinas` (`false` lo deja como antes).

## Novedades 1.21.0: quien juega solo ya no se salta los poderes de las fases 4 y 6

Para tenerlo: cambia el jar y reinicia. No hay que reconstruir nada, el config se completa solo y el paquete es el mismo de la
1.20.2: nadie tiene que bajárselo otra vez, y `Slender-Geyser.jar` puede quedarse como está.

En La Noche Entera, esos dos poderes necesitan a otro jugador. Ahora, si la fase la empieza **una sola persona**, hay otros en
su lugar. En grupo no cambia nada.

- **Desde la fase 4, te quita la cabeza.** La primera vez que vas a morir en la fase, ves la muerte de siempre pero despiertas
  sin cabeza a unos 20 bloques. La tuya brilla y te llama desde donde caíste: tienes 30 segundos para recogerla, con una flecha
  que te lleva. Mientras te falta no puedes coger páginas ni salir, y el reloj de la partida se para. Si llegas, sigues sin
  gastar vela; si no, mueres. A la segunda mueres directamente.
- **Desde la fase 6, te sigue tu doble.** Alguien con tu nombre y tu linterna repite el camino que acabas de hacer. Se deshace
  alumbrándolo de frente dos segundos. Si te alcanza, es él: susto y estática, pero no te mata. A los 30 segundos se va solo.
- **Para ajustarlos o quitarlos**, en `noche:` del config: `sin-cabeza` (`segundos: 0` lo quita) y `doble` (`prob: 0` lo quita).
- El libro de La Noche Entera lo cuenta en las páginas 25 y 28.
- **Al empezar una fase** ya no se queda abierto el menú de las cartas si no habías elegido, y el título cabe entero en la
  pantalla.

## Novedades 1.20.2: las voces de mujer ya no suenan a robot

Para tenerlo: el paquete nuevo (`paquete/Slender-….zip`) tiene que estar ya en GitHub; cambia el jar y `Slender-Geyser.jar`, y
reinicia el servidor y Geyser. No hay que reconstruir nada ni tocar el config.

- **Las 70 páginas que lee una mujer suenan de tres maneras nuevas**, según lo que dicen: al oído y casi sin voz, rota, como
  quien ya no puede más, y a dúo con un hombre muy grave. En todos los mapas salen las tres.
- Las páginas que lee un hombre, los susurros y las frases de cada mapa siguen igual.
- El paquete ha cambiado, así que cada jugador se lo vuelve a bajar al entrar, una vez: 6 MB en Java y 4,8 en el móvil.
- En el móvil, un paquete nuevo sustituye siempre al que se tuviera guardado. Antes podía quedarse el viejo.

## Novedades 1.20.1: el paquete llega desde el primer arranque

Al pasar de la 1.19.0 o de una anterior a la 1.20.0, el primer arranque leía vacía la dirección del paquete y no se lo mandaba a
nadie hasta usar `/slender reload` o volver a reiniciar. Ya no pasa.
Si tienes la 1.20.0 en marcha y el registro dice «Paquete propio (…) publicado», no hace falta cambiarla: en lo demás es igual.

## Novedades 1.20.0: habla

Para tenerlo: el paquete (`paquete/Slender-….zip`) tiene que estar ya en GitHub; cambia el jar, pon `Slender-Geyser.jar` en
las extensiones de Geyser y reinicia los dos. No hay que reconstruir nada, y el config se completa solo.
Si saltas desde la 1.16.0, haz además el `/slender build hw_ala_este` de la 1.16.1.

- **Slender habla:** alguien lee cada página que cogéis, los susurros se entienden y en cada mapa dice una frase suya. Las voces
  están hechas aquí.
- **La estática es de tele de verdad**, y con mucha se le ve dentro.
- **En el móvil se ve la misma figura que en Java**, en vez del muñeco. La estática, allí, es bruma y temblor.
- **Va en un paquete de recursos** que se baja solo al entrar: 5,7 MB en Java y 4,5 en el móvil, una vez. Quien no lo tenga
  juega como en la 1.19.0.
- **Para mirarlo sin jugar** (admin): `/slender ver [jugador]` enseña la figura y la estática; `/slender oir`, todos los
  sonidos; `/slender paquete`, quién lo tiene puesto.
- **Las reglas son las mismas:** ni la dificultad ni el tiempo cambian.
- **Para ajustarlo o apagarlo**, la sección `paquete` del config: `enviar`, `url`, `voces` (`false`: nadie habla) y
  `figura-movil`. Después, `/slender reload` (corta la partida que haya).

## Novedades 1.19.0: cada mapa da miedo a su manera

Para tenerlo: cambia el jar y reinicia. No hay que reconstruir nada, y el config se completa solo.
Si saltas desde la 1.16.0, haz además el `/slender build hw_ala_este` de la 1.16.1.

- **Nadie se queda atrapado.** Quien cae donde no hay salida (el lago de Terrenos, un foso de las Mazmorras) vuelve solo, a
  los cinco segundos, a donde estaba antes de caer.
- **Anochece mientras jugáis:** se empieza al caer la tarde, cada página trae la noche y la huida es con el cielo rojo. Hay
  bruma, y se ve más lejos que antes.
- **Las lámparas avisan.** Si Slender anda cerca, los faroles se ponen azules y lo demás se apaga. Las de alrededor de una
  página cogida ya no vuelven: por ahí ya habéis buscado.
- **Las puertas se cierran solas** a tu espalda, de vez en cuando. Al acabar la partida, todas vuelven a como estaban.
- **Cada mapa tiene su sonido de fondo y su susto**, sacado del diario de Filch o de los carteles. Sale una vez por partida.
  Mejor que lo descubran jugando; están contados en `docs/entrega-ambiente-por-mapa.md`.
- **La linterna alumbra desde el primer segundo.** Antes, al empezar, no lo hacía hasta que te movías.
- **Las reglas son las mismas:** ni la dificultad ni el tiempo cambian.
- **Para ajustarlo o apagarlo**, la sección `ambiente` del config: `hora`, `niebla` (`poca`, `normal` o `mucha`), `luces`,
  `puertas`, `fondo`, `susto-propio` y `rescate-segundos`. Después, `/slender reload` (corta la partida que haya).

## Novedades 1.18.0: ya no es un muñeco, y la estática se ve

Para tenerlo: cambia el jar y reinicia. No hay que reconstruir nada, y el config se completa solo.
Si saltas desde la 1.16.0, haz además el `/slender build hw_ala_este` de la 1.16.1.

- **Slender tiene forma propia** (`docs/la-figura.png`): encorvado, cuello largo, la máscara ladeada, garras y ocho
  tentáculos. Recogido mientras nadie lo mira; al mirarlo se abre. Cuando te persigue o te atrapa, las garras van por
  delante. No hay que descargar nada.
- **Nieve de tele a pantalla completa:** motas con poca estática, ráfagas a partir de la mitad y casi todo el rato cuando
  estás a punto de morir. También al desaparecer un susto y al final de la muerte.
- **Las reglas son las mismas:** las distancias, la velocidad y lo que tarda en subir la estática no cambian. Eso sí, con
  la estática alta se ve peor.
- **En Bedrock** sigue saliendo El Hueco y no hay nieve: el móvil no pinta ninguna de las dos cosas. En Java, la figura
  pide la 1.19.4 y la nieve la 1.21.2.
- **Para apagarlo:** `slender.figura: false` (vuelve el muñeco para todos) y `static.nieve: false`, y `/slender reload`.
- **Epilepsia:** la nieve nunca pasa de tres destellos por segundo, pero si a alguien le molesta, quítala.

## Novedades 1.17.0: que dé miedo

Para tenerlo: cambia el jar y reinicia. No hay que reconstruir nada, y el config se completa solo.
Si saltas desde la 1.16.0, haz además el `/slender build hw_ala_este` de la 1.16.1.

- **Slender ya es El Hueco**, y no un Enderman. Si en el config hay otra skin puesta, manda esa.
- **Morir se ve.** Se corta el sonido, te gira la cabeza hacia él, se te echa encima con la cara iluminada y todo se va
  a negro. Son 2,5 s, y el resultado sale después. Antes la cara quedaba a menudo dentro de una pared o tapada por el
  título.
- **Los sustos llevan ritmo:** calma, ruidos cada vez más seguidos, cinco segundos de silencio, el susto y un respiro.
  Uno cada dos minutos al empezar y cada minuto y pico al final. Si el Slender de verdad anda cerca, esperan.
- **Cinco sustos que no se repiten hasta salir todos:** lo ves lejos; oyes pasos detrás y, si te giras, está ahí; se va
  la linterna y al volver lo tienes delante; cruza de lado a lado; y, tras coger una página, está a tu espalda. Cada uno
  ve los suyos, y no matan. `game.scares`: `2` = el doble, `0` = ninguno.
- **Se oye lo que tenía que oírse.** La mitad de los ruidos propios de los mapas y el cuerno de la huida llegaban tan
  flojos que no los oía nadie. Slender cruje al quedarse quieto y al echar a andar, la estática sisea más cuanto más
  sube, y los ambientes ya no se amontonan. En Java se calla la música del juego durante la partida.
- **Perderse ya no te condena jugando solo.** El enfado por no encontrar páginas va al ritmo del reloj de la partida y
  suma 3 como mucho. En Terrenos llegaba a 7. Se ajusta con `game.anger-seconds`, `game.solo.max-anger` y
  `noche.enfado-cada`.
- **Los rótulos grandes caben en la pantalla**: si la frase es larga, va más pequeña o en dos veces.
- **Registro:** al acabar cada partida, una línea en la consola con el tiempo, las páginas, de qué se ha muerto y los
  sustos que han salido y se han visto.

## Novedades 1.16.1: la nota del gramófono

Para tenerlo: cambia el jar, reinicia y `/slender build hw_ala_este` (unos 4 min).

- La nota del gramófono (ala este) no se veía nunca: estaba en la celda del marco de la página «Aula de castigo» y la
  construcción la borraba. Se corre a la pared de al lado.

## Novedades 1.16.0: la flecha te lleva, rejas que cierran y notas que se leen

Para tenerlo: cambia el jar, reinicia y reconstruye cinco secciones de Hogwarts, una detrás de otra (unos 20 min):
`/slender build hw_mazmorras`, `hw_comedor`, `hw_patio`, `hw_torres` y `hw_terrenos`.
El ala este, las aulas, el bosque, el sanatorio y el maizal no hace falta.

- **La flecha de la huida sigue los pasillos.** Indica por dónde ir y la distancia que queda andando, no en línea
  recta. El camino se calcula al empezar la partida; hasta que está, o si no lo hubiera, apunta en recto como antes.
- **La huida dura según lo que quede por andar** al que esté más lejos de la salida. Nunca menos que antes.
- **Las rejas del patio y las mazmorras cierran de verdad.** Antes se pasaba por al lado. La página de la Sala de los
  cromos se corre un bloque para quedar a este lado de la reja.
- **Las notas se leen.** Cinco estaban donde no las podía leer nadie; ahora están a la altura de los ojos. La pista de
  la torre del reloj queda cerca del punto de salida de Terrenos.

## Novedades 1.15.0: todo al alcance, más tiempo, más luz y la linterna quieta

Para tenerlo: cambia el jar, reinicia y reconstruye las 7 secciones de Hogwarts, una detrás de otra (unos 25–35 min):
`/slender build hw_mazmorras`, `hw_comedor`, `hw_ala_este`, `hw_patio`, `hw_aulas`, `hw_torres` y `hw_terrenos`.
El bosque, el sanatorio y el maizal no hace falta.

- **Todo está donde se llega.** En Hogwarts había 10 páginas y 18 pilas en sitios a los que no se llega andando, o de
  los que no se vuelve. Están en el sitio bueno más cercano, con su marca del tablón y su sonido. El bosque, el
  sanatorio y el maizal estaban bien.
- **Más tiempo.** Coop 20 min (antes 15), ASIM 14 (antes 10), la huida al menos minuto y medio (antes 1) y LA NOCHE
  ENTERA 4 min + 1,5 por página (antes 3 + 1). Además, según los supervivientes: solo ×1,5, dos ×1,25 y tres ×1,1
  (`game.tiempo-por-jugadores`). La linterna dura unos 11 min (antes 8).
- **Se ve.** Se quita el efecto Oscuridad de toda la partida (`game.oscuridad-permanente: true` lo devuelve), la niebla
  empieza más lejos y se cierra menos, y Hogwarts tiene una luz tenue e invisible en salas y pasillos
  (`build.luz-ambiental: 8`; con 0, sin ella; se pone al construir).
- **La linterna ya no baila.** El foco se queda quieto mientras no gires unos 10°, avanza de bloque en bloque al andar,
  no salta al pasar ante el marco de una puerta y con la pila baja parpadea mucho menos. Con varios jugadores, la
  linterna de uno ya no apaga la de otro.
- Si tu `config.yml` tiene los valores de fábrica antiguos, se ponen los nuevos solos; los que hayas cambiado se quedan.

## Novedades 1.14.0: en Terrenos, la salida y el caldero están a mano

Para tenerlo: cambia el jar, reinicia y reconstruye Terrenos con `/slender build hw_terrenos`.

- **La salida es la torre del reloj.** La puerta y los ventanales del pie de la torre llevan reja; al reunir las páginas
  se abre y se escapa entrando. Son unos 80 bloques desde el spawn, andando, sin trepar ni nadar. Antes era una cueva al
  otro lado del lago: más de 250 bloques, con un tramo a nado.
- **El caldero de LA NOCHE ENTERA está junto a los invernaderos**, a 16 bloques del spawn y a su altura. Antes estaba en
  el fondo del valle.
- **6 farolillos de alma**, solo por el camino a la salida. El camino a la cueva se quita, y con él su pasillo de la zona de
  juego, una pila, una vela y un sonido que estaban allí.
- La segunda nota y una de las frases, que hablaban de la barca, hablan ahora del reloj.

## Novedades 1.13.0: jugar solo ya no es imposible, y flecha a la salida

Para tenerlo: cambia el jar y reinicia. No hay que reconstruir mapas.

- **Si la partida empieza con un solo superviviente**, Slender aprieta menos: cada página sube su agresividad la
  mitad, nunca aparece delante, y al abrirse la salida hay 8 segundos sin él. Después persigue más despacio de lo que
  se anda (3,4 bloques por segundo en una partida normal y hasta 4,1 en la última fase de LA NOCHE ENTERA; andando
  son 4,3). Con 2 o más jugadores no cambia nada.
- **En la huida, cada superviviente ve una flecha a la salida** junto a la batería: «Salida ↗ 96», con la distancia en
  bloques y, si hay un desnivel de 4 o más, «(31 abajo)». Se quita con `game.escape-hint: false`, igual que la campana.
- Ajustes nuevos en `config.yml`, que se añaden solos: `game.solo.page-weight` (0.5), `front-appear` (false),
  `escape-grace-seconds` (8) y `escape-aggression` (6; en grupo es 10, y con 8 o más corre más que andando).
- TwoEconomy también paga en solitario: al ser más fácil, se cobrará más.

## Novedades 1.12.6: páginas de Terrenos sin acantilados

Para tenerlo: cambia el jar, reinicia y reconstruye Terrenos con `/slender build hw_terrenos`.

- Fuera las 9 páginas de Terrenos a las que había que bajar por un acantilado, trepar enredaderas o cruzar agua,
  o de las que no se podía volver: Pie de la lechucería, Patio norte, Puerta del reloj, Punta norte, Acantilado del
  noroeste, Roble del prado, Rocas bajo el reloj, Playa de la lechucería y Peñas del bosquecillo.
- 6 sitios nuevos: Almacén de la muralla, Pie de la muralla, Cima de la colina, Ladera del reloj, Linde del prado y
  Rocas del norte. Quedan 11 páginas, todas en la parte alta: se llega andando por seco y se vuelve igual, a 130
  pasos como mucho.
- El camino de farolillos del castillo lleva ahora al Almacén de la muralla, en vez de a la Puerta del reloj, a la
  que se subía trepando.

## Novedades 1.12.5-shopapi-dev2: lo que quedó anotado en la revisión (PRUEBA)

Mismo contenido que 1.12.5-shopapi-dev1 más dos ajustes internos. No cambia ninguna regla ni ningún fichero guardado.

- **Abrir el menú de LA NOCHE ENTERA ya no lee todas las noches guardadas.** Antes, cada vez que alguien abría el menú
  se leían y descifraban todos los ficheros de `plugins/Slender/noches/` en el hilo del servidor. Ahora se leen una
  vez y después solo se carga la noche de ese jugador. Si copias, borras o editas una noche a mano con el servidor
  encendido, se sigue viendo sin reiniciar. Una noche con el fichero roto avisa en el log una vez, no en cada apertura.
- **La columna de chispas de la salida** mira la altura del suelo una vez por huida, no cada medio segundo.
- **Pasos:** cambia el jar, reinicia y comprueba `/version Slender` → **1.12.5-shopapi-dev2**.

## Novedades 1.12.5-shopapi-dev1: integración con TwoEconomy y guardado a prueba de apagones (PRUEBA)

Sale de 1.12.5 (el jar instalado) y no cambia ninguna regla de las partidas ni de LA NOCHE ENTERA.

- **Diario de partidas y estadísticas.** Slender apunta cada partida terminada en
  `plugins/Slender/registro/partidas.jsonl` (solo se añade; una línea por partida) y de ahí saca las estadísticas de
  cada jugador. Cuentan desde que se instale. Haz copia de esa carpeta con el resto del plugin.
- **`/slender stats`** (tus números) y `/slender stats <jugador>` para admins. El libro de la guía tiene una página
  nueva, «Tu registro» (19 páginas).
- **TwoEconomy.** Slender no mueve dinero ni decide precios: TwoEconomy le pregunta por una API de solo lectura si
  alguien merece un cosmético y qué partidas han acabado. Sin TwoEconomy instalado, Slender funciona igual.
- **Cosméticos.** En la estación se ven el título, el aura, la estela y el efecto de llegada que cada uno lleve
  equipados en TwoEconomy. Al cruzar la salida, su efecto de escape; al acabar, su título ante los de su partida.
  Dentro de la partida no hay auras, salvo que lo enciendas para el coop suelto
  (`integracion.cosmeticos.en-partida-coop`); nunca en asim ni en LA NOCHE ENTERA.
- **`/slender start`** deja la partida marcada como arrancada por un admin: cuenta para las estadísticas, pero
  TwoEconomy no la paga salvo que se lo permitas. **`/slender stop`**, una recarga o un apagado la dejan anulada.
- **Guardado a prueba de apagones.** Las instantáneas de inventario, las noches y los mapas se escriben ahora a un
  temporal y se cambian de golpe. Antes, un corte de luz justo al guardar podía dejar el fichero a medias, y con
  una instantánea rota el jugador volvía sin su inventario.
- **Ajustes nuevos** (`config.yml`, se añaden solos): la sección `integracion`.
- **Pasos:** cambia el jar, reinicia y comprueba `/version Slender` → **1.12.5-shopapi-dev1**. No hay que
  reconstruir ningún mapa ni la estación.

## Novedades 1.12.5: no volver a caer en el portal

- Al salir de la estación vuelves unos bloques delante del portal por el que entraste, de espaldas a él (antes
  aparecías dentro y el portal te volvía a meter).

## Novedades 1.12.4: los libros

- `/slender libro guia` y `/slender libro noche` te dan los libros "Slenderman" (guía, 21 páginas) y "La Noche
  Entera" (manual completo y notas del parche, 94 páginas). Para dárselo a otro, o desde la consola o un kit:
  `/slender libro guia <jugador>` (admin).
- En un kit de EssentialsX (`kits.yml`), como comandos:
  ```
  items:
    - /slender libro guia {player}
    - /slender libro noche {player}
  ```

## Novedades 1.12.3: Multiverse-Inventories

- Al entrar por un portal, Slender guarda tu inventario y tu sitio en el mismo teletransporte, antes de que
  Multiverse-Inventories lo cambie por el del mundo de Slender. Al salir ya no te quedas con la brújula y la puerta.

## Novedades 1.12.2: la salida devuelve a donde estabas

- Si entraste por un portal de Multiverse, la salida de la estación te devuelve al sitio desde el que lo cruzaste
  (antes te dejaba en el bosque, que es donde aparece uno en el mundo de Slender).

## Novedades 1.12.1: portales de Multiverse

- Quien llega al mundo de Slender por un portal (o con `/mv tp`) aparece en la estación, como con `/slender`, y su
  inventario se guarda y se devuelve al salir. Para que Multiverse vea el mundo: `/mv import slender normal -g Slender`.

## Novedades 1.12: Terrenos más pequeño, página que susurra y vuelta al último sitio seguro

Para tenerlo: cambia el jar, reinicia y reconstruye Terrenos con `/slender build hw_terrenos` (cambian páginas,
pilas, velas, notas y farolillos). El config se pone al día solo.

- **Terrenos limitado:** solo se juega a 150 pasos o menos del spawn (jardín e invernaderos, prado del noroeste,
  patio del reloj, pie de la lechucería y punta norte), más un pasillo hasta la cueva de salida. Queda una quinta
  parte de la tierra de antes. Las 14 páginas están ahora a 73 pasos de media del spawn (antes 280): se quitaron las
  8 lejanas (muralla y torre oeste, contrafuerte, balcón, muro del reloj, rocas del este, playa del sureste y orilla
  sur) y hay 8 sitios nuevos. Slender, el caldero y los baúles de la noche solo salen dentro.
- **Muro de niebla:** al acercarte a menos de 5 bloques del límite ves niebla en el borde (solo tú). Si sigues,
  "La niebla no te deja pasar..." y te empuja; en el agua sigue siendo el lago.
- **Tiempo:** Terrenos ya no necesita tiempo extra en la noche (×1); Torres sigue con ×1,1. Si tenías la 1.11, el
  ×1,8 de Terrenos se quita solo del config (si lo cambiaste a mano, se respeta).
- **Página que susurra (todos los mapas):** si pasan 2 minutos sin que nadie coja una página, la que queda más
  cerca de alguno de vosotros suena a papel cada 12-20 segundos al azar, y solo se oye a 18 bloques. Se calla en
  cuanto alguien coge una. `game.page-hint-seconds` (0 = quitado).
- **Último sitio seguro (todos los mapas):** si te sales del mapa o caes al vacío, vuelves a donde pisabas suelo
  firme hace unos segundos, no a un spawn al azar. En Terrenos manda la niebla y la orilla.

## Novedades 1.11: caminos de farolillos, más tiempo en Terrenos y pista de la salida

Para tenerlo: cambia el jar, reinicia y reconstruye Terrenos con `/slender build hw_terrenos` (los farolillos son
bloques nuevos). El config se completa solo con las claves nuevas.

- **Caminos de farolillos (Terrenos):** 26 farolillos de alma marcan dos caminos desde el spawn: uno a la Puerta del
  reloj (castillo) y otro a la reja de la cueva de salida. Van a un lado del camino, cada unos 14 pasos, sin caídas
  de más de 3 bloques. Entre farolillo y farolillo sigue oscuro. El camino a la salida baja a la orilla y cruza un
  trozo del lago a nado: ahí hay uno en el agua, y otro junto a la reja de la cueva.
- **Más tiempo en las secciones grandes (noche):** el tiempo por página se multiplica por `noche.escala-tiempo`
  (Terrenos ×1,8, Torres ×1,1). Fase 1 con 3 páginas: de 6:00 a 8:24. Para quitarlo en una sección, ponla a `1`.
- **Pista de la salida en la huida (todos los mapas):** al abrirse la reja suena una campana desde la salida cada
  5 s (se oye a unos 160 bloques y del lado de donde viene) y salen chispas de alma en la reja y en una columna sobre
  la salida. Con la niebla de la huida las chispas solo se ven de cerca; de lejos guía la campana. Se quita con
  `game.escape-hint: false`.
- **Arreglo:** la corriente del lago iba a la mitad de velocidad (te devolvía a la orilla a los 8 s en vez de 4 y
  avisaba cada 6 s en vez de 3). Ahora va como se pensó; el empujón se nota algo más.

## Novedades 1.10.1: la corriente del lago (Terrenos)

Para tenerlo: cambia el jar y reinicia; no hay que reconstruir nada.

- En Terrenos ya no te puedes perder por el lago: si te alejas más de 10 bloques de la orilla (de la isla o de los
  islotes), sale niebla, el aviso "El lago no te deja ir..." y una corriente te empuja de vuelta.
- Si sigues fuera 4 segundos, te alejas más de 6 bloques o caes por el borde, apareces en la orilla más cercana
  (antes, en un spawn al azar). Vale para las partidas normales y para la noche. El resto de secciones no cambia.

## Novedades 1.10: casas y objetos (LA NOCHE ENTERA)

Para tenerlo: cambia el jar y reinicia. No hace falta reconstruir nada: el atril del Sombrero se pone solo en la
sala la primera vez (si reconstruyes la estación con `/slender build vestibulo`, sale con su cartel). Las noches
guardadas con la 1.9 siguen valiendo: el Sombrero reparte casas al volver a la sala.

- **Casas:** la primera vez que entras en la sala de una noche, el Sombrero Seleccionador te pone en una casa al
  azar, sin repetir mientras queden libres. La casa no cambia en toda la noche. Clic en el atril: tu ficha.

  | Casa | Kit (1 carga por fase) | Pasiva |
  |---|---|---|
  | Gryffindor | **Varita · Lumos Máxima**: con Slender a la vista y cerca, se va un rato | La estática te sube más despacio |
  | Ravenclaw | **Mapa del Merodeador**: flecha y distancia, por los pasillos, a la página más cercana | Chispas en las páginas cercanas, solo para ti |
  | Hufflepuff | **Chocolate**: baja la estática tuya y de los de al lado | Ritual del caldero más corto y más pila al revivir |
  | Slytherin | **Polvo peruano**: nube negra; dentro, Slender no os elige | Puedes correr más rato sin que te oiga |

- **Objetos raros** (un solo uso): **Capa de invisibilidad** (20 s sin que te vea ni te atrape) y **Poción
  multijugos** (15 s: los demás te ven como Slender y él no te persigue).
- **Barra:** 0 linterna, 1 kit (las cargas son la cantidad), 2 y 3 objetos guardados (como mucho 2). Clic derecho
  para usar. Si un objeto no puede usarse (Slender lejos, sin páginas…), avisa y no gasta.
- **Baúles:** 3 por fase, escondidos. Dan un objeto de otra casa (nivel 2) o, a veces, uno raro. Se guardan entre
  fases.
- **Al ganar una fase,** en la sala se abre un menú (y queda la estrella "Recompensa" para reabrirlo):
  - **tu carta**, 1 de 3: subir tu objeto (hasta nivel 3), subir tu pasiva (hasta 2), un raro, un objeto de otra
    casa o "Ranas de chocolate" (+1 carga);
  - **el voto del grupo**, 1 de 2: un baúl más, Slender más lento, +1 carga de kits o chispas para todos. Vale
    para la fase siguiente; con empate, al azar. Si no eliges carta antes de empezar, sale una al azar.
- **Slender se adapta:** cuantos más niveles de más tenga el grupo, más agresivo; y cada objeto tiene su contra
  (Lumos no funciona dos veces en 30 s, el mapa abierto sube la estática, la nube no repite sitio, la capa se rompe
  si corres a su lado, la poción se acaba cerca de él y te marca).
- **Admin:** `/slender noche dar <jugador> <objeto> [nivel]` (varita, mapa, chocolate, polvo, capa, pocion) para
  probar, y `/slender noche estado` muestra casa y niveles de cada uno.
- **Ajustes:** `noche.objetos` y `noche.poder` en el `config.yml`.

## Novedades 1.9: LA NOCHE ENTERA

Para tenerlo: cambia el jar, reinicia y usa `/slender build vestibulo` sin nadie en la estación (sale la Sala de los
Menesteres y se abre la 8.ª puerta del Expreso). Hogwarts **no** hace falta reconstruirlo: el caldero de cada fase
se pone al empezarla y se quita al acabar. Tienen que estar construidas las 7 secciones (`/slender build hogwarts`).
Solo Terrenos: `/slender build hw_terrenos`, para que salga su spawn nuevo (antes aparecíais en una ladera
al oeste de la isla, a más de 200 pasos de la primera página; ahora en el patio de los invernaderos).

- **Qué es:** el modo historia de Hogwarts. Un grupo de 1 a 8 jugadores pasa la noche entera por las 7 secciones,
  una detrás de otra: Terrenos, Gran Comedor, Mazmorras, Ala Este, Patio, Aulas altas y Torres. Filch salió a hacer
  la ronda y no ha vuelto; en el castillo solo queda Él. Cada fase es más difícil: más páginas (según cuántos
  jugáis), más agresividad, más estática y nuevos poderes de Slender.
- **Cómo se entra:** la **8.ª puerta** del Expreso (cartel "LA NOCHE ENTERA") abre un menú: *Nueva noche*,
  *Continuar* (tu última noche guardada) o *Unirse* (si ya hay una en marcha). Solo hay una noche a la vez.
- **La Sala de los Menesteres:** entre fase y fase. Tiene un tablón (fase, velas, misión y la siguiente página del
  diario de Filch), un **círculo de farolillos** (cuando todos los que no están perdidos se meten dentro, empieza la
  fase en 10 s; o si alguien se queda 30 s dentro, empieza con los que haya), un **altar con una vela** (quedarse
  3 s gasta una vela para que vuelva un perdido) y la **puerta de salida** (se guarda y vuelves a la estación; la
  noche sigue esperando si queda alguien en la sala).
- **Velas:** se empieza con 2 (máximo 4). Si en una fase no sale nadie, se gasta una y se repite la fase; sin
  velas se acaba la noche. Se gana una vela con la **misión de la noche** (al azar: encontrar a la Señora Norris,
  reunir 5 cromos de ranas de chocolate o encender los 4 braseros de las casas) y otra con un secreto dorado que
  vuela por el castillo en una de las fases...
- **Cabezas y caldero:** quien muere suelta su cabeza (brilla). Un compañero vivo puede cogerla y llevarla al
  **caldero** de la fase (clic derecho con la cabeza en la mano y quedarse cerca 8 s: Slender acude) para que
  vuelva, o sacarla por la salida para rescatarlo. Quien acaba muerto sin rescatar queda **perdido**: la fase
  siguiente la ve como espectador y después vuelve.
- **Poderes nuevos de Slender** (se van sumando de fase en fase): apaga luces y linternas, oye a quien corre mucho
  rato seguido, caza cabezas sueltas, lanza un fogonazo a la pantalla, se hace pasar por un jugador y persigue.
- **Guardado:** al acabar cada fase. Si os vais todos a mitad de fase, esa fase no cuenta. Las noches se guardan
  en `plugins/Slender/noches/`.
- **Admin:** `/slender noche estado` (fase, velas, miembros y misión), `/slender noche terminar` (la fase en curso
  no cuenta y la noche queda guardada) y `/slender noche fase N` (con la noche esperando en la sala).
- **Ajustes:** el apartado `noche:` del `config.yml` (páginas por fase y por jugadores, tiempo, agresividad,
  estática, velas, jugadores como mucho por noche, cada poder, el caldero y la Snitch). Cambia y `/slender reload`.
- **Si el servidor se cae a mitad de fase,** al arrancar se deshace lo que la fase había puesto en el castillo.
- **Arreglo:** las velas de Hogwarts ahora parpadean como las lámparas de los otros mapas.

## Novedades 1.8.1: andén 9¾ y Expreso nuevos

Para tenerlo: cambia el jar, reinicia y usa `/slender build vestibulo` (andén y Expreso nuevos) y
`/slender build hogwarts` (páginas, spawns y verjas recolocados).

- **Andén 9¾ a la altura del andén 1:** ya no hay que bajar al patio; el andén llega hasta el muro de ladrillo.
- **Expreso de Hogwarts nuevo:** vagones granates con las ventanas encendidas, asientos y faroles dentro, techo
  negro curvo y una locomotora con caldera, chimenea que echa humo y cúpula de cobre. Farolas, bancos y baúles
  en el andén.
- **Frases de las páginas sin repetir:** en una partida no sale dos veces la misma, y cada sección tiene las suyas.
- **Arreglos:**
  - ninguna página quita media puerta, una escalera o un estandarte, ni cuelga de una maceta;
  - las rejas de salida bajo el agua van anegadas y al abrirse dejan agua;
  - ningún spawn cae en una puerta;
  - si el fichero de Hogwarts fallara, el resto de mapas sigue funcionando.

## Novedades 1.8: Hogwarts

Para tenerlo: cambia el jar, reinicia y usa `/slender build hogwarts`, que construye las 7 secciones una detrás de
otra (los otros mapas no se tocan). Cada sección es una copia entera del castillo, así que tarda **unos 15 min
la primera vez y unos 25 al reconstruir** (el progreso sale en el chat): hazlo sin nadie jugando. Una sola sección: `/slender build hw_patio`
(o el id que sea). Después, `/slender build vestibulo` sin nadie en la estación, para que salga el andén 9¾.

- **El castillo de Hogwarts de Gabbel**, partido en 7 mapas. Cada uno es una parte del castillo con sus 8 páginas;
  el resto queda cerrado con derrumbes de piedra y adoquín que no se pueden cruzar.

  | Puerta | id | Sección | Qué hay |
  |---|---|---|---|
  | 1 | `hw_mazmorras` | Mazmorras | Pociones, sala común de Slytherin, mazmorras y túneles bajo el lago |
  | 2 | `hw_comedor` | Gran Comedor | Gran Comedor, cocinas, patio del reloj y sala de Aparición |
  | 3 | `hw_ala_este` | Ala Este | Música, Estudios Muggles, aula de Lockhart y el gramófono |
  | 4 | `hw_patio` | Patio de Transformaciones | Patio, Gran Escalera, baño de Myrtle y Sortilegios Weasley |
  | 5 | `hw_aulas` | Aulas altas | Sala de duelos, enfermería, galería de criaturas y las campanas |
  | 6 | `hw_torres` | Torres | Sala común y dormitorios de Gryffindor, sala de trofeos y la torre cuadrada |
  | 7 | `hw_terrenos` | Terrenos | La isla por fuera: invernaderos, murallas, lechucería y la orilla del lago |

- **Salidas:** Mazmorras, por el túnel al lago; Gran Comedor, por la puerta este del patio del reloj; Ala Este,
  por la puerta del puente; Patio, por la puerta este; Aulas altas, por una escalera hundida; Torres, por la
  puerta al tejado de la torre cuadrada; Terrenos, por la puerta al pie de la torre del reloj. El tiempo para huir se
  alarga solo si la salida queda lejos, como en el instituto.
- **Orientarse:** en todas menos Mazmorras y Terrenos hay un tablón de lugares junto al spawn. Los carteles del
  castillo están traducidos al español; los estandartes, cabezas y cuadros salen como en el original.
- **Ambiente:** casi todo a oscuras (solo queda encendida 1 de cada 10 luces) y luces que parpadean. Goteo y
  cadenas en las mazmorras, eco en el Gran Comedor, el gramófono del Ala Este, campanas, lechuzas, viento, agua…
- **Historia:** las notas son el diario de **Argus Filch**, el conserje, que hacía la ronda de noche y no volvió.
  Su cartel de DESAPARECIDO está en la sala de espera de la estación, en la pared de enfrente del de Xosé.
- **El andén 9¾:** el andén 1 sigue hacia el norte hasta un muro; entre los carteles ANDÉN 9 y ANDÉN 10 hay un tramo
  de ladrillo con el cartel **9¾**. Cruza el muro por el centro, sin cambiar de altura:
  - desde **Java** se ve un muro entero y se atraviesa;
  - desde **Bedrock** se ve un hueco en el muro (Bedrock no dibuja esos ladrillos), pero se cruza igual.

  Detrás está el **Expreso de Hogwarts**: cada puerta lleva a su sección (métete en el hueco de la puerta).
  La 8.ª puerta está tapiada: **LA NOCHE ENTERA**, el modo historia que viene después.
- **Créditos:** el castillo es *Hogwarts Castle v1.1.0* de **Gabbel** (planetminecraft); hay un cartel con los
  créditos en el andén 9¾. Si lo enseñas fuera del servidor, cítalo.

## Novedades 1.7: el instituto

Para tenerlo: cambia el jar, reinicia y usa `/slender build instituto` (los otros mapas no se tocan). Es el mapa
más grande: tarda más que los otros (el progreso sale en el chat) y conviene hacerlo sin nadie jugando. Después,
`/slender build vestibulo` sin nadie en la estación, para que salgan el arco **INSTITUTO** (el que era ??? al lado
del MAIZAL) y el cartel de Xosé en la sala de espera. (`/slender build all` también lo hace, pero regenera
todos los mapas y se pierden los retoques que les hayas hecho con el editor.)

- **El IES Lagoa de Antela** de tu schematic, tal cual: edificios A, B y C, polideportivo, pistas cubiertas,
  pista roja, invernadero, aparcamiento y ruinas. De noche y sin mobs.
- **Por dentro:** la planta baja y la 1ª de A, B y C están amuebladas, con una escalera en cada edificio.
  - **A:** conserjería, dirección, sala de profesores, cafetería y aulas; arriba, biblioteca, laboratorio y aulas.
  - **B:** comedor y cocina, aulas y taquillas; arriba, música, plástica y aulas.
  - **C:** secretaría, archivo, salón de actos, talleres y aulas; arriba, informática y aulas.
  - **Polideportivo:** pista con porterías, gradas y vestuarios.
  - Carteles en las puertas de las salas y fluorescentes que parpadean. Las plantas 2ª y 3ª siguen cerradas.
- **Fuera:** una valla rodea el recinto (el prado del este se ve, pero no se llega), farolas que parpadean en la
  avenida y los aparcamientos, la parada del bus, un coche abandonado y las canastas.
- **La salida:** al final de la avenida, al sur, hay una barrera de obras roja. Se abre al tener las páginas y
  detrás se sigue por la carretera hasta escapar. Como queda lejos de casi todo, aquí hay **unos 2 min 40 s**
  para huir en vez de 60 s. Va solo: en cualquier mapa con páginas muy lejos de la salida (también los tuyos del
  editor) se alarga lo justo; en el bosque, el sanatorio y el maizal sigue siendo 1 minuto.
- **Orientarse:** el faro (antena con luz que parpadea en el tejado de A), postes con flechas en los cruces y el
  tablón con los 12 lugares junto al spawn, en el patio entre A y B.
- **Historia:** las notas son de Xosé Lamas, el conserje de noche que desapareció en su ronda, y hablan de la
  Lagoa de Antela: la laguna desecada y la ciudad que dicen que duerme debajo. 20 sitios de página (salen 8 por
  partida).
- **Ambiente:** el timbre que suena solo, portazos, un balón en el polideportivo, ranas y agua junto a las
  ruinas, susurros en la biblioteca, viento, el zumbido del faro…
- Si habías puesto un mapa tuyo en ese arco libre, ahora es el del instituto: pon su puerta en el otro arco ???.

## Novedades 1.6.1: niebla en la estación

- En el andén hay niebla a lo lejos (los extremos de las vías y los túneles se pierden en gris) y una bruma
  baja de humo sobre el andén y las vías. Al salir de la estación vuelves a ver a tu distancia de siempre.
- Se ajusta en `config.yml` (sección `vestibulo`, se añade sola al arrancar la 1.6.1):
  - `niebla: 2` → distancia de visión en la estación en chunks: 2 es la más espesa, 3–4 más suave,
    0 sin niebla.
  - `bruma: true` → `false` para quitar el humo bajo.
  - Después de cambiarlo: `/slender reload` (la niebla se aplica al volver a entrar en la estación).
- No hace falta regenerar nada para la niebla.

## Novedades 1.6: el maizal nuevo

Para tenerlo: cambia el jar, reinicia y usa `/slender build maizal` (solo el maizal; los otros mapas y la
estación no se tocan). El progreso sale en el chat.

- **El laberinto de maíz** en el centro, sobre un campo ondulado (el maíz sube y baja con el terreno). Lo
  rodea un camino de tierra y se entra por los cuatro lados. Dentro hay claros: un **círculo aplastado** con un
  obelisco negro en medio, una **cosechadora** parada y cuatro **espantapájaros** en postes altos con farol, que
  asoman por encima del maíz y sirven para orientarse.
- **La granja de los Roldán**, al norte:
  - **Casa de dos plantas**: cocina, salón, y arriba el cuarto de los niños, el baño y el de los padres.
    Porche delante y tejado a dos aguas.
  - **Granero** con establos y un **pajar** al que se sube por una escalera.
  - Silo, gallinero, pozo y letrina.
- **Referencias altas:** el **molino** en un cerro al oeste (su luz parpadea; es el faro del mapa), el
  depósito de agua y el silo. Los **postes de la luz** del camino también parpadean.
- **Más sitios:** huerto de calabazas al este y el **arroyo** al sur, que se cruza por un puente con faroles.
- **Orientarse:** postes con flechas en los cruces del camino y el tablón de la entrada con los 12 lugares.
- **Historia:** las notas cuentan qué le pasó a la familia Roldán (los otros desaparecidos de los carteles de
  la estación). 18 sitios de página (salen 8 por partida).
- **Ambiente:** el maíz cruje, aleteos, cadenas en el molino, gallinas inquietas, agua junto al puente,
  viento, un zumbido en el círculo…
- Si habías retocado el maizal viejo con el editor, esos cambios se pierden al regenerarlo.

## Novedades 1.5: el sanatorio nuevo

Para tenerlo: cambia el jar, reinicia y usa `/slender build sanatorio` (solo el sanatorio; el bosque y la
estación no se tocan). Tarda un poco: el progreso sale en el chat.

- **En lo alto de una colina:** una carretera en curvas sube desde la entrada hasta la verja del recinto, que
  tiene un muro de piedra con algunos tramos caídos (por ahí se sale al bosque seco que lo rodea).
- **Un edificio de verdad, con tres pabellones**, dos plantas y sótano:
  - **Vestíbulo** con la escalera grande y la recepción; encima, la **capilla** y el **campanario**, con una
    luz que parpadea (sirve de referencia).
  - **Pabellón A** (este, franja **azul**): habitaciones de pacientes en las dos plantas.
  - **Pabellón B** (oeste, franja **roja**): quirófano y farmacia; desde allí se baja a la **morgue**.
  - **Pabellón C** (norte, franja **verde**): comedor y cocina; arriba, dormitorios con el pasillo derrumbado.
  - **Sótano:** túneles, la morgue y la sala de calderas medio inundada.
  - Sobre cada puerta del vestíbulo hay un cartel "PABELLÓN A/B/C" que dice qué hay.
- **Fuera:** patio con la fuente seca y el jardín muerto, invernadero en ruinas, una ambulancia abandonada
  (con el rotativo parpadeando), la portería junto a la verja y el cementerio detrás del edificio.
- **Historia:** las notas son de Lucía Abad, la enfermera de noche (otra de las desaparecidas de los carteles
  de la estación); las frases al coger páginas también son de allí. 16 sitios de página (salen 8 por partida).
- **Ambiente:** fluorescentes que parpadean en los pasillos, goteo en el sótano, puertas metálicas a lo lejos,
  susurros en la capilla, la campana que suena sola…
- **Slender y las plantas:** ahora aparece en la planta en la que estás (antes, en edificios de varias plantas,
  podía acabar en el tejado). Vale para todos los mapas.
- Si habías retocado el sanatorio viejo con el editor, esos cambios se pierden al regenerarlo.

## Novedades 1.4: el bosque nuevo

Para tenerlo: cambia el jar, reinicia y usa `/slender build bosque` (solo el bosque; la estación y sus arcos
no se tocan). Tarda algo más que antes porque ahora hay relieve; el progreso sale en el chat.

- **Relieve de verdad:** colinas, un arroyo que cruza el bosque de norte a sur con dos puentes y un lago al
  sureste con embarcadero. Zonas distintas: pinar oscuro al norte, zona quemada al oeste, abedules muertos al
  este y ciénaga junto al lago.
- **Doce lugares** unidos por un camino en anillo: torre de radio (en lo alto, con una luz roja que parpadea:
  sirve de referencia), cabaña del guardabosques, campamento, capilla con cementerio, círculo de piedras,
  caravana, puesto de caza, refugio de piedra, coche accidentado, pozo, boca del túnel del tren y embarcadero.
- **Orientarse:** postes con flechas en los cruces y un tablón junto a la salida con todos los lugares, su
  dirección y la distancia.
- **Historia:** cada lugar tiene una nota del diario de Íñigo Varela (el de los carteles de la estación) y las
  frases al coger páginas son suyas. Hay 16 sitios de página (salen 8 por partida).
- **Ambiente por zonas:** agua junto al arroyo y el lago, estática junto a la torre, crujidos en la cabaña,
  campana en la capilla, gruñidos y truenos en el pinar… La lámpara de la cabaña y el faro del coche
  parpadean durante la partida.
- Si habías retocado el bosque viejo con el editor, esos cambios se pierden al regenerarlo.

## Jugar

- `/slender` → vas a la **estación de Valdemora** (tu inventario se guarda). En el inventario tienes una
  **brújula** (elegir mapa) y una **puerta** (volver a casa).
- Cruza las vías y entra en un **arco**: BOSQUE, SANATORIO, MAIZAL o INSTITUTO. Si la partida está vacía eliges modo;
  si no, entras directamente. Se espera en la estación hasta que empieza.
- Al acabar la partida vuelves a la estación. Para irte a casa: el pasillo negro de **SALIDA** al fondo de la
  estación, la puerta del inventario o `/slender leave`. Si te desconectas, recuperas todo al volver a entrar.
- La linterna dura ahora unos 8 minutos y cada pila da 40 %. Si tu `config.yml` tenía los valores antiguos
  (0.6667 y 35) se cambian solos al arrancar; si los habías tocado a mano, se respetan.

## Hacer tu propio mapa (editor)

Todo dentro del mundo `slender`, con permiso de admin. Construye el mapa como quieras (a mano, WorldEdit o
un schematic descargado) en una zona libre, lejos de los mapas generados (por ejemplo x = 8000) y vete allí
con `/mv tp slender` o en creativo.

1. `/slender map create cripta La cripta` — crea el mapa donde estás (límites ±60 a tu alrededor).
2. `/slender map cripta spawn add` — en cada sitio donde quieras que aparezcan los jugadores (mirando hacia
   donde deben mirar).
3. `/slender map cripta page add Altar` — mirando a una pared: ahí se colgará una página. Hacen falta al
   menos 8 (mejor 12-16, se eligen al azar). `page remove` quita la más cercana.
4. `/slender map cripta battery add` — a tus pies, donde pueden salir pilas.
5. `/slender map cripta gate add` — mirando a los bloques que tapan la salida (se abren al tener las páginas).
6. `/slender map cripta exit pos1` y `exit pos2` — dos esquinas de la zona de salida (donde se escapa).
7. Si el mapa es más grande que ±60: `bounds pos1` y `bounds pos2` en dos esquinas opuestas.
8. En la estación, dentro de un arco libre (los que dicen ???): `/slender map cripta door pos1` en una
   esquina del suelo del arco y `door pos2` en la otra.
   El cartel ??? lo puedes cambiar en creativo: rómpelo y pon otro con el nombre de tu mapa.
9. `/slender map cripta check` — te dice lo que falta. `show` enseña con partículas lo que has puesto.
10. Pruébalo: `/slender join cripta coop`.

Otros: `/slender map list`, `/slender map cripta name <nombre>`, `/slender map cripta delete confirm`.
Para cambiar la estación a mano: `/slender hub set` (punto de llegada) y `/slender hub exit pos1|pos2`.
Los mapas generados también se pueden retocar con el editor (mover páginas, etc.); si vuelves a hacer
`/slender build <mapa>` se pierden esos cambios.
