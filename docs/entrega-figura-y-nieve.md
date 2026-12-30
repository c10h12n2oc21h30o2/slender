# Slender con forma propia y nieve de tele: entrega (Slender 1.18.0)

Pedido por Two después de la 1.17.0; eligió la figura **B** de dos muestras. La spec está en
`docs/superpowers/specs/2026-12-30-figura-y-nieve-design.md`.

## Qué hay

- **Figura** (`docs/la-figura.png`): Slender ya no es un muñeco con skin. Es una silueta encorvada de cuello largo, con la
  máscara de El Hueco ladeada, garras que casi rozan el suelo y ocho tentáculos (89 piezas y ninguna descarga).
- **Se mueve:** recogido y quieto mientras nadie lo mira. Al mirarlo abre los tentáculos, los mece y tuerce la cabeza.
  Persiguiendo lleva las garras por delante, y bajo un techo de dos bloques se agacha.
- **Muerte:** aparece recogido, se abre, se lanza con las garras hacia ti y la señal se pierde hasta el negro.
- **Sustos:** los mismos y al mismo ritmo, con la figura nueva; en cada sitio sale con los tentáculos y la cabeza de otra
  forma. Al desaparecer, un golpe de nieve.
- **La estática se ve:** nieve de tele a pantalla completa. Motas sueltas desde el 20 %, ráfagas desde el 45 %, más
  seguidas desde el 70 % y casi todo el rato desde el 85 %.
- **Las reglas no cambian:** ni distancias, ni velocidad, ni lo que tarda en subir la estática. Con la estática alta se ve
  peor, que es la idea.
- **Ajustes nuevos**, que aparecen solos en el config:
  - `slender.figura: false` vuelve al muñeco de la 1.17 para todos.
  - `static.nieve: false` quita la nieve.

## Instalar

1. Cambia `Slender.jar` y reinicia el servidor. `/version Slender` debe decir **1.18.0**.
2. No hay que reconstruir ningún mapa ni tocar el config. Si vienes de la 1.16.0, falta la reconstrucción que pedía la
   1.16.1: `/slender build hw_ala_este` (unos 4 min).

Para volver atrás basta con el jar anterior: las dos claves nuevas las ignora.

## Quién ve qué

| | Figura | Nieve |
|---|---|---|
| Java 1.21.2 o posterior | sí | sí |
| Java de la 1.19.4 a la 1.21.1 | sí | no |
| Java anterior a la 1.19.4 | El Hueco (muñeco) | no |
| Bedrock | El Hueco (muñeco) | no |

El siseo, las letras revueltas y el mareo de la estática siguen igual para todos.

## Arreglado al ensayar

- La nieve tapaba a Slender justo al verlo. Ahora, mientras lo ves, solo hay motas; el golpe llega cuando desaparece.
- En los saltos cortos se le veía cruzar volando. Ahora se esfuma y sale en el otro sitio.
- Un cliente de Java anterior a la 1.19.4 no conoce estas piezas y no habría visto a Slender: se le enseña El Hueco.
- Con Java de la 1.21.2 a la 1.21.11, una de las capas de la nieve salía como un tablero rosa y negro a pantalla completa:
  la 26.1 cambió esa textura de carpeta. Ahora se pide a cada versión donde la tiene.
- Si el servidor se apagaba justo mientras uno falso cruzaba, el plugin se paraba a medias y no recogía la partida. Ahora
  la recoge entera; al volver a entrar, el jugador está donde estaba antes de jugar.
- Para un jugador de Bedrock ya no se crean las 88 piezas de cada susto, que no ve nadie.

## Límites

- **Destellos:** los cambios fuertes de brillo van como mucho a 2,5 por segundo. Más de tres pueden dar un ataque a quien
  tenga epilepsia fotosensible. Si a alguien le molesta, `static.nieve: false`.
- **Tercera persona (F5):** el juego no pinta ahí la nieve, igual que no pinta la calabaza.
- Los tentáculos no chocan con nada: atraviesan paredes y techos.
- La figura y la nieve en el móvil, y las voces y la estática de verdad, piden un paquete de recursos (entrega 3).

## Cómo se ha probado

- 427 pruebas automáticas.
- Un Paper 26.3 aislado en el PC, con una copia del mundo de Slender, el mismo ViaVersion del servidor y el cliente de
  Minecraft de verdad en una ventana oculta: posturas, saltos, sustos, persecución y muerte filmados, también en los
  rincones más estrechos, haciéndose pasar por Bedrock, con las dos opciones apagadas y apagando el plugin a mitad de una
  partida.
- Partidas aceleradas en los diez mapas, una de ellas hasta escapar. Sin errores en consola y sin piezas olvidadas.
- Coste en el PC: crear una figura, unos 9 ms una sola vez; moverla o cambiarla de postura, 0,2 ms.

## Lista de comprobación en el servidor

- [ ] En Java, Slender es la figura con tentáculos, y al mirarlo se abre.
- [ ] En el móvil sigue saliendo El Hueco, uno solo, y no aparece nada raro alrededor.
- [ ] La nieve sube al mirarlo, se va al apartar la vista y no queda nada en la pantalla al salir de la partida.
- [ ] En una partida con un jugador de Slender, él no ve su propia figura y los demás sí.
- [ ] Con gente jugando, el servidor aguanta las 20 vueltas por segundo.
