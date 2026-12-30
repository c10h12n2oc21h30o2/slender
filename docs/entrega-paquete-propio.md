# Voces, estática de verdad y la figura en el móvil: entrega (Slender 1.20.0)

Tercera y última entrega de la revisión de miedo pedida por Two. La spec está en
`docs/superpowers/specs/2026-12-30-paquete-propio-design.md`.

## Qué hay

- **Slender habla.** Todas las voces están hechas aquí, con las de Windows y tratadas después; no hay nada de otros.
  - Cada página la lee alguien, como en una cinta vieja. Son 122 frases y cada una tiene siempre la misma voz: 52 las lee un
    hombre y 70 una mujer. Las de mujer van al oído (24), rotas (27) o a dúo con un hombre muy grave (19), y en cada mapa salen
    las tres. En la 1.20.0 las leía la voz de Windows tal cual y sonaban a robot; se cambió en la 1.20.2.
  - Cuando queda una sola, te lo dice al oído: «Queda una».
  - Los susurros entre sustos ahora se entienden: 14 frases, y no repite hasta haberlas dicho todas.
  - Con la estática alta, a veces hay alguien debajo del ruido.
  - En el susto propio de cada mapa dice algo:

| Mapa | Qué dice |
|---|---|
| Terrenos | «¿Qué haces fuera de la cama?» |
| Comedor | «Siéntate» |
| Mazmorras | «¿Por qué te paras?» |
| Ala Este | «Baila conmigo», y el gramófono suena con su propio disco |
| Patio | «¿Quién anda ahí?» |
| Aulas | «¿Me has visto la cara?» |
| Torres | «Salta» |
| Bosque | «No te muevas» |
| Maizal | «Te estaba esperando» |
| Sanatorio | por megafonía: «Atención. Queda una persona en el edificio» |

- **Ruidos propios** en vez de los del juego: el golpe de verlo, el alarido al morir, el corte de la señal, su respiración, una
  nota que sube mientras lo miras, la sirena de la salida, una caja de música sin cuerda y seis fondos.
- **La estática es ruido de tele:** cuatro fuerzas dibujadas a pantalla completa. Con poca, solo ensucia los bordes. Con mucha,
  algún fotograma lleva su silueta dentro. Al morir, su cara llena el ruido antes del negro.
- **En el móvil se ve la misma figura que en Java**, con los tentáculos que se abren, la cabeza ladeada y las garras. La
  estática es una bruma gris que se cierra y un temblor de cámara.
- **Nadie está obligado.** Quien no tenga el paquete juega como en la 1.19.0: los mismos sonidos, la misma nieve y, en el
  móvil, El Hueco.
- **Las reglas son las mismas:** ni la dificultad ni el tiempo cambian, y los mapas no se tocan.

## Instalar

El paquete de Java se baja de GitHub, así que **primero se sube** y luego se reinicia.

1. En `main` tiene que estar `paquete/Slender-<huella>.zip`. Los de versiones anteriores no se borran: alguien puede
   tenerlos a medio bajar.
2. Copia `Slender.jar` a `plugins/` y `Slender-Geyser.jar` a la carpeta `extensions/` de Geyser.
3. Reinicia el servidor y Geyser. `/version Slender` debe decir **1.20.0** y el registro, «Paquete propio (…) publicado: se
   manda a quien entra». En el de Geyser, «Paquete de Bedrock …».
4. No hay que reconstruir ningún mapa. El config se completa solo con esto:

```yaml
paquete:
  enviar: true
  url: "https://raw.githubusercontent.com/c10h12n2oc21h30o2/slender/main/paquete/Slender-{sha1}.zip"
  voces: true                 # false: nadie habla (ni susurros ni páginas leídas); los ruidos siguen
  figura-movil: true          # false: en el móvil, el muñeco de siempre
```

La primera vez, cada jugador de Java baja 5,7 MB y cada móvil 4,5 MB. Va en la misma tanda que los paquetes de AnimeAbilities,
así que la pantalla de carga sale una sola vez.

Para volver atrás basta con el jar anterior, y quitar `Slender-Geyser.jar` si se quiere: las claves nuevas las ignora.

## Órdenes nuevas (admin)

- `/slender ver [jugador]`: le pone la figura delante, solo a él, con todas sus posturas, y luego la estática. Es para mirarla
  en el móvil sin jugar. No mata.
- `/slender oir`: lista de todos los sonidos; se pincha en uno y suena.
- `/slender paquete`: quién lo tiene puesto y si está publicado. `/slender paquete reenviar [jugador]` se lo ofrece otra vez.

## Desviaciones respecto a la spec

La spec ya está corregida. Lo que cambió al hacerlo:

- **El zip no va dentro de `Slender.jar`**, solo su huella: así el jar sigue pesando 2 MB.
- **La postura de la figura la manda el plugin** también al móvil, en vez de inventarla el móvil: así es la misma que ven los
  de Java en ese momento.
- **`/slender ver`** no estaba prevista. Hace falta para poder mirar la figura en un móvil de verdad.

## Arreglado al ensayar

- **El Bosque, el Maizal y el Sanatorio no tenían voz en las páginas.** Sus frases están en el código de cada mapa y no se
  habían grabado. Ahora hay una prueba que falla si a una frase le falta su voz.
- **Al morir, a veces se veía la sala vacía** un instante, entre la cara y el negro. Pasaba también en la 1.19.0.
- **Si al entrar te cambian de mundo**, el juego cierra la pregunta del paquete sin que la contestes. Al llegar a Slender se
  vuelve a ofrecer.
- **El golpe tapaba el final de la frase** en el Comedor, los Terrenos, el Bosque y el Maizal, y un susurro podía caer encima de
  una página. Ahora habla una sola voz cada vez, y el susto espera a que acabe.
- **En el móvil, el rojo de la muerte** tapaba la bruma de la estática.
- **Al actualizar, el móvil podía quedarse con el paquete viejo** (visto al preparar la 1.20.2). Los guarda por su versión, que
  salía del contenido y podía bajar. Ahora sale primero de la del plugin, así que sube en cada entrega.

## Límites

- **No he podido verlo en un móvil de verdad ni oír las voces.** He comprobado lo que le llega a un móvil de mentira y que un
  reconocedor de voz entiende las frases. Si dan miedo o suenan raras, solo lo dice quien las oye: Two las dio por buenas, menos
  las de mujer de las páginas, y para esas oyó tres muestras y pidió mezclarlas.
- Una frase cambiada en el config no tiene voz: sale escrita y no la lee nadie.
- Las voces son en español. Los subtítulos, en español y en inglés.
- Si le pones otra skin a Slender, la cara cambia en Java; en el móvil y en el ruido de la muerte sigue siendo El Hueco, que va
  dibujado en el paquete.
- Java anterior a la 1.20.3 no lleva el paquete: solo puede tener uno del servidor y perdería los demás.
- Si a un jugador se le corta la descarga de un paquete, el juego descarta todos los que estaban a medias, también los de
  AnimeAbilities. Se arregla volviendo a entrar. Para que no pase por culpa del nuestro, el plugin no lo manda hasta haber
  visto que está publicado.

## Cómo se rehace

`tools/paquete/` lo fabrica todo: `textos.py` (las frases), `voces.ps1` (las voces de Windows), `sonidos.py`, `imagenes.py` y
`figura.py`; `lista.py` escribe las listas de los dos paquetes. `GEYSER_JAR=<Geyser-Standalone.jar> ./build.sh` deja el zip en
`build/paquete/`; para publicarlo, se copia a `paquete/` y se sube.
