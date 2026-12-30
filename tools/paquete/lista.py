"""La lista de los sonidos, sacada de los archivos ya hechos: nombre, cuántas versiones tiene, lo que dura, lo fuerte que está y
cuándo ha dicho ya lo suyo (el 99 % de su energía) y solo queda la cola del eco.
De ella salen sonidos.tsv (lo que lee el plugin), el sounds.json y los subtítulos de Java y las definiciones de Bedrock,
así que no se pueden llevar la contraria."""
import json
import re
import subprocess
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import numpy as np

import textos
from sonido import SR, ffmpeg, nivel

RAIZ = Path(__file__).resolve().parents[2]
JAVA = RAIZ / "packs/java/assets/slender"
BEDROCK = RAIZ / "packs/bedrock"
# hasta dónde se oye uno a volumen 1, igual en los dos (Loudness.RANGE)
ALCANCE = 16
# estos se bajan mientras suenan, en vez de cargarse enteros
LARGO = 8

FRASES = ({f"susurro.{i}": t for i, t in enumerate(textos.SUSURROS, 1)} | {f"radio.{i}": t for i, t in enumerate(textos.RADIO, 1)}
          | {f"voz.{k}": v[2] for k, v in {**textos.ACTOS, **textos.SUELTAS}.items()}
          | {f"pagina.{textos.clave(f)}": textos.frase_normal(f) for f in textos.paginas()})
QUIEN = {"susurro": ("Susurran", "Whisper"), "radio": ("Entre el ruido", "In the static"), "voz": ("Una voz", "A voice"),
         "pagina": ("Alguien lee", "Someone reads")}
RUIDOS = {"garganta": ("Un estertor", "Throat rattle"), "respira": ("Algo respira", "Something breathes"),
          "golpe": ("Está aquí", "It is here"), "grito.muerte": ("Alarido", "Shriek"), "grito.lejos": ("Un grito lejano", "Distant scream"),
          "corte": ("Se corta la señal", "Signal lost"), "chispazo": ("Chispazo de estática", "Static crackles"),
          "mirada": ("Te está mirando", "It stares back"), "sirena": ("Una sirena", "A siren wails"),
          "musica.caja": ("Una caja de música", "A music box"), "musica.gramofono": ("Un gramófono", "A gramophone"),
          "fondo": ("Algo suena a lo lejos", "Something far away"), "estatica": ("Estática", "Static")}


def suceso(ruta):
    """El nombre con el que se pide: los que solo cambian en el número son versiones del mismo."""
    grupo, _, nombre = ruta.partition("/")
    if grupo == "estatica":
        return f"estatica.{nombre[0]}"
    if grupo in ("garganta", "respira", "chispazo", "corte", "mirada", "sirena"):
        return grupo
    return f"{grupo}.{re.sub(r'_[0-9]+$', '', nombre)}" if grupo == "grito" else f"{grupo}.{nombre}"


def mide(ruta):
    r = subprocess.run([ffmpeg(), "-v", "error", "-i", str(ruta), "-f", "f32le", "-ac", "1", "-ar", str(SR), "-"], capture_output=True, check=True)
    x = np.frombuffer(r.stdout, np.float32).astype(float)
    dicho = np.searchsorted(np.cumsum(x ** 2), 0.99 * np.sum(x ** 2)) / SR
    return len(x) / SR, nivel(x), dicho


def subtitulo(nombre, idioma):
    grupo = nombre.split(".")[0]
    if nombre in FRASES:
        return f"{QUIEN[grupo][idioma]}: «{FRASES[nombre].rstrip('.')}»"
    return RUIDOS.get(nombre, RUIDOS.get(grupo))[idioma]


def escribe(ruta, datos):
    ruta.parent.mkdir(parents=True, exist_ok=True)
    ruta.write_text(json.dumps(datos, ensure_ascii=False, indent=1) + "\n", encoding="utf8", newline="\n")


def main():
    archivos = sorted(p.relative_to(JAVA / "sounds").with_suffix("").as_posix() for p in (JAVA / "sounds").rglob("*.ogg"))
    with ThreadPoolExecutor(8) as grupo:
        medidas = dict(zip(archivos, grupo.map(lambda a: mide(JAVA / f"sounds/{a}.ogg"), archivos)))
    sucesos = {}
    for a in archivos:
        sucesos.setdefault(suceso(a), []).append(a)
    faltan = [n for n in FRASES if n not in sucesos]
    assert not faltan, f"frases sin voz: {faltan}"

    java, bedrock, filas = {}, {}, []
    for nombre, suyos in sorted(sucesos.items()):
        dura, fuerte, dicho = (max(medidas[a][i] for a in suyos) for i in range(3))
        filas.append(f"{nombre}\t{len(suyos)}\t{dura:.2f}\t{fuerte:.1f}\t{dicho:.2f}")
        largo = dura >= LARGO
        java[nombre] = {"subtitle": f"subtitles.slender.{nombre}", "sounds": [{"name": f"slender:{a}"} | ({"stream": True} if largo else {}) for a in suyos]}
        bedrock[f"slender:{nombre}"] = {"category": "hostile", "min_distance": 0.0, "max_distance": float(ALCANCE),
                                        "sounds": [{"name": f"sounds/slender/{a}", "load_on_low_memory": True} | ({"stream": True} if largo else {}) for a in suyos]}

    escribe(JAVA / "sounds.json", java)
    for idioma, archivos_ in ((0, ("es_es", "es_mx", "es_ar", "es_cl", "es_uy", "es_ve", "es_ec")), (1, ("en_us",))):
        for i in archivos_:
            escribe(JAVA / f"lang/{i}.json", {f"subtitles.slender.{n}": subtitulo(n, idioma) for n in java})
    tsv = RAIZ / "src/main/resources/paquete/sonidos.tsv"
    tsv.parent.mkdir(parents=True, exist_ok=True)
    tsv.write_text("\n".join(filas) + "\n", encoding="utf8", newline="\n")

    # los archivos de Bedrock son los mismos: los copia Empaqueta.java al hacer el paquete
    escribe(BEDROCK / "sounds/sound_definitions.json", {"format_version": "1.14.0", "sound_definitions": bedrock})
    print(f"{len(archivos)} archivos, {len(sucesos)} sonidos; el más flojo {min(m[1] for m in medidas.values()):.1f} dB y el más fuerte {max(m[1] for m in medidas.values()):.1f}")


if __name__ == "__main__":
    main()
