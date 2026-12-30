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
# Las páginas se leen en cinta. En dos de cada cinco habla un hombre (en una, bajito); en las demás, una mujer, y de la manera que
# le pega a lo que dice: al oído, lo que se cuenta como un secreto; a dúo con un hombre muy grave, lo que amenaza; y las demás,
# rota, como quien ya lo ha pasado. Con la voz entera, las de Windows suenan a robot (1.20.0).
LECTORES = ["hombre", "Laura", "Helena", "Laura", "bajito"]
# las voces de Windows cambian de velocidad a saltos: de -16 a -24 suenan igual
RITMO = {"hombre": -18, "bajito": -30, "al oído": -16, "a dúo": -26, "rota": -24}
AL_OIDO = ["Me sigue", "Te sigue", "Está detrás de ti", "No estás solo", "Te ha visto", "Te ha oído", "Te está mirando", "No mires o te lleva",
           "Los libros susurran", "Alguien sube la escalera", "La puerta se cierra sola", "Solo hay estática", "No apagues la linterna",
           "No hay adónde ir", "Está en el círculo", "Los duendecillos se esconden", "La última vela se apaga", "Las velas bajan",
           "El bosque te llama", "Las ranas se callan", "Nadie llamó a la puerta", "Las gallinas callaron", "La laguna vuelve",
           "Las luces no se apagan"]
A_DUO = ["Detrás de ti", "Él también te ve", "Si lo miras, te mira", "No puedes correr", "No hay salida", "¡Silencio en clase!",
         "Los árboles observan", "Los espantapájaros miran", "La armadura ha girado la cabeza", "La sección prohibida espera",
         "Las mazmorras no tienen salida", "La puerta de piedra se cierra", "La escalera no termina", "Xosé cierra las puertas",
         "La morgue está abierta", "La cena se enfría", "La música no para", "Las huellas van hacia el agua", "No mires por la ventana"]
# dónde dudan algunas de las rotas
DUDAS = ["No mires / al hombre sin cara", "Lo vi / en el puente", "Los retratos / se han ido", "Filch / nunca llegó", "Bajo el patio / hay agua",
         "Huele / a poción quemada", "La tiza / escribe tu nombre", "Niebla / sobre el agua", "Paciente 14 / lo dibuja",
         "No apaguéis / las luces", "Papá / no volvió", "No entres / en el maíz", "Los árboles / se mueven", "El molino / gira solo",
         "Las cocinas / están frías", "Día 40: / sigo aquí", "La ciudad / hundida", "Alguien afina / el piano"]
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


def lectura(frase):
    """Cada página, siempre igual: de qué manera se lee (la receta de sonidos.py), con qué voz y a qué velocidad."""
    quien = LECTORES[sum(ord(c) * (i + 1) for i, c in enumerate(clave(frase))) % len(LECTORES)]
    if quien in RITMO:
        return quien, "Pablo", RITMO[quien]
    manera = next((m for m, suyas in (("al oído", AL_OIDO), ("a dúo", A_DUO)) if clave(frase) in map(clave, suyas)), "rota")
    return manera, "Pablo" if manera == "a dúo" else quien, RITMO[manera]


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


def duda(frase, texto):
    """Se para antes de acabar: una barra por cada 140 ms (voces.ps1), y no siempre las mismas."""
    antes = next((d.split("/")[0].split() for d in DUDAS if clave(d) == clave(frase)), None)
    if antes is None:
        return texto
    palabras = texto.split()
    return " ".join([*palabras[:len(antes)], "/" * (2 + sum(map(ord, clave(frase))) % 3), *palabras[len(antes):]])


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
        manera, voz, vel = lectura(f)
        texto = dicho(frase_normal(f))
        out.append((f"pagina_{clave(f)}", voz, vel, duda(f, texto) if manera == "rota" else texto))
    return out


if __name__ == "__main__":
    filas = todo()
    claves = [f[0] for f in filas]
    assert len(set(claves)) == len(claves), "hay dos con el mismo nombre"
    maneras = {clave(f): lectura(f)[0] for f in paginas()}
    for esta, suyas in (("al oído", AL_OIDO), ("a dúo", A_DUO), ("rota", DUDAS)):
        fuera = [f for f in suyas if maneras.get(clave(f)) != esta]
        assert not fuera, f"en la lista de {esta}, y no es una página que se lea así: {fuera}"
    Path(sys.argv[1]).write_text("".join("\t".join(map(str, f)) + "\n" for f in filas), encoding="utf8")
    print(len(filas), "textos;", len(paginas()), "páginas:", ", ".join(f"{list(maneras.values()).count(m)} {m}" for m in RITMO))
