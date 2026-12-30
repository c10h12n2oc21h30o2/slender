"""La nieve de tele: cuatro fuerzas con cuatro fotogramas cada una, la silueta escondida en el ruido, los saltos de imagen y
la cara del final. Uso: imagenes.py figura.json

Los fotogramas de una misma fuerza tienen la misma luz media (cambiar entre ellos no da destellos) y el grano es fino: lo que
piden las normas para no hacer daño a quien tenga epilepsia fotosensible."""
import json
import sys
import zlib
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw
from scipy.ndimage import gaussian_filter
from scipy.spatial import ConvexHull
from scipy.spatial.transform import Rotation

RAIZ = Path(__file__).resolve().parents[2]
DESTINO = RAIZ / "packs/java/assets/slender/textures/nieve"
ANCHO, ALTO = 480, 270
Y, X = np.mgrid[0:ALTO, 0:ANCHO]
BORDE = np.maximum(np.abs(X / (ANCHO - 1) * 2 - 1), np.abs(Y / (ALTO - 1) * 2 - 1))
# por fuerza: grano en el centro, grano en el borde, dónde empieza el borde, lo opaco del grano, velo gris y rayas
FUERZAS = {1: (0.012, 0.24, 0.70, 135, 0, 2), 2: (0.05, 0.42, 0.55, 155, 0, 4), 3: (0.24, 0.72, 0.35, 180, 34, 7),
           4: (0.84, 0.97, 0.20, 226, 120, 12)}
CLAROS = np.array([150, 176, 202, 230])
OSCUROS = np.array([8, 22, 40, 62])


def escalon(x, a, b):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def esquinas(p):
    """Las ocho esquinas de una pieza (la máscara es una cabeza de jugador: cuelga de su punto y mide la mitad)."""
    mide, giro = np.array(p["mide"]), Rotation.from_quat(p["giro"])
    cubo = np.array([[i, j, k] for i in (0, 1) for j in (0, 1) for k in (0, 1)], float)
    if p["de"] == "MASK":
        cubo = (cubo - 0.5) * 0.5
        return giro.apply(cubo * mide - [0, mide[1] / 4, 0]) + p["en"]
    return giro.apply(cubo * mide) + p["en"]


def silueta(piezas, x, alto_ojos, lejos, zoom, doble=3):
    """Lo que tapa la figura y dónde le cae la cara, vista de frente desde ahí."""
    lienzo = Image.new("L", (ANCHO * doble, ALTO * doble))
    pinta = ImageDraw.Draw(lienzo)
    cara = None
    for p in piezas:
        e = esquinas(p)
        z = lejos - e[:, 2]
        u = (x + zoom * e[:, 0] / z) * ALTO * doble + ANCHO * doble / 2
        v = (0.5 - zoom * (e[:, 1] - alto_ojos) / z) * ALTO * doble
        puntos = np.stack([u, v], 1)
        pinta.polygon([tuple(q) for q in puntos[ConvexHull(puntos).vertices]], fill=255)
        if p["de"] == "MASK":
            # el lado de delante de la cabeza (gira media vuelta: es el de z menor en la pieza)
            frente = puntos[[0, 2, 4, 6]] / doble
            cara = frente
    return np.asarray(lienzo.resize((ANCHO, ALTO), Image.BOX)) / 255, cara


def rostro():
    """La cara de El Hueco, 8 × 8, con lo que lleva encima; de 0 (hueco) a 1 (hueso)."""
    piel = Image.open(RAIZ / "docs/el-hueco.png").convert("RGBA")
    cara = piel.crop((8, 8, 16, 16))
    cara.alpha_composite(piel.crop((40, 8, 48, 16)))
    luz = np.asarray(cara.convert("L"), float)
    return (luz - luz.min()) / (luz.max() - luz.min())


def pon_cara(donde, suave):
    """La cara, estirada a ese cuadrilátero: su luz y lo que ocupa."""
    k = rostro()
    a, b, c, d = donde  # abajo-izquierda, arriba-izquierda, abajo-derecha, arriba-derecha, en el orden de esquinas()
    origen, este, norte = b, d - b, a - b
    m = np.linalg.inv(np.stack([este, norte], 1))
    p = np.stack([X - origen[0], Y - origen[1]], -1) @ m.T
    dentro = (p[..., 0] >= 0) & (p[..., 0] < 1) & (p[..., 1] >= 0) & (p[..., 1] < 1)
    q = np.clip((p * 8).astype(int), 0, 7)
    luz = np.where(dentro, k[q[..., 1], q[..., 0]], 0)
    return gaussian_filter(luz, suave), gaussian_filter(dentro.astype(float), suave)


def ruido(rng, fuerza, sombra=None, cara=None, rayas=None):
    """Un fotograma: luz y opacidad de cada punto."""
    centro, borde, donde, opaco, velo, cuantas = FUERZAS[fuerza]
    grano = centro + (borde - centro) * escalon(BORDE, donde, 1.05)
    fila = 1 + 0.3 * gaussian_filter(rng.normal(size=ALTO), 1.2)[:, None] / 0.45
    grano = grano * np.clip(fila, 0.55, 1.5)
    claro = np.full((ALTO, ANCHO), 0.56)
    for _ in range(cuantas if rayas is None else rayas):
        y, h = rng.integers(0, ALTO - 8), rng.integers(1, 3 if fuerza < 3 else 6)
        de, largo = rng.integers(-60, ANCHO - 60), rng.integers(120, 420)
        grano[y:y + h, max(0, de):de + largo] += 0.45
        claro[y:y + h, max(0, de):de + largo] = 0.9 if rng.random() < 0.7 else 0.1
    if sombra is not None:
        claro = claro * (1 - 0.86 * sombra)
        grano = grano + 0.16 * sombra
    if cara is not None:
        luz, dentro = cara
        claro = claro * (1 - dentro) + (0.03 + 0.93 * luz) * dentro
        grano = grano + 0.35 * dentro
    # el grano de una tele es más ancho que alto
    azar = rng.random((ALTO, ANCHO))
    azar = np.where(rng.random((ALTO, ANCHO)) < 0.5, np.roll(azar, 1, 1), azar)
    hay = azar < grano
    es_claro = rng.random((ALTO, ANCHO)) < claro
    tono = rng.integers(0, 4, (ALTO, ANCHO))
    # el cuerpo, a trozos, oscurece lo que tenga detrás
    tapa = np.zeros((ALTO, ANCHO), bool) if sombra is None else rng.random((ALTO, ANCHO)) < 0.9 * sombra
    return hay, es_claro, tono, opaco, velo, tapa


def luz_media(hay, es_claro, tono, opaco, velo, tapa):
    luz = np.where(es_claro, CLAROS[tono], OSCUROS[tono])
    return (np.sum(luz * hay) * opaco + 70 * velo * np.sum(~hay & ~tapa) + 6 * 170 * np.sum(~hay & tapa)) / 255 / hay.size


def ajusta(rng, foto, meta):
    """Cambia granos sueltos de claro a oscuro, o al revés, hasta que la luz media sea la de su fuerza."""
    hay, es_claro, opaco = foto[0], foto[1], foto[3]
    for _ in range(60):
        falta = meta - luz_media(*foto)
        if abs(falta) < 0.02:
            break
        cuales = np.argwhere(hay & (es_claro if falta < 0 else ~es_claro))
        n = min(len(cuales), max(1, int(abs(falta) * 255 * hay.size / opaco / 156)))
        q = cuales[rng.choice(len(cuales), n, replace=False)]
        es_claro[q[:, 0], q[:, 1]] = falta > 0
    return foto


def guarda(nombre, foto):
    """En PNG de paleta: 4 claros, 4 oscuros, el velo y el cuerpo."""
    hay, es_claro, tono, opaco, velo, tapa = foto
    indice = np.where(hay, np.where(es_claro, tono, 4 + tono), np.where(tapa, 9, 8)).astype(np.uint8)
    img = Image.fromarray(indice, "P")
    img.putpalette([v for c in [*CLAROS, *OSCUROS, 70, 6] for v in (c, c, min(255, int(c * 1.03) + 1))])
    ruta = DESTINO / f"{nombre}.png"
    ruta.parent.mkdir(parents=True, exist_ok=True)
    img.save(ruta, transparency=bytes([opaco] * 8 + [velo, 170]), optimize=True, bits=4)
    return ruta.stat().st_size


def todo(figura):
    piezas = json.loads(Path(figura).read_text(encoding="utf8"))
    de_pie, agarra = piezas["de_pie"], piezas["agarra"]
    vistas = {"entera": silueta(de_pie, 0.34, 1.45, 4.3, 1.55), "cerca": silueta(agarra, -0.28, 1.95, 2.35, 1.35)}
    out = {}

    def azar(nombre):
        return np.random.default_rng(zlib.crc32(nombre.encode()))

    metas = {f: luz_media(*ruido(azar(f"meta{f}"), f)) for f in FUERZAS}
    for f in FUERZAS:
        for v in "abcd":
            n = f"{f}{v}"
            out[n] = ajusta(azar(n + "luz"), ruido(azar(n), f), metas[f])
    for f in (3, 4):
        for v, vista in zip("ab", vistas.values()):
            n = f"{f}silueta_{v}"
            sombra, donde = vista
            out[n] = ajusta(azar(n + "luz"), ruido(azar(n), f, sombra, pon_cara(donde, 0.6)), metas[f])
    # la máscara no llega a los bordes de la cabeza: se agranda y se sube para que llene la pantalla entera
    for v, (x, alto, giro) in zip("ab", ((0.5, 1.2, -6), (0.48, 1.34, 9))):
        n = f"cara_{v}"
        h = alto * ALTO
        w = h * 0.79
        c, s = np.cos(np.radians(giro)), np.sin(np.radians(giro))
        q = np.array([[-w / 2, h / 2], [-w / 2, -h / 2], [w / 2, h / 2], [w / 2, -h / 2]]) @ np.array([[c, s], [-s, c]])
        donde = q + [x * ANCHO, 0.5 * ALTO - 0.07 * h]
        fuera = np.full((ALTO, ANCHO), 0.8)
        out[n] = ajusta(azar(n + "luz"), ruido(azar(n), 4, fuera, pon_cara(donde, 2.2)), metas[4])
    for v in "ab":
        n = f"salto_{v}"
        out[n] = ajusta(azar(n + "luz"), ruido(azar(n), 3, rayas=34), metas[3])
    return out, metas


if __name__ == "__main__":
    fotos, metas_ = todo(sys.argv[1])
    pesa = {n: guarda(n, f) for n, f in fotos.items()}
    for n, f in fotos.items():
        print(f"{n:12} luz {luz_media(*f):6.2f}  {pesa[n] / 1024:5.1f} KB")
    print(f"{len(fotos)} imágenes, {sum(pesa.values()) / 1024:.0f} KB; metas", {k: round(float(v), 2) for k, v in metas_.items()})
