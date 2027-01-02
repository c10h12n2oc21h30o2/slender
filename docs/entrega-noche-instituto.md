# La Noche del instituto: entrega (Slender 1.23.0)

Pedida por Two el 2027-01-01: «Sí, prepara el diseño de la Noche del instituto» y «Sí, empieza». Hecha en cinco entregas.
Diseño: `docs/superpowers/specs/2027-01-01-noche-instituto-design.md`. Planes de las entregas 1 a 4: `docs/superpowers/plans/2027-01-0*`.

## Qué hay

Una segunda historia para el modo noche, en el IES Lagoa de Antela. Las reglas son las de La Noche Entera; cambian el sitio, lo que
se busca y el ritmo.

| Fase | Sitio | Páginas (1 / 2-3 / 4-5 / 6+) | Agua fuera | Él aprende |
|---|---|---|---|---|
| 1 | El patio y el pabellón | 2 / 3 / 4 / 5 | charcos | nada |
| 2 | Edificio B | 4 / 5 / 6 / 8 | 1 bloque | apaga luces, oye correr; empieza el timbre |
| 3 | Edificio A | 4 / 5 / 6 / 8 | 2 | caza cabezas |
| 4 | Edificio C | 5 / 7 / 9 / 11 | 3 | fogonazo, suplantar |
| 5 | Plantas de arriba del A y tejado | 6 / 8 / 10 / 12 | 4 | perseguir |

- **Se entra** por el arco INSTITUTO: «Elige modo», la vela del centro. Nueva, continuar o unirse.
- **El timbre:** suena 4 s y escucha 8. Quien se mueve de pie queda oído; si nadie se mueve, 20 s sin él. Espera si alguien ya tiene
  un problema encima y nunca mata.
- **La garita de Xosé** hace de Sala: círculo, altar, tablón con el parte de ronda, taquillas y salida.
- **Taquillas** (linterna, plano, café, extintor) con los mismos números que las casas. Bata y careta, los dos objetos raros.
- **Para ganar velas:** la gata Lúa, las fotos de la orla o las velas de la romería, y la luz de la laguna.
- **Tres sustos nuevos:** pasan lista, alguien detrás del cristal y el pueblo que se enciende con cada página.
- **Dos plantas nuevas en el A**, amuebladas, con el pueblo bajo el agua y el tejado.
- **Libro propio** de 30 páginas (`/slender libro instituto`), página en la guía y nota de la 1.23 en «La Noche Entera».

Hogwarts sale igual: sus páginas, tiempos, poderes, misiones y textos están fijados con pruebas sacadas de la 1.22.0.

## Instalar

1. Copia `Slender.jar` a `plugins/` y reinicia. `/version Slender` debe decir **1.23.0**.
2. Sin nadie jugando, `/slender build noche-instituto` (3 min en el PC, algo más en el portátil; ocupa menos de 70 MB). Hasta entonces, la vela del arco dice qué falta y no empieza nada.
3. El paquete de sonidos es el mismo y `Slender-Geyser.jar` no cambia. El config se completa solo.
4. El kit `slender` de EssentialsX reparte copias viejas de los dos libros, escritas dentro de `kits.yml`. Con las órdenes de la sección
   1.12.4 de `INSTALACION.md`, más `/slender libro instituto {player}`, daría siempre los de la versión instalada.
5. Boletín preparado, sin publicar: `build/2027-01-02-slender-noche-instituto.txt`.

## Desviaciones respecto a la spec

- Hay 70 sitios de página, no unos 50, y cada página lleva una luz invisible encima, como en Hogwarts.
- El libro va aparte: al de La Noche Entera solo le quedaban seis páginas libres.
- Las casas del pueblo se ven por claraboyas y por el humo de la chimenea; solo con las ventanas no se distinguían desde arriba.
- Quien está al otro lado del cristal va de gris y en un hueco sin agua y con luz: dentro del agua no se le veía.
- Se añadió, para todos los mapas: al construir en terreno nuevo el servidor ya no se para, y si una obra falla se dice y se puede repetir.

## Arreglado en la revisión

- **Con una fase en marcha se podía abrir el menú de mapas, pulsar la vela y «unirse» a la propia noche.** Dejaba sin linterna y sin
  objeto hasta la fase siguiente. Ahora dice que ya estás en una partida, también si el menú se quedó abierto de antes.
- **Las ayudas de `/slender`, `/slender noche` y `/slender libro`** se habrían quedado en el servidor con el texto viejo: el config
  guarda los textos que ya tenía. Se ponen al día solas, salvo que se hayan cambiado a mano.
- Quien caía al agua de fuera en la fase 4 se quedaba en ella. Ahora vuelve a los 5 s (entrega 4).

## Ensayo de la instalación

En el servidor de ensayo, con la configuración y las 11 noches guardadas del de verdad, y el terreno de las zonas sin generar:

- El config gana solo los 69 ajustes nuevos y conserva lo que ya decía, salvo las tres ayudas que se ponen al día.
- Antes de la obra, el botón dice la orden que falta y no empieza nada. La obra: 3 minutos, sin ningún aviso de parada.
- La noche entera, de la fase 1 al amanecer, ganada y apuntada en el diario, sin errores. Una de Hogwarts guardada, continuada y ganada.
- Las 11 noches copiadas del servidor no cambian ni una letra hasta que su gente las continúe.
- 779 pruebas bien, con la compilación limpia.

## Probar en el servidor

- [ ] La noche en un móvil: la garita, el pueblo bajo el agua y quién está detrás del cristal.
- [ ] Dos jugadores de verdad: unirse a una noche ya empezada, caldero y voto.
- [ ] Si el timbre asusta o cansa (`noche-instituto.timbre`).
- [ ] Si hay demasiada oscuridad y si la fase 5 se hace larga.
