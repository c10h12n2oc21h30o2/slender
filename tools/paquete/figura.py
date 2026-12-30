"""La figura de los móviles: esqueleto, animación y textura en packs/bedrock, sacados de las piezas de Java, para que mida lo
mismo. Uso: figura.py figura.json (lo escribe Figura.java). Lo comprueba PhoneFigureTest.

En los archivos de Bedrock la cara mira a −Z y su derecha es −X, en dieciseisavos de bloque; un giro (a, b, c) es
Rz(−c)·Ry(b)·Rx(−a), y el de la animación se suma, número a número, al del hueso."""
import json, sys
from pathlib import Path
import numpy as np
from PIL import Image

RAIZ = Path(__file__).resolve().parents[2]
PAQUETE = RAIZ / "packs/bedrock"
ESPEJO = np.diag([1.0, 1.0, -1.0])
PX = 16
CODOS = 6
AGACHA, ALARGA, AMBAS = "variable.agacha", "variable.alarga", "variable.ambas"


def matriz(q):
    x, y, z, w = q
    return np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
                     [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                     [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])


def giro(m, cerca=None):
    """Los tres números del archivo para esa matriz; de sus dos maneras de decirla, la más parecida a `cerca`."""
    y = np.arcsin(np.clip(-m[2, 0], -1, 1))
    x, z = np.arctan2(m[2, 1], m[2, 2]), np.arctan2(m[1, 0], m[0, 0])
    unos = np.degrees(np.array([[-x, y, -z], [-(x + np.pi), np.pi - y, -(z + np.pi)]]))
    if cerca is None:
        cerca = np.zeros(3)
    unos = [u - 360 * np.round((u - cerca) / 360) for u in unos]
    return min(unos, key=lambda u: np.abs(u - cerca).sum())


class Pieza:
    """Una caja de Java, dicha en los ejes del móvil: el centro de su base, cómo está girada y cuánto mide."""

    def __init__(self, p):
        r = matriz(p["giro"])
        en, mide = np.array(p["en"]), np.array(p["mide"])
        if p["de"] == "MASK":
            # una cabeza de jugador mide la mitad, cuelga de su punto y mira hacia atrás
            mide = mide / 2
            en = en - r @ [0, mide[1] / 2, 0]
            r = r @ np.diag([-1.0, 1.0, -1.0])
            self.centro = ESPEJO @ en * PX
            en = en - r @ [0, mide[1] / 2, 0]
        else:
            en = en + r @ [mide[0] / 2, 0, mide[2] / 2]
        self.de, self.base, self.gira, self.mide = p["de"], ESPEJO @ en * PX, ESPEJO @ r @ ESPEJO, mide * PX

    @property
    def punta(self):
        return self.base + self.gira[:, 1] * self.mide[1]


class Hueso:
    """marco(postura) → dónde está su pivote y cómo está girado."""

    def __init__(self, nombre, padre, marco, cajas=(), largo=None):
        self.nombre, self.padre, self.marco, self.cajas, self.largo = nombre, padre, marco, cajas, largo


def esqueleto():
    """P[postura][i]: las piezas en el orden de FigureShape: máscara, 14 por lado, 12 del tronco y 6 por tentáculo."""
    quieto = np.eye(3)
    pieza = lambda i: (lambda P: (P[i].base, P[i].gira))
    cuello = 29
    raiz = Hueso("raiz", None, lambda P: (np.zeros(3), quieto))
    alto = Hueso("alto", raiz, lambda P: (np.array([0, P[cuello + 2].base[1] - REPOSO[cuello + 2].base[1], 0]), quieto),
                 (cuello + 2, cuello + 3, cuello + 4))
    cabeza = Hueso("cabeza", alto, lambda P: (P[0].centro, P[0].gira))
    out = [raiz, Hueso("cadera", raiz, pieza(cuello), (cuello,), cuello), Hueso("torso", raiz, pieza(cuello + 1), (cuello + 1,), cuello + 1),
           Hueso("jirones", raiz, lambda P: (P[cuello + 8].base, quieto), tuple(range(cuello + 5, cuello + 12))),
           alto, cabeza, Hueso("mascara", cabeza, lambda P: (P[0].centro, P[0].gira), (0,))]
    for primera, lado in ((1, "derecha"), (15, "izquierda")):
        def mano(P, i=primera + 5):
            # el marco de la mano es su palma y hacia donde se abren los dedos: así van siempre igual
            largo = P[i].gira[:, 1]
            abre = P[i + 7].base - P[i + 1].base
            abre = abre - largo * (abre @ largo)
            fondo = -abre / np.linalg.norm(abre)
            return P[i].punta, np.stack([np.cross(largo, fondo), largo, fondo], 1)
        out += [Hueso("brazo_" + lado, alto, pieza(primera + 3), (primera + 3,), primera + 3),
                Hueso("antebrazo_" + lado, alto, pieza(primera + 4), (primera + 4,), primera + 4),
                Hueso("mano_" + lado, alto, mano, tuple(range(primera + 5, primera + 14))),
                Hueso("muslo_" + lado, raiz, pieza(primera), (primera,), primera),
                Hueso("espinilla_" + lado, raiz, pieza(primera + 1), (primera + 1,), primera + 1),
                Hueso("pie_" + lado, raiz, pieza(primera + 2), (primera + 2,))]
    for t in range(8):
        padre = alto
        for j in range(CODOS):
            i = 41 + t * CODOS + j
            padre = Hueso(f"tentaculo_{t + 1}" + (f"_{j + 1}" if j else ""), padre, pieza(i), (i,))
            out.append(padre)
    return out


def relativo(h, P):
    p, r = h.marco(P)
    if h.padre is None:
        return p, r
    pp, rr = h.padre.marco(P)
    return rr.T @ (p - pp), rr.T @ r


def redondo(v, n=3):
    return [float(round(x, n)) + 0.0 for x in v]


# --- la textura: un mosaico por material, estirado en cada cara como hace Java con los bloques -----------------------------
MOSAICO = {"CLOTH": (0, 16), "COAL": (16, 16), "BONE": (32, 16), "TENTACLE": (48, 16)}
COLOR = {"CLOTH": (22, 21, 26), "COAL": (15, 15, 17), "BONE": (216, 210, 192), "TENTACLE": (17, 16, 21)}
# la cara y las manos se pintan sin luces ni sombras: aquí va, por color, lo que queda de ellas de noche en Java
PALIDEZ = np.array([0.49, 0.457, 0.53])


def textura():
    azar = np.random.default_rng(13)
    piel = np.asarray(Image.open(RAIZ / "docs/el-hueco.png").convert("RGBA")).astype(float)
    out = np.zeros((32, 64, 4))
    out[:16] = piel[:16]
    out[:16, :, :3] *= PALIDEZ
    for de, (x, y) in MOSAICO.items():
        base = np.array(COLOR[de], float) * (PALIDEZ if de == "BONE" else 1.0)
        grano = azar.normal(0, .10 if de == "BONE" else .13, (16, 16)) + azar.normal(0, .08, (1, 16))
        out[y:y + 16, x:x + 16, :3] = base * np.clip(1 + grano, .4, 1.7)[..., None]
        out[y:y + 16, x:x + 16, 3] = 255
    out[..., :3][out[..., 3] == 0] = 0
    ruta = PAQUETE / "textures/entity/slender/hueco.png"
    ruta.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.clip(out, 0, 255).round().astype(np.uint8), "RGBA").save(ruta, optimize=True)


def caras(de, gorro=False):
    m = .05
    if de != "MASK":
        x, y = MOSAICO[de]
        return {c: {"uv": [x + m, y + m], "uv_size": [16 - 2 * m] * 2} for c in ("north", "south", "east", "west", "up", "down")}
    x = 32 if gorro else 0
    en = {"north": (8, 8), "south": (24, 8), "east": (0, 8), "west": (16, 8), "up": (8, 0), "down": (16, 0)}
    return {c: {"uv": [x + u + m, v + m], "uv_size": [8 - 2 * m] * 2} for c, (u, v) in en.items()}


def cajas(h, pivote):
    """Las cajas de un hueso, en su sitio de reposo."""
    p, r = h.marco(REPOSO)
    out = []
    for i in h.cajas:
        c = REPOSO[i]
        en, gira = pivote + r.T @ (c.base - p), r.T @ c.gira
        caja = {"origin": redondo(en - [c.mide[0] / 2, 0, c.mide[2] / 2], 4), "size": redondo(c.mide, 4)}
        if np.abs(gira - np.eye(3)).max() > 1e-4:
            caja |= {"pivot": redondo(en, 4), "rotation": redondo(giro(gira))}
        out.append(caja | {"uv": caras(c.de)})
        if c.de == "MASK":
            out.append(caja | {"inflate": round(c.mide[0] / 32, 3), "uv": caras(c.de, True)})
    return out


# --- la animación: de las posturas de Java, una cuenta por canal ------------------------------------------------------------
def suma(pesos, n=3):
    """pesos: [(número, por qué se multiplica)…] → el texto en Molang, sin lo que no se nota."""
    texto = ""
    for k, por in pesos:
        k = round(float(k), n)
        if abs(k) >= 2 * 10 ** -n:
            texto += (" - " if k < 0 else " + ") + f"{abs(k):g}" + (f" * {por}" if por else "")
    return (texto[3:] if texto.startswith(" + ") else "-" + texto[3:]) if texto else "0.0"


def al_agacharse(h):
    """Los que solo se mueven al agacharse, de una postura a la otra en línea recta."""
    (p0, r0), (p1, r1) = relativo(h, REPOSO), relativo(h, POSTURAS["agachado"])
    g0 = giro(r0)
    canales = {}
    for canal, d in (("position", p1 - p0), ("rotation", giro(r1, g0) - g0)):
        c = [suma([(x, AGACHA)]) for x in d]
        if any(x != "0.0" for x in c):
            canales[canal] = c
    return canales


def recta(que):
    """En Java, cada articulación va en línea recta de una postura a otra: que(postura) = a + s·b + r·c + s·r·d."""
    a, b, c, d = (que(POSTURAS[k]) for k in ("de_pie", "agachado", "agarra", "agarra_agachado"))
    return np.stack([a, b - a, c - a, d - b - c + a], 1)


def linea(pesos):
    return suma(zip(pesos, ("", AGACHA, ALARGA, AMBAS)))


def miembros():
    """Los guiones y los canales de brazos y piernas, los de un lado el espejo de los del otro. Una caja va de una articulación
    a la siguiente sin girar sobre sí misma: con la dirección (x, y, z), Rz(atan2(−x, y))·Rx(asen z)."""
    alto = lambda P: np.array([0, P[31].base[1] - REPOSO[31].base[1], 0])
    suelo = lambda P: np.zeros(3)
    guion, mueve = [], {}
    for nombre, letra, i, baja in (("muslo", "p", 1, suelo), ("espinilla", "e", 2, suelo), ("brazo", "b", 4, alto),
                                   ("antebrazo", "a", 5, alto), ("mano", "m", 6, alto)):
        guion += [f"variable.{letra}{eje} = {linea(c)};" for eje, c in zip("xyz", recta(lambda P: P[i].punta - P[i].base))]
        x, y, z, largo = (f"variable.{letra}{c}" for c in "xyzl")
        guion.append(f"{largo} = math.sqrt({x} * {x} + {y} * {y} + {z} * {z});")
        if nombre == "mano":
            # y hacia donde se abren los dedos, que cambia al alargarla: de delante atrás, o de arriba abajo
            guion += [f"{c} = {c} / {largo};" for c in (x, y, z)]
            guion += ["variable.fz = variable.alarga - 1.0;", "variable.fm = variable.my * variable.alarga + variable.mz * variable.fz;",
                      "variable.gx = variable.mz * variable.alarga - variable.my * variable.fz;", "variable.gy = variable.mx * variable.fz;",
                      "variable.gz = -variable.mx * variable.alarga;",
                      "variable.gl = math.sqrt(variable.gx * variable.gx + variable.gy * variable.gy + variable.gz * variable.gz);"]
            gira = ["math.atan2(variable.mz * variable.gl, variable.mz * variable.fm - variable.fz)",
                    "math.asin(variable.gz / variable.gl)", "math.atan2(variable.gy, variable.gx)"]
            sitio = recta(lambda P: P[i].punta - baja(P))
        else:
            gira = [f"math.asin({z} / {largo})", None, f"math.atan2(-{x}, {y})"]
            sitio = recta(lambda P: P[i].base - baja(P))
            mueve[nombre + "_{}_largo"] = {"scale": [1.0, f"{largo} / {REPOSO[i].mide[1]:.4f}", 1.0]}
        mueve[nombre + "_{}"] = {"position": sitio, "rotation": gira}
    return guion, mueve


def en_su_lado(exacto, hueso, izquierda):
    """Lo mismo, contado desde el reposo del hueso, y en el otro lado, en el espejo."""
    sitio = exacto["position"] * [[-1 if izquierda else 1], [1], [1]]
    out = {"position": [linea([0, *c[1:]]) for c in sitio]}
    giros = []
    # los tres giros van en contra, y en el espejo, los dos últimos a favor
    for texto, reposo, contra in zip(exacto["rotation"], hueso["rotation"], (True, not izquierda, not izquierda)):
        giros.append("0.0" if texto is None else suma([(-1 if contra else 1, texto), (-reposo, "")]).replace("1 * math", "math"))
    out["rotation"] = giros
    return {k: v for k, v in out.items() if any(c != "0.0" for c in v)}


# Lo que el móvil hace en cada fotograma: deshace los números de PhonePose y se acerca a esa postura en los ticks que diga
LEE = ["variable.antes = variable.listo;", "variable.listo = query.mark_variant > 0.0 ? 1.0 : 0.0;",
       "variable.ticks = math.mod(math.floor(query.variant / 100.0), 100.0);",
       "variable.paso = (variable.antes < 0.5 || variable.ticks < 0.5) ? 1.0 : math.min(1.0, query.delta_time * 60.0 / variable.ticks);"]
LEE += [f"variable.{v} = variable.{v} + ({c} - variable.{v}) * variable.paso;" for v, c in (
    ("ladea", "math.floor(query.mark_variant / 10000.0) - 50.0"), ("alarga", "math.mod(math.floor(query.mark_variant / 100.0), 100.0) / 99.0"),
    ("agacha", "math.mod(query.mark_variant, 100.0) / 99.0"), ("abre", "math.floor(query.variant / 10000.0) / 50.0"))]
LEE += ["variable.ambas = variable.agacha * variable.alarga;", "variable.mece = 4.5 * math.min(1.0, variable.abre);"]


def geometria(nombre, huesos):
    return {"description": {"identifier": nombre, "texture_width": 64, "texture_height": 32, "visible_bounds_width": 7,
                            "visible_bounds_height": 6, "visible_bounds_offset": [0, 2, 0]}, "bones": huesos}


def main():
    oscuros, palidos, mueve = [], [], {}
    pivotes = {}
    guion, mueven = miembros()
    for h in esqueleto():
        p, r = relativo(h, REPOSO)
        pivotes[h.nombre] = pivote = (pivotes[h.padre.nombre] if h.padre else 0) + p
        hueso = {"name": h.nombre} | ({"parent": h.padre.nombre} if h.padre else {}) | {"pivot": redondo(pivote, 4)}
        if np.abs(r - np.eye(3)).max() > 1e-4:
            hueso["rotation"] = redondo(giro(r))
        lista = cajas(h, pivote)
        palida = bool(h.cajas) and REPOSO[h.cajas[-1]].de in ("BONE", "MASK")
        parte, _, lado = h.nombre.partition("_")
        exacto = mueven.get(parte + "_{}")
        canales = en_su_lado(exacto, hueso, lado == "izquierda") if exacto else al_agacharse(h)
        if canales:
            mueve[h.nombre] = canales
        estira = None
        if h.largo is not None:
            crece = POSTURAS["agachado"][h.largo].mide[1] / REPOSO[h.largo].mide[1] - 1
            estira = mueven[parte + "_{}_largo"] if exacto else {"scale": [1.0, suma([(1, ""), (crece, AGACHA)], 4), 1.0]} if abs(crece) > .01 else None
        oscuros.append(hueso if palida or estira or not lista else hueso | {"cubes": lista})
        if palida or h.nombre in ("raiz", "alto", "cabeza"):
            palidos.append(hueso | ({"cubes": lista} if palida else {}))
        if estira:
            # en un hueso aparte: el que gira no puede estirarse
            oscuros.append({"name": h.nombre + "_largo", "parent": h.nombre, "pivot": hueso["pivot"], "cubes": lista})
            mueve[h.nombre + "_largo"] = estira
    # hacia donde mire el soporte, gire como gire el móvil el cuerpo; y sin pintarse hasta que llega la primera postura
    mueve["raiz"] = {"rotation": [0.0, "query.target_y_rotation", 0.0], "scale": ["variable.listo"] * 3}
    mueve["mascara"] = {"rotation": [0.0, 0.0, "-variable.ladea"]}
    for t in range(8):
        for j in range(CODOS):
            nombre = f"tentaculo_{t + 1}" + (f"_{j + 1}" if j else "")
            fase, vel = 97 * t - 38 * j, 88 + 9 * (t * 3 % 8)
            mueve[nombre] = {"rotation": [f"variable.mece * math.sin(query.life_time * {vel} + {fase % 360})", 0.0,
                                          f"variable.mece * math.sin(query.life_time * {round(vel * .77)} + {(fase * 2 + 60) % 360})"]}
        mueve[f"tentaculo_{t + 1}"]["scale"] = ["math.max(0.06, variable.abre)"] * 3
    # los que en la oscura se han quedado sin nada que pintar ni que llevar
    lleva = {h.get("parent") for h in oscuros}
    oscuros = [h for h in oscuros if "cubes" in h or h["name"] in lleva]
    escribe("models/entity/hueco.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [
        geometria("geometry.slender.hueco", oscuros), geometria("geometry.slender.hueco_palido", palidos)]})
    escribe("animations/hueco.animation.json", {"format_version": "1.8.0", "animations": {
        "animation.slender.hueco.postura": {"loop": True, "bones": mueve}}})
    escribe("entity/hueco.entity.json", {"format_version": "1.10.0", "minecraft:client_entity": {"description": {
        "identifier": "slender:hueco", "materials": {"default": "entity_alphatest"}, "textures": {"default": "textures/entity/slender/hueco"},
        "geometry": {"default": "geometry.slender.hueco", "palido": "geometry.slender.hueco_palido"},
        "animations": {"postura": "animation.slender.hueco.postura"},
        "scripts": {"initialize": [f"variable.{v} = 0.0;" for v in ("listo", "ladea", "alarga", "agacha", "abre")],
                    "pre_animation": LEE + guion, "animate": ["postura"]},
        "render_controllers": ["controller.render.slender.hueco", "controller.render.slender.hueco_palido"]}}})
    textura()
    print(f"{len(oscuros)} huesos oscuros y {len(palidos)} pálidos, {sum(len(h.get('cubes', [])) for h in oscuros + palidos)} cajas")


def escribe(ruta, que):
    ruta = PAQUETE / ruta
    ruta.parent.mkdir(parents=True, exist_ok=True)
    texto = json.dumps(que, ensure_ascii=False, indent=1)
    # cada caja y cada cuenta, en una línea
    import re
    texto = re.sub(r"\[\s+([^\[\]{}]*?)\s+\]", lambda m: "[" + re.sub(r"\s*\n\s*", " ", m[1]) + "]", texto)
    texto = re.sub(r"\{\s+(\"uv\": \[[^{}]*?)\s+\}", lambda m: "{" + re.sub(r"\s*\n\s*", " ", m[1]) + "}", texto)
    ruta.write_text(texto + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    POSTURAS = {k: [Pieza(p) for p in v] for k, v in json.loads(Path(sys.argv[1]).read_text(encoding="utf-8")).items()}
    REPOSO = POSTURAS["de_pie"]
    main()
