# Poderes para quien juega solo: entrega (Slender 1.21.0)

Pedido por Two: «empieza con los poderes de las fases 4 y 6». La spec está en
`docs/superpowers/specs/2026-12-31-poderes-solitario-design.md`.

## Qué hay

Solo en LA NOCHE ENTERA y solo si la fase la empieza **una persona**. En grupo no cambia nada.

- **Desde la fase 4, te quita la cabeza.** La primera vez que vas a morir en la fase ves la muerte de siempre, pero despiertas
  a unos 20 bloques andando de donde caíste. Tu cabeza se ha quedado allí: brilla a través de las paredes y te llama. Tienes 30
  segundos para pasarle por encima, con una flecha que sigue los pasillos y los segundos que quedan junto a la batería.
  - Mientras te falta no puedes coger páginas ni salir, el reloj de la partida se para, y ni él ni los sustos de siempre salen.
  - Si llegas, sigues sin gastar vela; cuando él va a buscarla y no está, se le oye gritar y vuelve a rondar. Si no llegas,
    mueres. A la segunda mueres directamente.
- **Desde la fase 6, te sigue tu doble.** De vez en cuando sale por detrás, fuera de tu vista, alguien con tu nombre encima y tu
  linterna, y repite el camino que acabas de hacer. Se le oyen los pasos y susurra «Date la vuelta».
  - Alumbrándolo de frente se para y tiembla, y a los 2 segundos se deshace. La primera vez te lo explica un aviso.
  - Si te alcanza, es él: el susto y +30 de estática, sin pasar de 90, así que no puede matarte.
  - Anda algo más despacio que tú: sin pila basta con no pararse, y a los 30 segundos se va solo.

## Instalar

1. Copia `Slender.jar` a `plugins/` y reinicia. `/version Slender` debe decir **1.21.0**.
2. No hay que reconstruir ningún mapa. El paquete de sonidos es el mismo de la 1.20.2: nadie se lo vuelve a bajar y
   `Slender-Geyser.jar` puede quedarse como está.
3. El config se completa solo con esto, dentro de `noche:`

   ```yaml
   sin-cabeza: {segundos: 30, cerca: 18, lejos: 32}
   doble: {enfriamiento: 120, prob: 0.03, detras: 22, velocidad: 4.0, alumbrar: 2, dura: 30, estatica: 30}
   ```

   `segundos: 0` quita el primero y `prob: 0`, el segundo.
4. El libro de La Noche Entera lo cuenta en las páginas 25 y 28. Los que ya estén repartidos no cambian: hay que darlos otra vez
   (`/slender libro noche <jugador>`).

## Desviaciones respecto a lo aprobado

La spec ya está corregida. Lo que cambió al hacerlo:

- **Sin cabeza tampoco se puede salir**, no solo coger páginas. Si se pudiera, en la huida serían 30 segundos sin Slender y con
  la puerta abierta.
- **El reloj de la partida se para** mientras te falta. En la huida, si no, la cabeza se comería el tiempo de salir.
- **Despiertas mirando hacia donde hay que ir**, no hacia la cabeza: en línea recta muchas veces hay una pared.
- **La cabeza te llama cuando acaba «Dame tu cara»**, un segundo y medio después de despertar.
- **El aviso del doble va por el chat y junto a la batería.** Un título en mitad de la pantalla lo tapaba justo a él.
- **No son solo de la 4 y la 6.** Como los demás poderes, siguen en las fases de después: la cabeza hasta la 7 y el doble en la
  6 y la 7. Nunca pasan los dos a la vez.
- **En el móvil** la cabeza es un objeto en el suelo, sin brillo a través de las paredes, y el rojo de los bordes, una bruma que
  sale solo en los últimos 10 segundos. La flecha, las voces y el doble son iguales.

## Arreglado al ensayar

- **La cabeza daba la espalda** y estaba medio hundida en el suelo.
- **«Dame tu cara» se cortaba a la mitad**: la primera llamada de la cabeza la callaba. El susurro del doble podía hacer lo
  mismo con la página que te estuvieran leyendo. Ahora los dos esperan a que acabe.
- **El doble perdía el camino** si no dejabas de correr, y no llegaba a salir nunca.
- **Se despertaba de cara a una pared.**
- **Cada vez que se ponía la cabeza, el servidor preguntaba a Mojang** por una cuenta que no existe (el servidor no las
  verifica) y lo dejaba escrito en el registro.

De antes, y visto al probar esto:

- **El menú de las cartas se quedaba abierto** al empezar la fase, tapando la vista, si no habías elegido.
- **El título de cada fase salía cortado** por los lados en Java: «Fase 5: Hogwarts: Patio de Transformaciones» no cabe en una
  línea. Ahora va en dos.

## Límites

- **No lo he visto en un móvil de verdad**, solo lo que le llega a uno de mentira a través de Geyser.
- El doble lleva tu nombre, pero no tu skin: el servidor no las tiene y sale con la cara por defecto.
- Si no hay un sitio justo donde despertar, o te atrapa antes de que el plugin haya calculado los caminos del mapa (los
  primeros segundos de la fase), mueres como siempre.
- Si empiezan dos y uno muere o se va, sigue siendo una fase de grupo: al que queda no le salen estos poderes.
- Los tiempos y las distancias los he probado con un jugador que anda solo por el mapa, sin miedo y sin perderse. Si a una
  persona se le hacen cortos los 30 segundos, se cambian en el config.

## Cómo se ha probado

- **603 pruebas**, todas bien, en una compilación desde cero. Las reglas nuevas se vieron fallar antes de hacerlas.
- **En un servidor de ensayo** (Paper 26.3) con el juego de Java de verdad:
  - fase 4 a solas: recogerla, no llegar, la segunda muerte, en la huida y salirse a la mitad;
  - fase 6 a solas: alumbrarlo, que te alcance, que se canse y que venga por su cuenta (tardó 65 segundos);
  - con dos jugadores: en la 4, la primera muerte es de verdad; en la 6, casi dos minutos andando sin ningún doble.
- **Con un móvil de mentira** a través de Geyser: las dos fases. Le llegan el nombre y la linterna del doble, la cabeza en el
  suelo, la flecha, los avisos y las voces enteras.
- La última pasada, con el mismo `Slender.jar` que se entrega.
