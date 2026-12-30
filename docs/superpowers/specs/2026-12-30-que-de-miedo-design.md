# Que dé miedo (1.17.0, solo código)

Aprobado por Two el 30-12-2026 como «entrega 1» de la revisión de miedo: poner la figura El Hueco, una muerte que te
gire hacia su cara iluminada, repartir los sustos con calma, tensión y respiro sin repetir, y arreglar los sonidos y la
dificultad. Quedan para después la niebla y la hora por mapa, el fondo sonoro y las luces que se apagan (entrega 2) y el
paquete de recursos con voces (entrega 3).

## Lo que se midió antes

| Qué | Hoy |
|---|---|
| Figura | Un Enderman: las tres claves de skin están vacías en el servidor |
| Cara al morir | Dentro o detrás de una pared en el 19–30 % de los sitios del castillo; sin luz; tapada por el título |
| Muerte en solitario | El título de final sale en el mismo tick y pisa la cara |
| Apariciones | En pantalla en el 3–37 % de los intentos en el castillo; se van en cuanto las miras; sin sonido |
| Sonidos | Bocina de la huida a −52 dB (muda); grito y chillido a más distancia de la que se oyen; `enderman.stare` (14,4 s) relanzado cada segundo; 3 de los 4 susurros por debajo de −34 dB; pasos en hierba a −44 dB |
| Enfado por tiempo | +1 cada 90 s, pero desde 1.15 las fases duran más del doble en solitario: perdido en Terrenos llega a 7 (antes, 3) |

En el 98,5–100 % de los sitios hay alguna dirección con 2,4 bloques libres delante de los ojos: la escena cabe.

## Diseño

**Figura.** La textura firmada de El Hueco va dentro del plugin y se usa cuando `slender.skin` está vacío y
`slender.body` no es `enderman`. Lo que ponga el admin (cuenta o value + signature) sigue mandando. No se toca el config
del servidor.

**Muerte** (`logic/DeathShot`, `game/DeathScene`). Unos 2,5 s: silencio y la cámara gira hacia él (primero hacia donde
está el de verdad; si ahí no cabe, hacia donde mira el jugador; si no, a la dirección libre más cercana); se lanza hasta
la cara; grito, sacudidas y luz en su cara con el resto en negro; al final, seis bloques negros falsos alrededor de los
ojos. Los pies se hunden lo que haga falta para que la cara quede en pantalla aunque el techo sea bajo. El jugador pasa a
espectador desde el primer tick: sin mano ni barras, y con velocidad 0 no se mueve. El estado de la partida cambia en el
acto, como hasta ahora (muerte, diario, cabezas, fin); solo la presentación (título final y mensajes) espera a que acabe
la escena. Se deshace entera si lo reviven, se va o se limpia la partida. Nunca más de tres destellos por segundo.

**Ritmo** (`logic/FearPacer`, uno por jugador). Calma → avisos cada vez más seguidos → cinco segundos de silencio → susto
→ respiro. Sustos cada 100–150 s al empezar y cada 55–85 s con las páginas cogidas; el primero, a los 45–75 s. Se sacan
de una baraja, así que no se repiten hasta haber salido todos. Si Slender de verdad está cerca o a la vista, cuenta como
susto y los falsos esperan. En la huida no hay figuras falsas.

| Susto | Qué pasa |
|---|---|
| Lejos | La linterna falla un instante y hay alguien quieto a un lado, a 9–18 bloques |
| Detrás | Pasos que se acercan y se paran; si te giras, está a 4,5–7,5 bloques |
| Apagón | Se va la linterna dos segundos; al volver, está delante, a 4,5–7,5 bloques |
| Cruza | Pasa de lado a lado, a 7–14 bloques, a saltos: asoma, falta y ya está más allá |
| Página | Al girarte tras coger una página, está detrás de ti, a 4,5–9 bloques (o al fondo, si no cabe) |

Cada jugador tiene un solo falso Slender, que espera 80 bloques por debajo con la cara ya cargada y girado hacia donde
va a mirar. Más cerca no vale: un salto de menos de 64 bloques el cliente lo dibuja a trozos.

**Dónde se ponen** (`logic/Stage`). Sobre el suelo al que se llega andando, que ya calcula `WayOut` para la flecha; con
sitio para 2,6 de alto y visible desde los ojos. Mientras no está listo, como hasta ahora (`SlenderBody.ground`).
Nunca matan y casi no suben la estática.

**Sonidos.** Volúmenes elegidos con la medida de cada fichero (`logic/Loudness`, en dB: 0 es el máximo). De los 76 ruidos
propios de los mapas, 38 llegaban por debajo de −42 dB: ahora todos llegan al menos a −36, con más volumen, más cerca o
con otro parecido cuando el original no da más. La bocina pasa a un cuerno que se oye; el grito lejano y el chillido
suenan desde más cerca con el volumen que tocaba; una sola ambientación larga a la vez (`logic/Drone`), todas al mismo
volumen, con pausas y por fracción de páginas; un siseo de tele sin señal que crece con la estática; la mirada
(`enderman.stare`) se lanza una vez y se corta al bajar la estática; Slender cruje al quedarse quieto y al volver a
moverse, y ruge de lejos en la huida; pasos que se oyen en cualquier suelo; madera y puertas dentro, ramas fuera. A
Bedrock no se le manda nunca «calla esta categoría»: Geyser lo traduce por callarlo todo.

**Rótulos** (`logic/TitleFit`). Los títulos largos se salían de la pantalla: van en pequeño o en dos veces.

**Dificultad.** El enfado por tiempo va al ritmo del reloj de la partida: +1 cada 90 s en partida suelta y cada 125 s en
la noche, multiplicado por `tiempo-por-jugadores`. En solitario, el tiempo no suma más de 3. Perdido en Terrenos: 3,
como antes de 1.15.

**Config nuevo** (aparece solo, sin migración): `game.anger-seconds`, `game.solo.max-anger`, `game.scares`
(frecuencia, 0 = ninguno) y `noche.enfado-cada`.

**Registro.** Una línea por partida con las muertes y los sustos lanzados y vistos, para ajustar con datos.

## Enfoques descartados

- Pedir la skin a Mojang por nombre de cuenta: ya falló cinco veces en este servidor y depende de la red.
- Subir la probabilidad de los sustos de ahora: seguirían saliendo fuera de la pantalla y amontonados al azar.
- Pantalla negra o cara a pantalla completa con fuente propia: necesita paquete de recursos (entrega 3).

## Cómo se comprueba

Lógica pura con JUnit (ritmo, sitios, dirección de la muerte, ambiente, dificultad). Lo visual, en un Paper 26.3 aislado
en el PC con una copia del mundo de Slender y el cliente de Minecraft de verdad en una ventana oculta. En Bedrock, el
giro, los títulos, los efectos y el corte de sonido los traduce Geyser; la sacudida de daño no. Queda por ver en el móvil.
