# Ambiente propio en cada mapa y nadie atrapado: entrega (Slender 1.19.0)

Segunda entrega de la revisión de miedo pedida por Two. La spec está en
`docs/superpowers/specs/2026-12-30-ambiente-por-mapa-design.md`.

## Qué hay

- **Nadie se queda atrapado.** Quien lleva cinco segundos donde no hay salida (el lago de Terrenos, los fosos de las
  Mazmorras, los huecos de Torres, Aulas y Ala Este) ve todo negro, algo lo arrastra y aparece donde estaba antes de caer:
  «Algo te ha sacado de ahí.»
- **Anochece mientras juegas.** Se empieza al caer la tarde y cada página trae la noche. Al abrirse la salida, el cielo se
  pone rojo. Hay bruma de verdad, que toma el color del cielo, y se ve más lejos que antes.
- **Las lámparas avisan.** Si Slender anda a menos de 14 bloques, los faroles se vuelven azules y las antorchas, velas y
  hogueras se apagan; cuando se va, vuelven. Al coger una página, las de alrededor se apagan para siempre.
- **Las puertas se mueven.** De vez en cuando, la que acabas de cruzar se cierra de golpe a tu espalda, o una cercana se
  abre sola. Al acabar la partida, todas vuelven a como estaban.
- **Cada mapa suena distinto:** un fondo largo y flojo propio, que se corta en seco cuando viene un susto.
- **Un susto propio en cada mapa**, sacado de lo que se lee en él. Sale una vez por partida, entre los primeros, y solo lo
  ve quien lo sufre:

| Mapa | Qué pasa |
|---|---|
| Terrenos | Un farol a lo lejos: Filch, de espaldas. No es Filch. |
| Comedor | Las velas se apagan una a una hacia ti. Al volver la linterna, alguien está sentado a la mesa de profesores. |
| Mazmorras | Tus pasos tienen eco. Te paras, y el eco no: se acerca hasta respirarte en la nuca. |
| Ala Este | El gramófono, muy lento. Se corta. Alguien dice tu nombre y se abre una puerta. |
| Patio | Una armadura negra que está más cerca cada vez que dejas de mirarla. |
| Aulas | Un alumno de espaldas, llorando, al fondo del pasillo. Al acercarte ya no es un alumno. |
| Torres | Alguien cae desde arriba y se queda en el suelo. Lleva tu cara. |
| Bosque | Un árbol seco, blanco, con las ramas en alto, que se acerca cuando no lo miras. |
| Maizal | Un espantapájaros que hace lo mismo, siempre de cara a ti. |
| Sanatorio | Las luces del pasillo, una a una, y él. |

- **Las fases 4 y 6 de la noche en solitario** ya tienen algo suyo: el gramófono y el alumno.
- **Las reglas son las mismas:** ni la dificultad, ni las distancias, ni el tiempo cambian, y los mapas no se tocan.

## Instalar

1. Cambia `Slender.jar` y reinicia el servidor. `/version Slender` debe decir **1.19.0**.
2. No hay que reconstruir ningún mapa. El config se completa solo con esto. Si lo cambias, `/slender reload` lo aplica al
   momento, pero corta la partida que haya:

```yaml
ambiente:
  hora: true                  # empieza al anochecer, cada página trae la noche y la huida es con el cielo rojo
  niebla: normal              # poca, normal o mucha
  luces: true                 # se apagan cuando Slender anda cerca, y alrededor de cada página que cogéis
  puertas: true               # alguna se cierra sola; al acabar, todas vuelven a como estaban
  fondo: true                 # un sonido largo y flojo propio de cada mapa
  susto-propio: true          # el susto de cada mapa, una vez por partida (con game.scares: 0 no sale ninguno)
  rescate-segundos: 5         # quien cae donde no hay salida vuelve solo a un sitio seguro; 0 = no
```

Para volver atrás basta con el jar anterior: las claves nuevas las ignora.

## Desviaciones respecto a la spec

- **El fondo sonoro** no tiene clase aparte: los datos están en `logic/Mood`, junto al susto de cada mapa, y lo toca
  `game/SoundBed`. El Patio lleva viento, como los demás sitios al aire libre, y no el aire hueco del Comedor.
- **La linterna falla desde la primera luz** en el susto de las lámparas, no al final. Con ella encendida casi no se notaba
  que se apagaban.
- **Las luces de ese susto son solo las que se ven.** Antes podía gastarse en las de otra planta. Si donde estás no hay al
  menos dos a la vista, espera unos segundos a que pases por donde las haya; y si no, sale otro susto y este se queda
  pendiente hasta que entres en un sitio donde quepa. Lo mismo con los demás, y también si Slender aparece de verdad y
  te lo corta antes de que lo notes.
- **Si te quedas mirando al alumno (o a Filch) de lejos**, no se transforma allí al fondo: lo tienes delante.
- **Si no te giras, te salen delante.** El árbol, el espantapájaros, la armadura, el alumno y Filch empiezan donde no miras,
  y quien solo miraba al frente no los veía nunca. Ahora, a los siete segundos, te falla la linterna un instante y ahí están.

## Arreglado al ensayar

- La linterna no alumbraba al empezar hasta que te movías. El juego aplica la luz de cada trozo de mapa un rato después de
  colocarlo y pisaba la nuestra. Pasaba ya en versiones anteriores.
- Las velas flotantes del Comedor no se apagaban: son varas del End, y ahora quedan como las de cobre que ya hay al lado.
- El susto propio podía repetirse cada cinco o seis sustos. Ahora, si lo has visto, no vuelve en esa partida.
- El árbol parecía un cactus y la armadura gris no se distinguía de la piedra.

## Límites

- Lo que se ve apagado sigue encendido para el servidor: no salen monstruos (el mundo no los tiene), pero otro plugin que
  mida la luz no se entera.
- Con un Slender humano (asimétrico) las lámparas no avisan: lo delatarían. Las de alrededor de las páginas, sí se apagan.
- La bruma y la hora en el móvil dependen de Geyser y no las he podido mirar.
