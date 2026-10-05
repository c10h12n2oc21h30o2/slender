# Casas y objetos: entrega (Slender 1.10.1)

## Qué hay

Para LA NOCHE ENTERA:

- **Casas:**
  - el Sombrero Seleccionador reparte las 4 casas al azar y sin repetir;
  - cada casa tiene un kit (1 carga por fase) y una pasiva.
- **Objetos de las casas:**
  - Varita (Lumos Máxima);
  - Mapa del Merodeador;
  - Chocolate;
  - Polvo peruano.
- **Objetos raros:** Capa de invisibilidad y Poción multijugos.
- **Baúles:** 3 por fase. Se pueden guardar hasta 2 objetos, que pasan de una fase a otra.
- **Al ganar una fase:**
  - cada uno elige una carta: mejoras de nivel (objeto hasta 3, pasiva hasta 2), un objeto raro, un objeto de otra casa o +1 carga;
  - el grupo vota una ventaja para la fase siguiente.
- **Slender:**
  - sube con el poder del grupo;
  - cada objeto tiene su contra.
- **Admin:**
  - `/slender noche dar` para probar objetos;
  - `/slender noche estado` muestra la casa y los niveles de cada uno.
- **Ajustes:** todo en `noche.objetos` y `noche.poder` del `config.yml`.

## Instalar

1. Cambia `Slender.jar` y reinicia el servidor. `/version Slender` debe decir **1.10.1**.
2. No hace falta reconstruir nada. El atril del Sombrero se pone solo en la sala.

## Arreglado en la revisión final

- Lumos Máxima fallaba siempre: la partícula del fogonazo pide un color en Paper 26.3.
- El poder del grupo ya sube también la estática, no solo la agresividad.
- Con un objeto en la mano, las puertas y trampillas se abren normal y no gastan el objeto.
- Con la Capa o la Poción activas, usar otra avisa y no se gasta. Antes la primera Poción dejaba un muñeco de Slender suelto.
- `/slender noche dar` a mitad de fase ya no guarda la noche entera, solo ese objeto.

## Pendientes menores

- Si la noche se libera justo después de pulsar en el menú, puede salir un error en la consola.
- Si Slender acaba de ser echado con Lumos, suplantar puede dejarlo quieto y a la vista unos segundos.
- Si alguien lleva los huecos 4 a 8 llenos de cabezas, las que sobran caen al suelo y ya no se pueden coger.
- Un baúl podría caer justo donde aparece el revivido (es muy raro).
- La carta de objeto raro o de otra casa no dice qué objeto has conseguido hasta la fase siguiente.
- El menú de recompensa no se cierra solo al empezar la fase.
- Durante los 10 s de la pantalla final, la Poción y el mapa se quedan congelados.
- `/slender noche dar`:
  - da el mismo aviso para cualquier fallo;
  - también funciona con alguien que esté en una partida normal.
- El atril no dice nada si aún no tienes casa.
- Una nube de polvo dura hasta 12 s después de que se vaya su dueño.

## 1.10.1: la corriente del lago (Terrenos)

- A más de 10 bloques de tierra (isla o islotes) aparecen niebla y un aviso, y una corriente te empuja de vuelta.
- Si sigues fuera 4 s, te alejas más de 6 bloques o caes por el borde, apareces en la orilla más cercana.
- Sirve igual en partidas normales y en la noche.

## Lista de comprobación en el servidor

- [ ] El Sombrero reparte 2–4 casas distintas y no cambian al salir y volver.
- [ ] Cada kit, en cada nivel (`/slender noche dar <tú> <objeto> <nivel>` lo pone como objeto guardado):
  - [ ] **Varita:** con Slender cerca y a la vista, se va. Lejos, avisa y no gasta. Dos veces en 30 s, "no le afecta".
  - [ ] **Mapa:** barra con la flecha y la distancia. En nivel 3 también se ve a Slender. La estática sube más con el mapa abierto.
  - [ ] **Chocolate:** baja la estática tuya y la de los de al lado.
  - [ ] **Polvo:**
    - dentro de la nube, Slender no te persigue;
    - otra nube cerca en 30 s se deshace sin gastar;
    - con Slender encima, no te salva.
- [ ] Cada pasiva:
  - [ ] Gryffindor: menos estática.
  - [ ] Ravenclaw: chispas en las páginas cercanas.
  - [ ] Hufflepuff: ritual de 6 s / 4 s y más pila al revivir.
  - [ ] Slytherin: corres más rato antes de que te oiga.
- [ ] **Capa:** invisible 20 s. Se rompe si corres a menos de 8 bloques de Slender.
- [ ] **Poción:**
  - los demás te ven como Slender;
  - se acaba cerca del Slender de verdad, y después va a por ti.
- [ ] **Baúles:**
  - [ ] abrirlos;
  - [ ] con 2 objetos guardados, avisa y el baúl se queda;
  - [ ] al acabar la fase desaparecen y el sitio queda igual.
- [ ] **Menú de recompensa:**
  - [ ] al ganar una fase se abre solo;
  - [ ] la estrella del hueco 7 lo reabre;
  - [ ] el voto lo gana la opción con más votos;
  - [ ] si no eliges, al empezar la fase te toca una carta al azar.
- [ ] Revivir en el caldero: el kit y los objetos siguen en sus huecos, y no se duplican.
- [ ] Al acabar o anular una fase no queda nada activo: invisibilidad, muñeco de la poción, nube ni barra del mapa.
- [ ] Una noche guardada con la 1.9 carga en la 1.10 y el Sombrero reparte casas.
- [ ] Terrenos: nadar lago adentro → niebla, aviso y empujón; insistir → apareces en la orilla más cercana.
- [ ] **Bedrock:** el sombrero, el muñeco de la poción y las chispas.
