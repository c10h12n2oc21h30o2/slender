# LA NOCHE ENTERA: casas y objetos (proyecto B)

Fecha: 2026-10-05 · Versión objetivo: Slender **1.10.0** · Base: rama `noche-entera` (1.9.0)

## 1. Objetivo

Dar a los jugadores de LA NOCHE ENTERA herramientas para ayudarse, que crezcan a lo largo de la noche, sin que la
noche se vuelva fácil:

- cada jugador es de una casa de Hogwarts, con un objeto propio (kit) y una ventaja siempre activa (pasiva);
- se encuentran objetos en baúles durante las fases y se eligen recompensas al ganar una fase;
- los objetos y las pasivas suben de nivel: se crece sin llenar el inventario;
- Slender sube con el poder del grupo y aprende a contrarrestar cada objeto.

**Éxito:** en una noche de 2–3 jugadores cada uno usa su kit en casi todas las fases, abre algún baúl, elige una
carta por fase ganada y nota que su casa juega distinto a las demás; con todo mejorado, la noche sigue siendo
difícil.

**Solo en LA NOCHE ENTERA.** Las partidas sueltas (coop y asim) no cambian.

## 2. Decisiones del usuario (resumen)

| Tema | Decisión |
|---|---|
| Clases | Las 4 casas: Gryffindor, Ravenclaw, Hufflepuff, Slytherin |
| Qué da la casa | Kit (objeto de la casa, 1 carga por fase) y pasiva |
| Kit de Slytherin | Polvo peruano de oscuridad instantánea |
| Objetos raros | Capa de invisibilidad y Poción multijugos (de un solo uso) |
| Baúles | Se encuentran en la fase; los objetos se guardan entre fases (máx. 2) |
| Al ganar una fase | Carta personal (1 de 3) y voto de grupo (1 de 2), las dos cada fase |
| Slender | Sube con el poder del grupo y tiene contras a cada objeto |
| Casa | La reparte el Sombrero al azar, sin repetir mientras queden libres; fija toda la noche |
| Enfoque | Objetos con niveles como datos (fichas + config), lógica pura con tests y efectos aparte |

## 3. Glosario

- **Kit:** el objeto de tu casa. Tiene nivel (1–3) y cargas por fase.
- **Pasiva:** ventaja de tu casa, siempre activa. Tiene nivel (1–2).
- **Encontrado:** objeto de un solo uso que llevas guardado (de un baúl o de una carta). Como mucho 2.
- **Raro:** Capa de invisibilidad o Poción multijugos; siempre son encontrados.
- **Carga:** un uso del kit. Se recarga al empezar cada fase.
- **Poder extra del grupo:** niveles de objeto y pasiva por encima de los de partida, sumados entre los que juegan
  la fase.

## 4. Casas

### 4.1 Reparto (el Sombrero Seleccionador)

- En la sala hay un atril con el Sombrero (un `ItemDisplay` de un casco de cuero marrón sobre un `lectern`).
- La primera vez que un miembro está en la sala de una noche sin casa, el Sombrero se la asigna:
  - al azar entre las casas que nadie de la noche tiene;
  - si ya están las 4, al azar entre las menos repetidas;
  - título grande con el nombre de la casa en su color y un sonido; mensaje `objeto-casa`.
- La casa queda fija toda la noche. Las noches guardadas con la 1.9 reciben casas así al volver a la sala.
- Clic en el atril: te dice tu casa, niveles y objetos guardados (`objeto-ficha`).

### 4.2 Kits y pasivas

Niveles entre barras: objeto 1 / 2 / 3, pasiva 1 / 2.

| Casa | Color | Kit | Pasiva |
|---|---|---|---|
| Gryffindor | rojo | **Varita · Lumos Máxima** | **Valor:** la estática sube un 15 % / 25 % más despacio |
| Ravenclaw | azul | **Mapa del Merodeador** | **Ingenio:** chispas en las páginas a ≤ 12 / 20 bloques, solo para ti |
| Hufflepuff | amarillo | **Chocolate** | **Lealtad:** el ritual del caldero dura 6 / 4 s; el revivido vuelve con 65 % / 80 % de pila |
| Slytherin | verde | **Polvo peruano de oscuridad instantánea** | **Astucia:** el umbral de "oír correr" sube 2 / 4 s |

## 5. Objetos

Todos se usan con clic derecho con el objeto en la mano. Un objeto que no puede usarse (fuera de alcance, contra
de Slender) avisa y **no gasta** la carga, salvo donde se diga.

### 5.1 Varita · Lumos Máxima (kit de Gryffindor)

- Hace falta que el cuerpo de Slender esté a ≤ 12 / 16 / 20 bloques, con línea de visión y dentro de tu campo de
  visión (como la estática).
- Efecto: fogonazo de luz (partículas `FLASH` y `END_ROD`, sonido), Slender desaparece y no vuelve a aparecer en
  5 s (nivel 3: 15 s). Tu estática baja un 30 %.
- **Contra:** tras echarlo, Slender no se puede volver a echar en 30 s, aunque lo intente otro (`objeto-lumos-resiste`).

### 5.2 Mapa del Merodeador (kit de Ravenclaw)

- Durante 20 / 30 / 40 s, en la barra de acción: flecha y distancia a la página sin coger más cercana
  ("Página: 34 m ↗"). En nivel 3 también la de Slender ("Slender: 50 m ←") si está en el mapa.
- **Contra:** mientras está abierto, tu estática sube un 25 % más rápido.

### 5.3 Chocolate (kit de Hufflepuff)

- Tu estática y la de los vivos a ≤ 5 / 7 / 9 bloques baja un 40 % / 60 % / 100 %.
- Sin contra.

### 5.4 Polvo peruano de oscuridad instantánea (kit de Slytherin)

- Nube en tu posición de radio 4 / 5 / 6 bloques durante 8 / 10 / 12 s (partículas `SQUID_INK` y `LARGE_SMOKE`).
- Los vivos dentro de la nube no pueden ser objetivo de Slender ni ser atrapados por él.
- **Contras:**
  - una nube a < 10 bloques de otra creada en los últimos 30 s se deshace al momento (`objeto-polvo-disperso`; no gasta);
  - si el cuerpo de Slender está a ≤ 4 bloques al usarlo, la nube sale pero no te protege a ti (sí gasta).

### 5.5 Capa de invisibilidad (rara)

- 20 s: invisible (efecto `INVISIBILITY` sin partículas), no puedes ser objetivo de Slender ni ser atrapado.
- **Contra:** se rompe si corres a ≤ 8 bloques del cuerpo de Slender (`objeto-capa-rota`).

### 5.6 Poción multijugos (rara)

- 15 s: te haces invisible y te sigue un `Mannequin` con la skin de Slender (los demás te ven como Slender); Slender
  no te elige como objetivo ni te atrapa.
- **Contras:**
  - se acaba si te acercas a ≤ 10 bloques del cuerpo de Slender;
  - al acabarse (por tiempo o por la contra), eres su siguiente objetivo ("te ha olido").

### 5.7 Objetos encontrados de otras casas

Un objeto de otra casa encontrado es de nivel 2 y de un solo uso, con sus contras.

## 6. Inventario

| Hueco | Qué |
|---|---|
| 0 | Linterna (como ahora) |
| 1 | Kit (con su nivel y las cargas como cantidad; si no quedan cargas, un tinte gris "sin cargas") |
| 2 y 3 | Encontrados |
| 7 (solo en la sala) | "Recompensa" para reabrir el menú si queda algo por elegir |

- Los objetos llevan en el PDC `slender:objeto` (tipo), `slender:nivel` y `slender:origen` (`kit` o `encontrado`).
- No se pueden tirar, mover a otros inventarios ni cambiar de mano (como la linterna).
- Muertos, perdidos (espectadores) y escapados no pueden usar objetos ni abrir baúles. Se conservan.
- Las cabezas que se cogen van a cualquier hueco libre (4–8).

## 7. Cómo se consiguen y se mejoran

### 7.1 Cargas del kit

- 1 carga al empezar cada fase. Con el voto de grupo "+1 carga de kits", 2 en esa fase.

### 7.2 Baúles

- Al empezar cada fase se colocan 3 baúles (4 con el voto "un baúl más") en celdas de suelo libres (aire en pies y
  cabeza, sólido debajo) a ≥ 20 bloques de los spawns y a ≥ 15 entre ellos; se apuntan en el diario de obras
  (`BlockRestore`) y se quitan al acabar.
- Clic derecho de un vivo de la fase:
  - si ya lleva 2 encontrados: `objeto-lleno` y el baúl sigue ahí;
  - si no: el baúl se abre (sonido y partículas), da un objeto y desaparece.
- Botín: 10 % un raro (Capa o Poción al 50 %); si no, un objeto de otra casa al azar, nivel 2.

### 7.3 Al ganar una fase (en la sala)

Solo tras `NEXT_PHASE`. Al llegar a la sala se abre el menú de recompensa (27 huecos):

- **Fila de arriba: tu carta, 1 de 3.** Se sacan de este orden, saltando las que no valgan:
  1. **Mejorar objeto:** +1 nivel del kit (si < 3).
  2. **Mejorar pasiva:** +1 nivel de la pasiva (si < 2).
  3. **Objeto raro:** Capa o Poción al azar (si tienes hueco de encontrado).
  4. **Objeto de otra casa:** nivel 2, casa al azar distinta de la tuya (si tienes hueco).
  5. **Ranas de chocolate:** +1 carga del kit en la fase siguiente (siempre vale; relleno).
- **Fila de abajo: voto de grupo, 1 de 2.** Dos opciones al azar entre:
  - **Un baúl más** en la fase siguiente;
  - **Slender más lento:** −0,5 de agresividad en la fase siguiente;
  - **+1 carga de kits** para todos en la fase siguiente;
  - **Chispas para todos:** las de Ravenclaw nivel 1 para todos en la fase siguiente.
- Una vez elegida, la carta no se cambia; el voto tampoco.
- Al empezar la fase: la carta pendiente de cada uno se elige al azar; el voto lo gana la opción con más votos
  (empate o nadie votó: al azar). Mensaje `objeto-voto` con el resultado.
- Votan los miembros presentes en la sala; los que llegan tarde también, mientras no empiece la fase.

## 8. Slender

### 8.1 Sube con el poder del grupo

- `extra = Σ (nivel_objeto − 1) + (nivel_pasiva − 1)` de los jugadores de la fase (vivos y perdidos).
- `escalones = ⌊extra / 4⌋`.
- Agresividad de la fase `+ 0,25 · escalones`; estática de todos `× (1 + 0,02 · escalones)`.
- Ejemplo: 3 jugadores con todo al máximo → `extra = 9` → 2 escalones → +0,5 de agresividad y estática ×1,04.
- Los objetos encontrados y raros no cuentan.

### 8.2 Contras

Están en cada objeto (§5). Resumen: Lumos 30 s de resistencia compartida; Mapa +25 % de estática; Polvo no repite
sitio en 30 s y no salva si Slender ya está encima; Capa se rompe al correr cerca; Poción se acaba cerca de Slender
y te marca como objetivo.

## 9. Guardado

En el `NightState`, por miembro, como listas (las claves del `NightCodec` no llevan puntos):

- `casas`: `uuid;CASA`;
- `niveles`: `uuid;nivel_objeto;nivel_pasiva;cargas_extra` (cargas de más del kit para la fase siguiente, de
  "Ranas de chocolate");
- `encontrados`: `uuid;TIPO:nivel` (una línea por objeto);
- `cartas`: `uuid;CARTA,CARTA,CARTA` (las 3 ofrecidas si aún no ha elegido);
- de la noche: `voto-opciones` (lista) y `voto-ganador` (bono para la fase siguiente, o vacío).

Las cargas del kit no se guardan (se recargan al empezar cada fase). Los votos emitidos no se guardan: si el servidor
se reinicia en la sala, se vuelve a votar con las mismas opciones.

Una fase anulada recarga lo guardado (como en la 1.9): lo gastado o encontrado en ella no cuenta.

## 10. Textos

En `config.yml`, `messages:`, claves `objeto-*` en español: nombres de casas y objetos, título del Sombrero, fichas,
avisos de uso y de contras, menú de recompensa y resultado del voto.

## 11. Arquitectura

### 11.1 Lógica pura, con tests (paquete `dev.two.slender.night.items`)

| Clase | Qué hace |
|---|---|
| `House` | Las 4 casas: color, kit y pasiva |
| `ItemType` | Los 6 objetos: casa (o raro) y si es kit |
| `ItemSettings` | Los números de `noche.objetos` y `noche.poder`, con valores por defecto |
| `Loadout` | Lo de un jugador: casa, niveles, encontrados (≤ 2), cargas y carta pendiente |
| `SortingHat` | Reparte casas: libres al azar, luego las menos repetidas |
| `ChestLoot` | Botín de un baúl |
| `RewardCards` | Las 3 cartas de un jugador y aplicar la elegida |
| `GroupVote` | Opciones, votos y ganador (empate al azar) |
| `GroupPower` | Escalones de poder extra → agresividad y factor de estática |
| `ItemCounters` | Temporizadores de las contras: resistencia de Lumos, nubes recientes |

### 11.2 Con Bukkit

| Clase | Qué hace |
|---|---|
| `NightItems` | `ItemStack` de kit y encontrados (PDC), leer el tipo y nivel de uno |
| `ItemEffects` | Ejecuta cada objeto en la fase (los efectos de §5) y sus contras |
| `RewardMenu` | Menú de recompensa y voto (`MenuHolder.Type.REWARD`) |
| `Sala` | Añade el atril del Sombrero (bloque `lectern`) |

### 11.3 Cambios en lo que ya existe

- **`PhaseHooks`:** `boolean targetable(UUID)` (por defecto true) y `double staticRate(UUID)` (por defecto 1.0).
  `Game` deja fuera del `Director` (objetivo y atrapar) a quien no sea objetivo, y multiplica la subida de estática
  de cada jugador por su factor.
- **`Director`:** `banish(long untilTick)`: quita el cuerpo y no vuelve a aparecer hasta ese tick.
- **`NightPowers`:** umbral de "oír correr" por jugador (pasiva de Slytherin).
- **`Ritual`:** la duración se pasa al empezar (pasiva de Hufflepuff); la pila del revivido también.
- **`NightPhase`:** baúles, kit y encontrados en la barra al empezar, uso de objetos, chispas de Ravenclaw,
  poder del grupo en `aggression` y `staticFactor`.
- **`NightManager`:** Sombrero al entrar en la sala, menú de recompensa tras `NEXT_PHASE`, voto y cartas
  pendientes al empezar la fase, guardado.
- **`NightState` / `NightCodec`:** los campos de §9.
- **`NightManager`:** si el atril del Sombrero no está (sala construida con la 1.9), lo pone al activar la noche.
- **`GameListener`:** clic derecho con un objeto de la noche → `ItemEffects`; no tirar ni mover objetos de la noche.
- **Admin:** `/slender noche dar <jugador> <objeto> [nivel]` (pone un encontrado, para probar) y `estado` muestra
  casas y niveles.

### 11.4 Config (`noche.objetos` y `noche.poder`, con estos valores por defecto)

```yaml
noche:
  objetos:
    baules: 3
    baul-raro: 0.10
    lumos: {alcance: [12, 16, 20], ausencia: [5, 5, 15], estatica: 0.30, resistencia: 30}
    mapa: {segundos: [20, 30, 40], estatica: 1.25}
    chocolate: {baja: [0.40, 0.60, 1.00], radio: [5, 7, 9]}
    polvo: {radio: [4, 5, 6], segundos: [8, 10, 12], separacion: 10, recuerdo: 30, encima: 4}
    capa: {segundos: 20, rompe: 8}
    pocion: {segundos: 15, acaba: 10}
    pasivas:
      valor: [0.15, 0.25]
      ingenio: [12, 20]
      lealtad-ritual: [6, 4]
      lealtad-pila: [65, 80]
      astucia: [2, 4]
  poder:
    niveles-por-escalon: 4
    agresividad: 0.25
    estatica: 0.02
```

## 12. Errores y casos límite

- Quien se une a mitad de noche recibe casa al entrar en la sala y empieza en nivel 1.
- Más de 4 miembros: el Sombrero reparte las casas menos repetidas.
- Kit sin cargas: avisa (`objeto-sin-cargas`).
- Usar un objeto sin fase en marcha, muerto, perdido o escapado: no pasa nada.
- Capa o Poción activas al acabar la fase: se quitan los efectos y el `Mannequin` en `onCleanup`.
- Baúl en un sitio raro: solo celdas libres; si no hay sitio, se pone uno menos (sin error).
- Caída del servidor con baúles puestos: el diario de obras los quita al arrancar (1.9).
- Fase anulada: se recarga lo guardado (cargas, encontrados y cartas de antes de la fase).
- Carta pendiente al empezar la fase: se elige al azar. Si el servidor se reinicia en la sala, la carta pendiente
  sigue guardada.
- Lumos sin Slender a tiro, Mapa sin páginas por coger: avisan y no gastan.

## 13. Pruebas

**Tests (Java), sin servidor:** `HouseTest`, `ItemSettingsTest` (defaults y config), `LoadoutTest` (límites de
niveles y encontrados, cargas), `SortingHatTest` (sin repetir, luego las menos usadas), `ChestLootTest`,
`RewardCardsTest` (orden, saltos y relleno), `GroupVoteTest` (empate al azar, sin votos), `GroupPowerTest` (el
ejemplo de §8.1), `ItemCountersTest` (resistencia de Lumos, nubes cercanas), `NightCodecTest` (ida y vuelta con lo
nuevo y noches de la 1.9 sin ello).

**Lista de comprobación en el servidor (en la entrega):**
- el Sombrero reparte 2–4 casas distintas y no cambian al salir y volver;
- cada kit y cada pasiva, en cada nivel (con `/slender noche dar`);
- cada contra;
- baúles: abrir, lleno, que desaparezcan y el sitio quede igual;
- menú de recompensa y voto, carta al azar si no eliges;
- noche de la 1.9 cargada en la 1.10;
- Bedrock: el Sombrero, la poción (muñeco de Slender) y las chispas.

## 14. Riesgos conocidos

- **Poción en Bedrock:** el `Mannequin` con skin es el mismo que usa Slender; si Geyser no lo dibujara, en Bedrock
  solo se ve al jugador invisible.
- **Invisibilidad:** el efecto oculta el cuerpo pero no lo que lleva en la mano; se acepta (se ve flotar la linterna).
- **Equilibrio:** todos los números son una primera estimación y van en `config.yml`.
