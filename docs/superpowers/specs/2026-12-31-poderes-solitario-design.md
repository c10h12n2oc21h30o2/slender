# Poderes propios en solitario: «te quita la cabeza» y «tu doble» (1.21.0)

**Fecha:** 31 de diciembre de 2026
**Estado:** aprobado por Two («Sí, prográmalos»)

## Por qué

En LA NOCHE ENTERA, Slender estrena un poder por fase. Los de la 4 (caza cabezas) y la 6 (suplantar) necesitan a otro
jugador, así que quien juega solo llega a esas fases y no encuentra nada nuevo. Two juega sobre todo solo.

## Qué se quiere

- Un poder propio para la fase 4 y otro para la 6 cuando la fase **empieza con un solo superviviente**.
- Que den miedo por algo que le pasa **a quien juega**, no a un tercero.
- Que se puedan evitar o superar con lo que ya se tiene (linterna, oído, piernas), y que se expliquen solos.

**No se quiere:** muertes de golpe, más oscuridad, que se junten con los sustos de siempre, ni tocar lo que pasa en grupo.

## Las opciones que se vieron

| Fase | Elegida | Descartada | Por qué |
|---|---|---|---|
| 4 | Te quita la cabeza **a ti** y tienes 30 s para recuperarla | Competir con él por la cabeza de un alumno, a cambio de un premio | Es menos personal y no da segunda oportunidad |
| 6 | Tu doble repite tu camino y se deshace alumbrándolo | Que el doble vaya directo a por ti, como en grupo | Se parece demasiado al susto del alumno que ya hay en las Aulas |

## Cuándo

Solo si la fase empieza con **un** superviviente (los perdidos que miran no cuentan). Si empiezan dos y uno muere, sigue
siendo una fase de grupo.

Como los demás poderes, se quedan en las fases siguientes: la cabeza, de la 4 a la 7; el doble, en la 6 y la 7.

## Fase 4: te quita la cabeza

1. La primera vez que vas a morir en la fase (te atrapa o te puede la estática) ves la escena de la muerte entera, con su
   «Dame tu cara». **No es una muerte:** no cuenta en el diario ni gasta vela.
2. Despiertas a unos 20 bloques **andando** de donde caíste (de 18 a 32). Tu cabeza está donde caíste: brilla a través de
   las paredes, te sigue con la mirada y te llama («Ven», «Estoy aquí»; de cerca, «Más cerca»; cuando queda poco, «Ya
   falta poco»). Empieza en cuanto acaba «Dame tu cara», sin pisarla. Todo lo demás se calla y los sustos de siempre esperan.
3. Tienes **30 segundos**. Junto a la batería hay una flecha que sigue los pasillos hasta ella y los segundos que quedan.
   Los bordes de la pantalla se ponen rojos y tu corazón va marcando el tiempo.
4. Sin cabeza no puedes coger páginas **ni salir** (te lo dice si lo intentas): si se pudiera, en la huida serían 30
   segundos sin Slender y con la puerta abierta. Lo demás funciona: linterna, pilas, baúles y objetos. **El reloj de la
   partida se para** mientras te falta: al recogerla estás donde te atraparon y con el mismo tiempo.
5. La recoges **pasando por encima**. Vuelves a estar entero y sigues.
6. Slender no está en esos 30 segundos: viene de camino. Si llega y la cabeza no está, se le oye gritar desde allí y vuelve
   a rondar. Si llega y sigue ahí, se la lleva y mueres como siempre.
7. Pasa **una vez por fase**. A la segunda mueres directamente.

Dónde se despierta: en un sitio desde el que se llega andando a la cabeza, mejor si no se la ve desde ahí, y mirando hacia
donde hay que ir; en la huida, el más alejado de la salida (que despertar no sea un premio). Si no se encuentra ninguno, o el camino aún no se ha calculado,
no hay carrera justa: muerte de siempre.

## Fase 6: tu doble

1. De vez en cuando aparece por donde has pasado, a 22 pasos detrás de ti y fuera de tu vista, alguien con **tu nombre
   encima** y **tu linterna en la mano**. Repite el camino que acabas de hacer, con tus saltos y tus agachadas, andando.
2. Se le oyen los pasos, y de vez en cuando te susurra «Date la vuelta». Lo ves venir: lleva su luz.
3. **Alumbrándolo de frente** se para y tiembla; a los 2 segundos se deshace. Si dejas de alumbrarlo, sigue andando y va
   recuperándose.
4. Si te alcanza, resulta ser él: la cara delante y estática (+30, sin pasar de 90: **no puede matarte**).
5. A los 30 segundos desaparece solo. Anda un poco más despacio que tú, así que sin pila basta con no pararse.
6. Mientras está, Slender no sale ni sube la estática, y los sustos de siempre esperan. Al irse, 5 segundos de margen.
7. La primera vez de cada fase, cuando lo ves, un aviso: «Ese eres tú. No dejes que te alcance: alúmbralo.» Va por el chat
   y, más corto, junto a la batería: en el ensayo, un título en mitad de la pantalla lo tapaba.

No empieza en la huida, ni con Slender a la vista, ni mientras te falta la cabeza.

El nombre encima es lo que lo delata: en el servidor no hay skins (cuentas sin verificar), así que el muñeco sale con la
cara por defecto, y en partida los nombres de los jugadores nunca se ven.

## Ajustes (`noche:`)

```yaml
sin-cabeza: {segundos: 30, cerca: 18, lejos: 32}
doble: {enfriamiento: 120, prob: 0.03, detras: 22, velocidad: 4.0, alumbrar: 2, dura: 30, estatica: 30}
```

`segundos: 0` quita el primero y `prob: 0`, el segundo.

## Cómo encaja

- **Reglas puras, con pruebas** (`logic`): `HeadRace` (la carrera: qué dice la cabeza y cuándo se acaba), `Trail` (por dónde
  ha pasado el jugador), `Twin` (el doble: avanzar, alumbrado, alcance) y `WayOut.to` (lo que se anda hasta un sitio).
- **Lo que se ve y se oye** (`game`): `LostHead`, `TwinBody` y lo que comparten, `PrivateLight` (una luz que solo ve él) y
  `RedEdges` (los bordes rojos, también los de la escena de la muerte), sobre el `ScareKit` de siempre.
- **Quién manda** (`night`): `HeadTheft` y `Doppelganger`, detrás de `SoloPowers`, que no hace nada si la fase no empieza con
  uno solo. `NightPowers` no se toca: mientras pasa algo de esto, espera.
- **La partida** (`Game`): antes de matar pregunta a la fase (`PhaseHooks.onCaught`), y también si puede coger páginas y salir
  (`whole`), si el reloj corre (`clockStopped`) y qué poner junto a la batería (`status`). `SurvivorState.away` es «está
  viendo su muerte, pero vuelve»: no cuenta como vivo para nadie y la partida no se acaba.

Los teléfonos no pintan el brillo a través de las paredes ni la cabeza de piezas: ven la cabeza como objeto en el suelo, con
su luz, su voz y la flecha. Los bordes rojos allí son una bruma roja, así que solo salen en los últimos 10 segundos.

Las frases ya están en el paquete de sonidos: no hay que hacer ni publicar uno nuevo.

## Cómo se sabe que está bien

- Pruebas de cada regla pura, vistas fallar antes.
- En el servidor de ensayo, con un cliente de verdad: fase 4 sola (recogerla, no llegar, y morir la segunda vez), fase 6 sola
  (alumbrarlo, que te alcance, que se canse) y una fase 4 y una 6 con dos jugadores para ver que no cambia nada.
- Las 564 pruebas de antes siguen pasando.

## Lo que no entra

- Cambios en los poderes de grupo.
- Skins propias para el doble (si un día el servidor las tiene, el doble las llevará sin tocar nada).
- Voces nuevas.
