# La Noche del instituto

Estado: **aprobado por Two el 2027-01-01** («Sí, empieza»). En marcha: ver §12. Base: Slender 1.22.0 (`902f4b4`). Versión prevista: 1.23.0.

Two, 2026-12-31: «instituto es un mapa completo o está dividido en partes como la noche? porque con su extensión deberías llegar
para ello». 2027-01-01: «Sí, prepara el diseño de la Noche del instituto».

## 1. Para qué

Una segunda historia para el modo noche, con su propio miedo y no Hogwarts con otro decorado. Lo que la distingue es una sola idea:
**la laguna que secaron en 1958 vuelve, y sube un poco en cada fase.** Se empieza en el patio con charcos y se acaba en el tejado,
con el patio bajo el agua y el pueblo hundido encendiendo las luces debajo.

**Sale bien si:**
- un grupo de 1 a 8 la juega en unos 45–60 minutos, puede dejarla a medias y seguir otro día;
- al mirar por una ventana se sabe en qué fase se está;
- La Noche Entera de Hogwarts y el instituto suelto siguen exactamente igual.

**Sale mal si** hay que buscar páginas a oscuras en un descampado, si el agua estorba al andar o si se pierde una noche ya guardada.

## 2. Lo decidido y lo que propongo

**De Two:** noche propia en cinco fases, en este orden: patio, edificio B, edificio A, edificio C y plantas altas de A. El mapa completo
se queda para partidas sueltas. El diseño se revisa antes de programar.

**Mío, se puede cambiar sin rehacer el resto:** el agua, el timbre (§5), los nombres de los objetos (§7), los textos (§6), lo que hay en las
plantas altas (§4) y entrar por el arco del instituto (§8).

## 3. Cómo se construye: tres formas

| | A. Una copia por fase (**elegida**) | B. Todo en el mapa que ya hay | C. Una sola copia más |
|---|---|---|---|
| Qué es | Cinco institutos, cada uno sellado para su fase, como Hogwarts | Se tapan y destapan puertas al empezar cada fase | Un segundo instituto partido en cinco zonas fijas |
| A favor | El agua y los destrozos cambian por fase. No choca con las partidas sueltas. Usa lo que ya funciona | No ocupa más | Ocupa la quinta parte que A |
| En contra | Unos 60 MB y unos 5 minutos de obra, una vez | O noche o partida suelta, nunca a la vez. Si el servidor se cae a medias, hay que deshacer el mapa | El agua no puede subir: todas las fases comparten patio |

Medido en producción el 2026-12-31: el instituto se construye en 41 s y sus ficheros de mundo ocupan unos 12 MB. Quedan 174 GB libres.

## 4. Las cinco fases

Las coordenadas son las del plano, como en `InstitutoLayout`.

| Fase | id | Dónde se juega | Se empieza | Se sale |
|---|---|---|---|---|
| 1 | `ins_patio` | La mitad sur del recinto (x 20–269, z 126–274): patio, pista roja, pista cubierta sur, pabellón y vestuarios. A y B, cerrados | Parada del bus | Por la puerta del B (x 182–183, z 184) |
| 2 | `ins_b` | Edificio B, dos plantas, y su patio interior | Esa misma puerta | Por la otra (x 209, z 140–141), a un paso cubierto |
| 3 | `ins_a` | Edificio A, planta baja y 1.ª | Puerta del patio (x 116–117, z 191) | Puerta de la avenida (x 76, z 205–206) |
| 4 | `ins_c` | Edificio C, dos plantas | Puerta de la avenida (x 74, z 91–92) | Puerta este (x 141, z 94–95) |
| 5 | `ins_arriba` | Edificio A, plantas 2.ª y 3.ª, hoy cerradas, y el tejado | Rellano de la 1.ª, con el agua en el último escalón | Por el tejado, junto al faro |

La fase 1 deja fuera la mitad norte y las ruinas: 250 × 149 bloques, no los 300 × 432 del mapa suelto. Tras el A hay que pasar por el C
porque la llave de arriba está en secretaría; por eso el final vuelve al A.

Las salidas de las fases 2, 3 y 4 dan a un **paso cubierto** de unos 6 bloques, cerrado y seco: la puerta se abre al tener las páginas y se escapa al
llegar al fondo. En la fase 1 se escapa entrando en el B. Dentro de cada edificio, las dos puertas ya están unidas (comprobado sobre los planos).

### El agua

| Fase | Fuera | Por la ventana de la planta baja |
|---|---|---|
| 1 | Charcos a ras de suelo, apartados de los caminos | – |
| 2 | 1 bloque | No se ve el suelo |
| 3 | 2 bloques | La línea del agua, a media ventana |
| 4 | 3 bloques | Una pecera |
| 5 | 4 bloques: la planta baja entera | Desde arriba: el pueblo, debajo |

- **En las fases 2 a 5 el agua está fuera de la zona de juego.** No se nada ni se anda por ella. Dentro solo hay sacos terreros en las puertas,
  goteras y suelo mojado.
- No se cuela: con las ocho puertas tapadas, el relleno desde fuera no entra en A, B, C ni en el pabellón (comprobado sobre el plano).
  En la fase 5 son unos 625.000 bloques; las vallas y rejas que quedan dentro van anegadas.
- Se pone sin físicas al construir y no se mueve en la partida.

### Las plantas altas de A

Dos plantas de unas 2.300 casillas cada una. Como en los interiores de la 1.22, **cada sala cuenta una sola cosa y se entiende al entrar**.

**2.ª, «Las mismas aulas».** El agua ya estuvo aquí: hay una raya de barro a la altura de la cabeza.

| Sala | Qué ha pasado |
|---|---|
| Rellano | Taquillas tumbadas haciendo de dique |
| Aula 2.01 | Un examen sin terminar. Todas las hojas llevan el mismo nombre: Xosé Lamas |
| Aula 2.02 | Las sillas miran a la ventana, no a la pizarra |
| Aula 2.03 | La pizarra, llena de rayas de cinco en cinco: rondas |
| Aula 2.04 | Las mesas, amontonadas contra la puerta por dentro. La ventana, abierta |
| Mapas | La laguna antes de 1958. En todos, el instituto ya está dibujado, debajo |
| Orlas | Un curso por marco. En todos falta la misma cara |
| Cuarto del conserje | Treinta uniformes de Xosé colgados. Uno chorrea |

**3.ª, «La ciudad».** Las puertas del pasillo son puertas de casa. El pabellón ya lo contaba: seis casas con luz y la séptima a oscuras. Aquí se entra
en las siete: cocina, alcoba, taberna, telar, escuela, capilla y la séptima. En la séptima hay una mesa puesta con tantos platos como jugadores, y la
linterna de Xosé. Al fondo, el hueco de la campana y la escalera al tejado.

Cada casa tiene su puerta, su fachada y su dueño: los seis que faltan en secretaría (Carme, Suso, Iria, Brais, Noa y Xosé). La séptima no lleva nombre.

**El pueblo**, en la pista roja: doce casas apagadas bajo el agua, tantas como páginas en la partida más larga, y una iglesia que asoma con su campana. Se
ve desde las ventanas del este y desde el tejado, que llega hasta ese borde con una barandilla de reja.

### Páginas y pilas

- Cada fase, 12 sitios de página como mínimo (14 en la última) y unas 10 pilas. De los 20 sitios del mapa suelto sirven 15; faltan **unos 50**.
- Regla de siempre: en una pared interior, a la altura de los ojos, a la vista y a la que se llega andando. Se prueba una a una.

## 5. Reglas

Son las de la noche: cabezas, caldero, velas, perdidos, baúles, cartas, voto y guardado entre fases. Cambia esto.

### Dificultad

Cada fase usa un **nivel** de los siete que ya existen, y de él salen las páginas, el tiempo, los poderes y la estática. Así no hay números nuevos
que ajustar.

| Fase | Nivel | Estrena | 1 jugador | 2–3 | 4–5 | 6 o más |
|---|---|---|---|---|---|---|
| 1 | 1 | – | 2 | 3 | 4 | 5 |
| 2 | 3 | Apaga luces · oye correr · **el timbre** | 4 | 5 | 6 | 8 |
| 3 | 4 | Caza cabezas (a solas, pierdes la tuya) | 4 | 5 | 6 | 8 |
| 4 | 6 | Fogonazo · se hace pasar por uno (a solas, tu doble) | 5 | 7 | 9 | 11 |
| 5 | 7 | Persigue | 6 | 8 | 10 | 12 |
| **Páginas** | | | **21** | **28** | **35** | **44** |

Con 2–3 jugadores, el reloj de las cinco fases suma 62 minutos antes de aplicar `tiempo-por-jugadores` (en Hogwarts, 86).

### El timbre (nuevo, fases 2 a 5)

Cada 150–240 s suena el timbre, y él pasa por el pasillo.

1. Suena 4 s y sale el aviso: «El timbre. Quietos.»
2. Durante 8 s, quien se mueva más de 1,5 bloques queda **oído**: la siguiente aparición va a por él, igual que hoy con quien corre demasiado.
   Andar agachado no cuenta; mirar alrededor, tampoco.
3. Si nadie se mueve, pasa de largo: 20 s sin aparecer.

Para que sea justo, **espera** si Slender está a la vista de alguien, si persigue, si hay un ritual en marcha o si a alguien le falta la cabeza. En la
huida no suena. Nunca mata por sí solo.

### Sustos

Se usan los que hay (la clase, las huellas, los golpes en la puerta, las luces) y hay tres nuevos:

- **Pasan lista (fase 3).** Salen en el chat, uno a uno, los nombres de los que jugáis. El último es «Xosé Lamas», y llaman a la puerta más cercana.
- **Detrás del cristal (fase 4).** Hay alguien de pie en el agua, al otro lado de la ventana. Al acercarse, ya no está y el cristal queda mojado.
- **El pueblo se enciende (fase 5).** Con cada página se enciende una casa bajo el agua, en la pista roja. Con todas, toca la campana y se abre el tejado.

## 6. Historia

**Premisa.** «El último autobús os deja a las 22:40. La verja está abierta y la garita, encendida. Xosé Lamas salió a hacer la ronda y no ha fichado a
la vuelta. Su linterna sigue haciendo la ronda sola.»

**Parte de ronda** (en vez del diario de Filch; enseña la regla nueva antes de sufrirla):

| Fase | Hora | Texto |
|---|---|---|
| 1 | 22:45 | «El pabellón, abierto. Hay agua en la pista y no ha llovido.» |
| 2 | 23:30 | «Ha sonado el timbre. A estas horas no suena. Si suena, me quedo quieto hasta que pasa.» |
| 3 | 1:10 | «Alguien pasa lista. Ha dicho mi nombre, y han contestado por mí.» |
| 4 | 3:00 | «Las máquinas del taller, en marcha. Por la ventana ya no se ve el patio. Se ve agua. Y alguien de pie.» |
| 5 | 5:20 | «Subo, que abajo ya no hay abajo. Arriba no hay clases desde hace años. Hay luz.» |

**Final bueno.** «Amanece. El agua baja. En el tejado solo queda una linterna encendida y, debajo, la libreta de Xosé, con la ronda terminada y
firmada. En la última línea hay sitio para vuestros nombres. No firméis.»

**Final malo.** «La última vela se apaga. A las ocho suena el timbre. En la lista de clase hay nombres nuevos, y todos contestan.»

## 7. Objetos, misiones y la garita

Mismas reglas y números; cambian el nombre, el icono y los textos. En vez de casa, a cada uno le toca una **taquilla**.

| En Hogwarts | En el instituto | Hace |
|---|---|---|
| Gryffindor · Varita | Taquilla roja · Linterna de Xosé | Lo aparta |
| Ravenclaw · Mapa del Merodeador | Taquilla azul · Plano de evacuación | Enseña páginas y a Slender |
| Hufflepuff · Chocolate | Taquilla amarilla · Termo de café | Baja la estática |
| Slytherin · Polvo peruano | Taquilla verde · Extintor | Nube que tapa |
| Capa de invisibilidad | Bata del conserje | No te ve |
| Poción multijugos | Careta sin cara | Pareces él |
| Señora Norris | Lúa, la gata de Xosé (en una fase de la 2 a la 4) | Misión: +1 vela |
| 5 de 7 cromos | 4 de 5 fotos de la orla | Misión: +1 vela |
| 4 braseros | 3 velas de la romería (en tres fases de la 2 a la 5) | Misión: +1 vela |
| Snitch Dorada | La luz de la laguna, un fuego fatuo (en una fase de la 2 a la 5) | +1 vela |

Entre fases se espera en **la garita de Xosé**: mismas medidas y sitios que la Sala de los Menesteres (círculo, altar, tablón, puerta), con azulejo,
taquillas, llavero y fluorescente. Va en su propia caja, fuera del radio de la estación, y se construye con las fases: **no hay que rehacer la estación**.

## 8. Cómo se entra

- En el arco INSTITUTO de la estación, el menú gana un tercer botón: **Noche del instituto** (nueva, continuar o unirse).
- Sigue habiendo **una sola noche a la vez** en el servidor, sea cual sea. Si está ocupada, dice dónde.
- Quien tenga una noche de Hogwarts a medias puede empezar otra aquí: cada puerta ofrece continuar la suya.
- Las cinco secciones no salen en la lista de mapas sueltos.

## 9. Cómo se programa

**Una historia es un dato.** `NightStory` (puro): id, secciones en orden, nivel de cada fase, prefijo de textos, misiones, garita y reglas propias. Hay dos:
`HOGWARTS` e `INSTITUTO`. Si falta un texto con el prefijo de la historia, se usa el de siempre.

Hoy el modo solo está atado a Hogwarts en estos puntos, y son los que cambian:

| Dónde | Qué da por hecho |
|---|---|
| `NightPlan` | la lista de secciones y que fase = nivel |
| `NightRules`, `NightState`, `MissionModel`, `Dusk` | que hay 7 fases |
| `NightManager`, `NightPhase` | que la sección es un `HogwartsBuilder`. Pasa a ser la interfaz `PhaseMap`: id, caldero, suelo y puntos de inicio |
| `Sala` | un solo sitio. La garita usa las mismas medidas con otro origen |
| `NightItems`, `HeadItems` | los iconos de los objetos y de la misión |
| `NightStore` | que solo hay una noche por jugador que continuar. Ahora, una por historia |
| `MatchRecorder` | el número de fase y el mapa `hogwarts` de la noche ganada |
| `Mood`, `OwnScares` | que cada mapa tiene su fondo sonoro y sus sustos: cada sección nueva necesita los suyos |

- **`NightCodec`** guarda `historia`. Si falta, es `hogwarts`: en el servidor hay 11 noches guardadas y tienen que seguir valiendo.
- **`InstitutoSection`** construye una copia: el instituto de siempre (se saca a una pieza común de `InstitutoBuilder`), sellos, agua, páginas, pilas, caldero y
  puerta. Orígenes en z 12000, separados 1000 en x.
- **`Flood`** (puro): las casillas de agua, rellenando desde fuera con las puertas tapadas. Se pone por tandas, como el plano, sin guardar la lista.
- **`BellRule`** (puro): cuándo suena, a quién oye y cuándo espera. Números en `noche-instituto.timbre` del config.
- **`A2.txt` y `A3.txt`**, `RoomsA2` y `RoomsA3`: las plantas altas, solo en la copia de la fase 5.
- **Órdenes:** `/slender build noche-instituto` (las cinco y la garita). `/slender noche fase N` admite el máximo de cada historia.
- El config se completa solo. El paquete de sonidos no cambia, así que nadie tiene que descargar nada.

### Lo que lee TwoEconomy

Slender solo apunta lo que pasa; no mueve dinero. Apuntará la noche ganada con el mapa `instituto`. Hay dos efectos que se deciden en su chat:
- una noche completa paga 50 ₿ sea cual sea, y esta es más corta;
- «Prefecto de Medianoche» pide 7 fases ganadas y no mira de qué noche son.

Propongo dejarlo como está. Las cinco secciones tampoco cuentan como mapas nuevos en el progreso.

## 10. Casos límite

- **Falta construir alguna fase o la garita:** el botón dice qué orden usar y no empieza nada.
- **Se cae el servidor a mitad de fase:** como hoy, lo puesto se deshace al arrancar y la noche vuelve al principio de esa fase.
- **Cae una cabeza al agua o fuera de la zona:** va al caldero.
- **Alguien consigue salir al agua:** se le devuelve al punto de inicio de la fase, como cuando se cae de un mapa.
- **El timbre suena con alguien en un menú o con retraso:** el margen de 1,5 bloques cubre el retraso de Bedrock. Se mide desde donde estaba al acabar el aviso.
- **Entra alguien a mitad de fase:** espera en la garita, como hoy en la sala.

## 11. Cómo se comprueba

**Pruebas automáticas:**
- Hogwarts da los mismos números que hoy: páginas, tiempo, poderes, misiones y guardado.
- Una noche guardada sin `historia` se abre como Hogwarts.
- En cada fase se llega andando desde el inicio a todas las páginas, pilas, caldero y salida, y no se puede salir de la zona.
- No hay agua dentro de ningún edificio ni en la zona de juego de las fases 2 a 5.
- El timbre: suena, espera, oye y premia cuando toca.
- Cada texto del instituto existe y cabe en su cartel.

**En el servidor de ensayo:** las cinco obras, una noche entera saltando de fase, los tres sustos, el timbre y fotos de cada fase de día y de noche.

**Solo lo puede decir una persona:** si el agua tras el cristal se ve bien en el móvil, si hay demasiada oscuridad y si el timbre asusta o cansa.

**Riesgo principal:** desde el tejado puede verse el borde del mundo (el agua acaba a unos 75 bloques por el oeste). Se mira en el ensayo; si se ve, esa
fase lleva menos distancia de visión.

## 12. Entregas

Cada una acaba probada en el PC y se para. Se instala todo junto al final, con permiso para reiniciar.

1. **El modo noche admite dos historias.** No se nota nada jugando: Hogwarts, igual que hoy. *Hecha el 2027-01-01, sin instalar.*
2. **Las cinco zonas:** copias, sellos, agua, unos 50 sitios de página, pilas, calderos y salidas. La fase 5, con las plantas altas aún vacías. *Hecha el 2027-01-01, sin instalar.*
3. **Las plantas altas de A** amuebladas, el pueblo bajo el agua y el tejado. *Hecha el 2027-01-02, sin instalar.*
4. **Lo que la hace suya:** garita, textos, taquillas, misiones, timbre y los tres sustos. *Hecha el 2027-01-02, sin instalar.*
5. **Repaso:** noche completa en el ensayo, libro, guía y boletín. Aquí se pregunta si se instala. *Hecha el 2027-01-02: `docs/entrega-noche-instituto.md`.*

## 13. Fuera de esta versión

- Las 2.ª plantas de B y C y el anexo de C siguen cerrados.
- El mapa suelto del instituto no cambia.
- Voces nuevas, dos noches a la vez y poderes de Slender distintos de los que hay, salvo el timbre.
