# Que Slender doble esquinas, dos jugadores y arreglos (1.22)

Pedido por Two el 2026-12-31 tras el repaso general: «si empieza, haz también "lo que puede esperar" y busca más cosas».

## Por qué

Bajo techo, Slender casi nunca llega andando: `Director.creep` va en línea recta y se para en la primera pared.
Simulado con copias de los mapas (jugador quieto, 400 sitios al azar por mapa):

| Mapas | Llega recto con fuerza 1 / 4 / 8 | Encuentra dónde aparecer con fuerza 1 |
|---|---|---|
| Bosque, maizal, sanatorio | 27-30 % / 37-43 % / 68 % | 94-96 % |
| Mazmorras, Ala Este, Patio, Aulas, Torres | 0-4 % / 1-11 % / 27-41 % | 31-81 % |

Andando hay camino casi siempre (66-100 %).

## Qué cambia

1. **Dobla esquinas.** Si en línea recta no puede seguir, va por el camino andando hasta su objetivo (`WayOut.Hunt`), a la
   misma velocidad de siempre. Ni nada ni salta desde más de 3 bloques. Sigue quieto si lo miran.
2. **No cambia cada cuánto se teletransporta**, ni lo rápido que anda: bajo techo pasa a ser como el bosque, no peor. Con
   poca fuerza el teletransporte llega antes que él; quieto y con fuerza alta, te alcanza.
3. **Encuentra sitio.** Si probando a esa distancia no hay dónde, busca entre los sitios andables de alrededor.
4. **Se le nota venir.** Por el camino se le oyen los pasos de cerca, y las puertas que cruza se abren solas.
5. **Dificultad para dos** (`game.duo`), a medio camino entre solo y grupo; y las reglas siguen a los que **quedan vivos**:
   el último ya no se enfrenta a lo que era para un grupo.
6. **Arreglos.** Un inventario guardado que no se puede leer se aparta en vez de borrarse; no suplanta mientras lo tiene
   desterrado Lumos; las cabezas de los compañeros no preguntan a Mojang.

## Enfoques

- **Camino con lo ya calculado (elegido).** `WayOut` conoce todos los sitios andables; buscar hacia atrás desde el
  objetivo y parar al llegar a Slender cuesta poco y no toca el servidor.
- Usar un mob con el buscador de caminos del juego: otra entidad, en los móviles se vería, y no conoce las verjas.
- Teletransportarlo siempre a un sitio con línea recta: aparecería a la vista, que es lo que se quitó en 1.13.

## Lo que no entra

Que huya, que abra verjas de hierro o que persiga por el agua.

## Cambios al ensayar

- En escaleras y techos bajos tenía la cabeza dentro del techo y no alcanzaba a nadie, aunque lo tuviera al lado: ahora cuenta
  también si te ve desde el pecho.
- Medido en cinco mapas, desde 15-21 bloques andando y sin verse: llega y te coge en 6-13 s si no lo miras.
