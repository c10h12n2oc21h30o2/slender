"""Lo que se dice en Slender: las frases de las páginas (del config, de las secciones y del código de cada mapa, para que nunca
se queden atrás) y las demás voces. Escribe la lista que lee voces.ps1: id, voz, velocidad y texto."""
import json
import re
import sys
import unicodedata
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[2]
RECURSOS = RAIZ / "src/main/resources"

SUSURROS = ["Detrás de ti", "Ven", "No mires", "Te veo", "Estoy aquí", "No corras", "Date la vuelta", "Te he encontrado",
            "Más cerca", "Quédate conmigo", "¿Por qué corres?", "Apaga la luz", "No hay nadie más", "Ya falta poco"]
RADIO = ["¿Me oyes?", "No cuelgues", "Sigue ahí", "No era un hombre", "Siete. Cuatro. Uno. Nueve.", "Nadie va a venir",
         "Repito. No lo mires.", "Aquí no queda nadie"]
# el susto propio de cada mapa (Mood.Act): voz, velocidad y frase
ACTOS = {"tree": ("Laura", -30, "No te muevas"), "scarecrow": ("Pablo", -30, "Te estaba esperando"),
         "armor": ("Pablo", -20, "¿Quién anda ahí?"), "lights": ("Helena", -12, "Atención. Queda una persona en el edificio."),
         "table": ("Pablo", -35, "Siéntate"), "echo": ("Pablo", -28, "¿Por qué te paras?"),
         "gramophone": ("Laura", -25, "Baila conmigo"), "pupil": ("Laura", -12, "¿Me has visto la cara?"),
         "filch": ("Pablo", -8, "¿Qué haces fuera de la cama?"), "fall": ("Laura", -30, "Salta")}
SUELTAS = {"queda_una": ("Laura", -28, "Queda una"), "dame_tu_cara": ("Pablo", -34, "Dame tu cara")}
# las páginas se leen en cinta; el número dice cómo la trata sonidos.py
LECTORES = [("Pablo", -18), ("Laura", -16), ("Helena", -18), ("Laura", -10), ("Pablo", -30)]
# los que en una frase van con mayúscula, y cómo hay que escribírselo a la voz para que lo diga bien
NOMBRES = {"norris": "Norris", "lockhart": "Lockhart", "filch": "Filch", "xosé": "Xosé", "pabellón a": "pabellón A"}
SE_DICE = {"Xosé": "Shosé"}


def clave(frase):
    """El nombre del archivo que lee esa frase: igual que Tones.key en el plugin."""
    llano = "".join(c for c in unicodedata.normalize("NFD", frase.lower()) if not unicodedata.combining(c))
    return re.sub(r"[^a-z0-9]+", "_", llano).strip("_")


def paginas():
    """Todas las frases que puede llevar una página, sin repetir y en orden."""
    config = (RECURSOS / "config.yml").read_text(encoding="utf8")
    bloque = re.search(r"^page-phrases:\n((?:  - .*\n)+)", config, re.M).group(1)
    frases = re.findall(r'- "(.*)"', bloque)

    def busca(o):
        if isinstance(o, dict):
            for k, v in o.items():
                if k in ("frases", "phrases"):
                    frases.extend(v)
                else:
                    busca(v)
        elif isinstance(o, list):
            for v in o:
                busca(v)

    busca(json.loads((RECURSOS / "maps/hogwarts/secciones.json").read_text(encoding="utf8")))
    for mapa in sorted((RAIZ / "src/main/java/dev/two/slender/map/builders").rglob("*Layout.java")):
        for suyas in re.findall(r"PHRASES = List\.of\((.*?)\);", mapa.read_text(encoding="utf8"), re.S):
            frases.extend(re.findall(r'"([^"]*)"', suyas))
    return list(dict.fromkeys(frases))


def lector(frase):
    """Cada página, siempre con la misma voz."""
    return sum(ord(c) * (i + 1) for i, c in enumerate(clave(frase))) % len(LECTORES)


def frase_normal(f):
    """De mayúsculas a como se lee."""
    letra = next(i for i, c in enumerate(f) if c.isalpha())
    out = f.lower()
    out = out[:letra] + out[letra].upper() + out[letra + 1:]
    for nombre, bien in NOMBRES.items():
        out = re.sub(rf"\b{nombre}\b", bien, out)
    return out if out[-1] in "!?." else out + "."


def dicho(texto):
    """Como hay que escribírselo a la voz."""
    for nombre, suena in SE_DICE.items():
        texto = texto.replace(nombre, suena)
    return texto


def todo():
    """(id, voz, velocidad, texto) de todo lo que hay que decir."""
    out = []
    for i, t in enumerate(SUSURROS):
        for voz in ("Pablo", "Laura"):
            out.append((f"susurro_{i + 1}_{voz}", voz, -30, t))
    for i, t in enumerate(RADIO):
        out.append((f"radio_{i + 1}", "Helena", -14, t))
    for k, (voz, vel, t) in {**ACTOS, **SUELTAS}.items():
        out.append((f"voz_{k}", voz, vel, t))
        if voz != "Laura":
            out.append((f"voz_{k}_Laura", "Laura", vel, t))
    for f in paginas():
        voz, vel = LECTORES[lector(f)]
        out.append((f"pagina_{clave(f)}", voz, vel, dicho(frase_normal(f))))
    return out


if __name__ == "__main__":
    filas = todo()
    claves = [f[0] for f in filas]
    assert len(set(claves)) == len(claves), "hay dos con el mismo nombre"
    Path(sys.argv[1]).write_text("".join("\t".join(map(str, f)) + "\n" for f in filas), encoding="utf8")
    print(len(filas), "textos;", len(paginas()), "páginas")
