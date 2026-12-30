# Que dé miedo: entrega (Slender 1.17.0)

Primera de las tres entregas de la revisión de miedo: solo código. La spec está en
`docs/superpowers/specs/2026-12-30-que-de-miedo-design.md`.

## Qué hay

- **Figura:** Slender es El Hueco (`docs/el-hueco.png`). La textura firmada va dentro del plugin y se usa si
  `slender.skin` está vacío; una skin puesta en el config o `slender.body: enderman` mandan sobre ella.
- **Muerte:** 2,5 s de escena. Silencio, la cámara gira hacia él, se te echa encima con la cara iluminada, grito y negro.
  El título con el resultado sale después.
- **Sustos:** cada jugador tiene su ritmo (calma, avisos, silencio, susto, respiro) y ve los suyos. Hay cinco: lejos,
  detrás, apagón, cruza y página. No se repite ninguno hasta que han salido todos, no matan y no salen en la huida.
- **Sonidos:** los volúmenes salen de medir cada fichero del juego. Se oyen el cuerno de la huida, los ruidos propios de
  los mapas, los pasos en cualquier suelo, los crujidos de Slender y el siseo de la estática. Una ambientación larga cada
  vez, con pausas.
- **Dificultad:** el enfado por no encontrar páginas va al ritmo del reloj de la partida; en solitario suma 3 como mucho.
- **Rótulos:** los largos ya caben en la pantalla.
- **Registro:** una línea por partida en la consola:
  `Partida bosque: SURVIVORS en 7:43, jugadores 1, páginas 8/8, muertes {}, sustos (salidos/vistos) lejos 1/1, …`
- **Ajustes nuevos**, que aparecen solos en el config: `game.scares`, `game.anger-seconds`, `game.solo.max-anger` y
  `noche.enfado-cada`.

## Instalar

1. Cambia `Slender.jar` y reinicia el servidor. `/version Slender` debe decir **1.17.0**.
2. La 1.17.0 no pide reconstruir ningún mapa ni tocar el config. Si vienes de la 1.16.0, falta la reconstrucción que
   pedía la 1.16.1: `/slender build hw_ala_este` (unos 4 min).

## Arreglado en la revisión final

- La cara llegaba a veces de espaldas dos décimas de segundo: el cliente gira la cabeza poco a poco. Ahora se gira
  antes, mientras espera bajo el mapa.
- En hierba, los pasos seguían sin oírse (−44 dB), y en piedra casi: suenan con el paso de otro suelo parecido.
- Al coger una página podía salir a 16 bloques, donde no impresiona. Ahora busca primero a menos de 9.
- En los rincones estrechos la cara se quedaba a oscuras.
- Un susto que no había cabido contaba como salido.
- Con el techo bajo o a menos de un bloque de una pared, la escena de la muerte también cabe.

## Límites

- **Destellos:** nunca más de tres por segundo, por la epilepsia fotosensible.
- **Bedrock:** el giro de cámara, los títulos y el corte de sonidos pasan por Geyser; la sacudida de daño, no. Falta verlo
  en el móvil.
- **Sonidos del juego:** la estática y los susurros son los que trae Minecraft. Voces y estática de verdad piden un
  paquete de recursos (entrega 3).

## Encontrado al ensayar, sin arreglar

- En Mazmorras (la poza junto al lago de la salida), Aulas, Torres y el ala este hay rincones donde se puede caer y no
  salir andando. Sale del cálculo del camino a la salida (`WayOut`) sobre los bloques del mundo; ya estaban antes.

## Cómo se ha probado

- 397 pruebas automáticas.
- Un Paper 26.3 aislado en el PC, con una copia del mundo de Slender y el cliente de Minecraft de verdad en una ventana
  oculta y sin sonido: escenas filmadas fotograma a fotograma, y partidas enteras aceleradas en los diez mapas con un
  paseante que coge páginas y se deja atrapar. Sin errores en consola y sin entidades olvidadas al acabar.

## Lista de comprobación en el servidor

- [ ] Slender es la figura de la máscara blanca, no un Enderman (Java y móvil).
- [ ] Morir: giro, cara iluminada, negro y después el resultado (Java y móvil).
- [ ] Que te reviva un compañero con el caldero después de una muerte: ves, te mueves y tienes la linterna.
- [ ] Un par de partidas: los sustos asustan y no cansan. Si son pocos o muchos, `game.scares`.
- [ ] Se oyen los ruidos del mapa, los pasos detrás y el cuerno de la huida, sin que ninguno moleste.
- [ ] En el móvil no se queda todo mudo en ningún momento.
- [ ] La línea «Partida …» sale en la consola al acabar.
- [ ] Con gente jugando, el servidor aguanta las 20 vueltas por segundo.
