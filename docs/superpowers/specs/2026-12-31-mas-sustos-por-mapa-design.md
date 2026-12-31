# Tres sustos propios en cada mapa (1.22.0)

**Fecha:** 31-12-2026 · **Pedido por Two:** «haz también "lo que puede esperar"»: hoy cada mapa tiene un solo susto propio,
que sale una vez por partida; a la segunda partida ya se sabe cuál es.

## Qué se quiere

- Tres sustos propios por mapa. En una partida salen los que quepan, sin repetir, y en un orden distinto para cada jugador.
- Que salgan de lo que se lee en las páginas y en el diario, como los de la 1.19.
- Las mismas reglas de siempre: solo los ve quien los sufre, no matan, se cortan si llega Slender de verdad y durante la
  huida no hay ninguno. `ambiente.susto-propio: false` los quita todos.

No se quiere: voces nuevas (obligarían a todos a bajarse otra vez el paquete), más sustos por minuto (el ritmo lo sigue
llevando `FearPacer`) ni tocar los mapas.

## Formas de hacerlo

| | Pros | Contras |
|---|---|---|
| Repartir entre los mapas los diez que ya hay | casi gratis | un espantapájaros en las Mazmorras no pinta nada, y quien juega en varios mapas ya los conoce |
| Un susto nuevo y distinto para cada hueco (22) | variedad total | mucho código para verse una vez |
| **Cinco motores nuevos que cambian de aspecto según el mapa**, elegida | cada mapa tiene tres que le pegan; cinco cosas que probar, no veintidós | algún motor se repite en otro mapa, con otra cara |

## Los cinco nuevos

| | De dónde sale | Qué pasa |
|---|---|---|
| **Huellas** | «Las huellas van hacia el agua» | Manchas de sangre en el suelo, una detrás de otra, hacia ti, y no hay nadie. Al llegar, se va la luz. |
| **Todos se giran** | «Los espantapájaros miran», «¿Me has visto la cara?» | Un grupo de espaldas. En cuanto los ves, se giran todos a la vez. Se va la luz; al volver, solo queda uno. |
| **Llaman** | «Nadie llamó a la puerta» | Golpes en una puerta de verdad. Al mirarla se abre sola: no hay nadie. Se va la luz, y ya ha entrado. |
| **Vueltas** | «Está en el círculo», «No entres en el maíz» | Algo corre a tu alrededor, cada vez más cerca; se le ve pasar un instante. Se para. |
| **Murciélagos** | «Lo vi en el puente» | Una bandada sale huyendo hacia ti. Donde estaba, hay alguien. |

| Mapa | El de siempre | Nuevos |
|---|---|---|
| Bosque | el árbol | vueltas, murciélagos |
| Maizal | el espantapájaros | vueltas, espantapájaros que se giran |
| Sanatorio | las luces | llaman, pacientes que se giran |
| Instituto | las luces | llaman, alumnos que se giran |
| Terrenos | Filch | huellas, murciélagos |
| Comedor | la mesa | huellas, alumnos que se giran |
| Mazmorras | el eco | huellas, llaman |
| Ala Este | el gramófono | huellas, llaman |
| Patio | la armadura | armaduras que se giran, murciélagos |
| Aulas | el alumno | llaman, alumnos que se giran |
| Torres | la caída | huellas, murciélagos |
| Mapas propios | las luces (o el eco) | huellas, llaman |

## Cómo

- `Mood.acts`: la lista de cada mapa. Cada jugador los baraja al empezar; el visto no vuelve, el que se corta antes de verlo
  se queda para luego. Cuando no queda ninguno, la carta del mapa sale de la baraja.
- La parte que decide va en clases puras con test: `Prints` (por dónde vienen y a qué ritmo), `Crowd` (cuándo se giran),
  `Knock` (cuándo llama y cuándo abre), `Circling` (dónde va el que corre) y `Stage.group` (cómo se reparte un grupo).
- Todo se ve en Java y en Bedrock: bloques, maniquíes, armaduras y murciélagos. Las puertas son las de verdad, como en la
  1.19, y al acabar la partida vuelven a como estaban.
- El registro de fin de partida dice cuáles han salido y cuáles se han visto.

## Cambios al ensayar

- `/slender susto <cuál> [jugador]` (admin) lanza cualquiera de ellos a quien esté en una partida.
- A menos de 9 bloques solo se usan sitios a la altura del jugador: salía en huecos de escalera y encima de mesas.
- Solo llaman a las puertas que se ven de frente. De canto no se entendía de dónde venía.
- El grupo recuerda dónde cabía mientras cargan sus figuras: a veces no llegaba a salir.
- Las huellas acaban en alguien solo si terminan en el piso del jugador.
