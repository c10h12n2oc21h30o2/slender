"""Fabrica todos los sonidos del paquete. Uso: sonidos.py carpeta-de-voces [trozo-del-nombre…]
Las voces, de voces.ps1; lo demás sale de la nada. Cada sonido usa su propio azar, así que siempre sale igual."""
import sys
import zlib
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from scipy import signal

import textos
from sonido import (SR, a_nivel, a_paso, al_reves, bordes, cinta, desplaza, dobla, eco, estira, formantes, guarda, lee, nivel, pasa,
                    rms, seg, sube, suma, susurra, tiempo, tono, varia)

DESTINO = Path(__file__).resolve().parents[2] / "packs/java/assets/slender/sounds"
VOCES = None
# a cuánto queda cada uno (dB, el medio segundo más fuerte), y los que tienen que pegar como los del juego a los que sustituyen
NORMAL = -16
FUERTES = {"golpe/1": -9, "golpe/2": -9, "golpe/3": -9, "golpe/cara": -8, "grito/muerte": -8, "corte/1": -10, "sirena/1": -11, "mirada/1": -13}


def di(nombre):
    return lee(VOCES / f"{nombre}.wav")


def limpia(nombre):
    return sube(di(nombre))


# ---- voces ----

def susurro(rng, i):
    """Dos bocas a la vez, casi juntas, y el eco que llega antes que ellas."""
    a, b = (susurra(di(f"susurro_{i}_{v}"), rng) for v in ("Pablo", "Laura"))
    juntos = suma((dobla(a, 0.94), 0, 1), (dobla(b, 0.97), 0.035, 0.7))
    return al_reves(juntos, rng, 0.9, 0.24)


def al_oido(rng, nombre, lento=0.95, eco_antes=0.26, hilo=0.3):
    """Un susurro con un hilo de voz debajo, que es lo que lo hace entenderse."""
    a = susurra(di(nombre), rng)
    voz = limpia(nombre)[:len(a)]
    a[:len(voz)] += voz * rms(a) / rms(voz) * hilo
    if (VOCES / f"{nombre}_Laura.wav").exists():
        a = suma((dobla(a, lento), 0, 1), (dobla(susurra(di(f"{nombre}_Laura"), rng), lento * 1.02), 0.04, 0.55))
    else:
        a = dobla(a, lento)
    return al_reves(a, rng, 1.1, eco_antes)


def pagina(rng, frase):
    nombre = f"pagina_{textos.clave(frase)}"
    manera = textos.lectura(frase)[0]
    if manera == "hombre":
        return cinta(limpia(nombre), rng, 0.92, 1.0)
    if manera == "bajito":
        return cinta(susurra(di(nombre), rng, 0.9), rng, 0.97, 0.7, 300, 6000)
    return {"al oído": pagina_al_oido, "a dúo": pagina_a_duo, "rota": pagina_rota}[manera](rng, nombre)


def pagina_al_oido(rng, nombre):
    """Muy cerca y casi sin voz: el mismo susurro dos veces, que no acaban de ir juntas."""
    x = di(nombre)
    a, b = (susurra(x, rng, 0.9) for _ in range(2))
    a, b, voz = a / rms(a), b / rms(b), sube(x)[:len(a)]
    a[:len(voz)] += 0.2 * voz / rms(voz)
    return cinta(suma((dobla(a, 0.88), 0, 1), (dobla(b, 0.84), 0.03, 0.4)), rng, 1, 0.7, 260, 6500, 1.8)


def pagina_a_duo(rng, nombre):
    """Un hombre muy grave y, pegado a él, el susurro de una mujer: es la misma lectura con la boca más pequeña, así que van a una."""
    el, ella = dobla(limpia(nombre), 0.8), dobla(tono(susurra(di(nombre), rng, 0.9), 1.5, boca=True), 0.8)
    return cinta(suma((el / rms(el), 0, 1), (ella / rms(ella), 0.02, 0.85)), rng, 1, 0.8, 130, 6000, 1.7)


def pagina_rota(rng, nombre):
    """Una mujer que no puede más: coge aire, la voz tropieza y a ratos es solo aire, y al final se apaga.
    Nada tiembla a compás, que es justo lo que suena a robot."""
    x = di(nombre)
    voz, aire = tono(sube(x), 0.79), susurra(x, rng, 0.8)
    n = min(len(voz), len(aire))
    va = np.linspace(0, 1, n)
    cierra = np.clip(0.72 + 0.55 * varia(rng, n, 27) + 0.3 * varia(rng, n, 7), 0.12, 1.15)
    y = voz[:n] / rms(voz) * cierra * (1 - 0.4 * va) + 0.75 * aire[:n] / rms(aire) * (1 + 0.25 * va)
    paso = 1 + 0.02 * varia(rng, n, 34) + 0.012 * varia(rng, n, 80) + 0.022 * varia(rng, n, 2.6) - 0.12 * np.clip(2 * va - 1, 0, 1) ** 1.5
    y = a_paso(y, 0.95 * paso)
    return cinta(suma((coge_aire(rng), 0, 0.42), (y / rms(y), 0.47, 1)), rng, 1, 0.8, 200, 5200, 1.5)


def coge_aire(rng, dura=0.42):
    n = seg(dura)
    ruido = rng.normal(size=n)
    y = np.zeros(n)
    for f, fuerza in ((620, 0.5), (1700, 1), (2900, 0.8), (5200, 0.45)):
        banda = pasa(ruido, f * 0.8, f * 1.25)
        y += fuerza * banda / rms(banda)
    return y / rms(y) * np.sin(np.pi * np.linspace(0, 1, n) ** 1.5) ** 1.4 * (1 + 0.3 * varia(rng, n, 30))


def radio(rng, i):
    """Alguien debajo del ruido, en una emisora que no se deja sintonizar."""
    x = limpia(f"radio_{i}")
    x = np.concatenate([np.zeros(seg(0.35)), x / np.max(np.abs(x)), np.zeros(seg(0.4))])
    y = pasa(desplaza(np.tanh(2 * x), 9 + 7 * rng.random()), 380, 3200)
    y *= 0.78 + 0.22 * varia(rng, len(y), 7)
    ruido = nieve(rng, 2, len(x) / SR)
    return bordes(suma((y, 0, 1), (ruido * rms(y) / rms(ruido), 0, 0.22)), 0.12, 0.2)


def megafonia(rng, nombre):
    """El aviso del edificio: tres notas desafinadas y una voz que ya no se acuerda de nadie."""
    notas = np.zeros(seg(2.0))
    for k, (f, d) in enumerate(((523.3, 1), (437, 0.985), (349.2, 0.97))):
        t = tiempo(1.4)
        nota = sum(np.sin(2 * np.pi * f * d * m * t) * a for m, a in ((1, 1), (2, 0.45), (3.01, 0.2))) * np.exp(-t * 2.6)
        i = seg(0.45 * k)
        notas[i:i + len(nota)] += nota[:len(notas) - i] * 0.35
    voz = limpia(nombre)
    voz = dobla(voz / np.max(np.abs(voz)), 0.96 + 0.01 * varia(rng, int(len(voz) / 0.95), 1.2))
    todo = suma((notas, 0, 0.8), (voz, 1.75, 0.9))
    todo = np.tanh(2.2 * pasa(todo, 340, 4000)) + 0.008 * pasa(rng.normal(size=len(todo)), 500, 3500)
    return eco(todo, rng, 1.9, 0.24, 2600)


def voz_hombre(rng, nombre, grave, sala, mezcla, aspera=0.0):
    x = dobla(limpia(nombre), grave)
    if aspera:
        x *= 1 - aspera * (0.5 + 0.5 * signal.sawtooth(2 * np.pi * 43 * np.arange(len(x)) / SR + 3 * varia(rng, len(x), 20)))
    return eco(x, rng, sala, mezcla, 3000)


def sientate(rng):
    x = voz_hombre(rng, "voz_table", 0.84, 0.1, 0.0, 0.2)
    aire = dobla(susurra(di("voz_table_Laura"), rng), 0.9)
    juntos = suma((x / rms(x), 0, 0.9), (aire / rms(aire), 0.03, 0.35))
    return al_reves(eco(juntos, rng, 2.4, 0.2, 2400), rng, 1.1, 0.16)


def armadura(rng):
    """Dentro de un casco: la voz rebota en la chapa."""
    x = pasa(dobla(limpia("voz_armor"), 0.82), 200, 4500)
    for ms, k in ((2.3, 0.78), (3.7, 0.6)):
        d = seg(ms / 1000)
        b = np.zeros(d + 1)
        b[0], b[-1] = 1, -k
        x = signal.lfilter([1], b, np.concatenate([x, np.zeros(seg(0.15))]))
        x /= np.max(np.abs(x))
    return eco(x, rng, 1.8, 0.3, 4000)


def eco_mazmorras(rng):
    x = dobla(susurra(di("voz_echo"), rng), 0.92)
    paso = len(x) / SR * 0.92
    veces = [(x, 0.0, 1.0)] + [(pasa(x, 300, 5000 / (k + 1)), paso * (k + 1), 0.42 ** (k + 1)) for k in range(3)]
    return al_reves(eco(suma(*veces), rng, 2.0, 0.18, 3000), rng, 0.9, 0.2)


def nina(rng):
    x = tono(limpia("voz_pupil"), 1.18, boca=True)
    aire = tono(susurra(di("voz_pupil"), rng), 1.12, boca=True)
    n = min(len(x), len(aire))
    return eco(x[:n] / rms(x) + 0.12 * aire[:n] / rms(aire), rng, 1.4, 0.13, 3800)


def baila(rng):
    return cinta(limpia("voz_gramophone"), rng, 0.93, 1.3, 320, 2900)


def dame_tu_cara(rng):
    """Lo último que se oye, ya a oscuras: la voz grave y el susurro son el mismo."""
    grave = dobla(limpia("voz_dame_tu_cara"), 0.84)
    aire = dobla(susurra(di("voz_dame_tu_cara"), rng), 0.84)
    otra = dobla(susurra(di("voz_dame_tu_cara_Laura"), rng), 0.86)
    x = suma((grave / rms(grave), 0, 0.8), (aire / rms(aire), 0, 0.55), (otra / rms(otra), 0.04, 0.2))
    return al_reves(x, rng, 1.4, 0.2)


# ---- la garganta de El Hueco ----

def garganta(rng, dura=2.6):
    """Un estertor: golpes de aire sueltos, cada vez más lentos, por una boca abierta."""
    n = seg(dura)
    golpes = np.zeros(n)
    t = 0.0
    while t < dura:
        golpes[seg(t) if seg(t) < n else -1] += rng.uniform(0.6, 1.2)
        ritmo = 46 - 24 * t / dura
        t += rng.uniform(0.6, 1.5) / ritmo
    x = formantes(golpes, (640, 1080, 2500, 3500), (90, 110, 190, 260), (1, 0.8, 0.45, 0.25))
    aire = formantes(rng.normal(size=n), (700, 1250, 2700), (200, 260, 400), (1, 0.7, 0.4))
    y = x / rms(x) + 0.16 * aire / rms(aire)
    forma = np.interp(np.arange(n) / SR, [0, 0.25, dura * 0.6, dura], [0, 1, 0.8, 0])
    return eco(np.tanh(0.9 * y) * forma, rng, 0.5, 0.18)


def respira(rng, deprisa):
    """Aspira, espera y suelta, muy cerca."""
    def soplo(dura, de, a, golpe):
        n = seg(dura)
        ruido = rng.normal(size=n)
        t = np.linspace(0, 1, n)
        trozos = np.zeros(n)
        for f, b, g in ((560, 260, 1), (1450, 420, 0.8), (2900, 800, 0.45), (5200, 2200, 0.2)):
            mueve = np.linspace(de, a, 8)
            capas = [formantes(ruido, (f * m,), (b,), (g,)) for m in mueve]
            k = np.clip(t * 7, 0, 6.999)
            i = k.astype(int)
            capas = np.array(capas)
            trozos += capas[i, np.arange(n)] * (1 - (k - i)) + capas[np.minimum(i + 1, 7), np.arange(n)] * (k - i)
        return trozos * np.sin(np.pi * t ** golpe) ** 1.3

    k = 0.78 if deprisa else 1.0
    dentro, fuera = soplo(0.95 * k, 0.85, 1.3, 1.3), soplo(1.35 * k, 1.15, 0.72, 0.6)
    tiembla = 1 - 0.35 * np.maximum(0, varia(rng, len(fuera), 24))
    return suma((dentro, 0, 0.75), (fuera * tiembla, 1.2 * k, 1))


def grito(rng, dura, de, a, sala=0.0, ronco=0.55, capas=((1, 1), (0.5, 0.45), (1.06, 0.4))):
    """Un alarido: una nota altísima que sube y se rompe. Lo que asusta es lo áspero (un temblor de 70 veces por segundo)."""
    n = seg(dura)
    t = np.arange(n) / SR
    nota = np.exp(np.interp(t, [0, 0.16, dura * 0.5, dura * 0.8, dura], np.log([de, a, a * 1.1, a * 1.32, a * 0.7])))
    # la voz se le rompe: saltos cortos hacia abajo
    for _ in range(int(dura * 3)):
        i, m = rng.integers(seg(0.2), n), seg(rng.uniform(0.03, 0.09))
        nota[i:i + m] *= rng.choice([0.5, 0.75, 1.26])
    out = np.zeros(n)
    for k, g in capas:
        f = nota * k * (1 + 0.006 * varia(rng, n, 40) + 0.018 * np.sin(2 * np.pi * 6.1 * t + rng.uniform(0, 6)))
        fase = 2 * np.pi * np.cumsum(f) / SR
        fuente = sum(np.sin(m * fase) / m ** 0.55 * (f * m < 12000) for m in range(1, 15))
        boca = fuente + 1.1 * formantes(fuente, (1250, 1900, 3100, 4300), (260, 300, 380, 500), (1, 1, 0.9, 0.6))
        out += g * boca / rms(boca)
    aire = pasa(rng.normal(size=n), 2200, 9000)
    out += 0.16 * aire / rms(aire)
    aspero = 1 - ronco * (0.5 + 0.5 * np.sin(2 * np.pi * np.cumsum(70 + 12 * varia(rng, n, 9)) / SR))
    out = np.tanh(1.1 * out * aspero)
    out *= np.interp(t, [0, 0.04, dura * 0.82, dura], [0, 1, 0.9, 0])
    return eco(out, rng, sala, 0.6, 2200) if sala else out


# ---- la tele ----

def nieve(rng, fuerza, dura):
    """Ruido de tele sin señal: 1 chisporrotea, 4 lo tapa todo."""
    n = seg(dura)
    x = pasa(rng.normal(size=n), (1900, 1100, 600, 260)[fuerza - 1], (7500, 8500, 10000, 12000)[fuerza - 1])
    x /= rms(x)
    x *= 1 + (0.25, 0.3, 0.4, 0.55)[fuerza - 1] * varia(rng, n, 17)
    zumbido = pasa(signal.sawtooth(2 * np.pi * 100 * np.arange(n) / SR), 180, 2400)
    x += (0.05, 0.12, 0.22, 0.3)[fuerza - 1] * zumbido / rms(zumbido)
    chispas = np.zeros(n)
    donde = rng.integers(0, n, int(dura * (45, 80, 130, 220)[fuerza - 1]))
    chispas[donde] = rng.exponential(1, len(donde)) * rng.choice([-1, 1], len(donde))
    chispas = pasa(chispas, 700, 9000)
    x += (1.1, 0.9, 0.8, 0.7)[fuerza - 1] * chispas / (np.max(np.abs(chispas)) + 1e-9) * 3
    if fuerza >= 3:
        # saltos de imagen: la señal se corta y vuelve
        for _ in range(int(dura * (5 if fuerza == 3 else 10))):
            i, m = rng.integers(0, n), seg(rng.uniform(0.012, 0.05))
            x[i:i + m] *= rng.uniform(0.05, 0.4)
        x = np.tanh(x * (0.8 if fuerza == 3 else 1.6))
    return x


def estatica(rng, fuerza):
    """Un segundo; cada trozo entra mientras el anterior se va, sin que se note la junta."""
    return bordes(nieve(rng, fuerza, 1.0), 0.2, 0.2)


def chispazo(rng):
    x = nieve(rng, 4, 0.42)
    t = np.arange(len(x)) / SR
    return x * np.exp(-t * 7) * np.where(varia(rng, len(x), 60) > -0.3, 1, 0.15)


def corte(rng):
    """Se apaga la tele: chasquido, golpe sordo y un pitido que cae."""
    t = tiempo(0.7)
    golpe = np.sin(2 * np.pi * np.cumsum(95 * np.exp(-t * 7) + 34) / SR) * np.exp(-t * 7)
    pitido = np.sin(2 * np.pi * np.cumsum(5200 * np.exp(-t * 9) + 60) / SR) * np.exp(-t * 6) * 0.22
    x = nieve(rng, 4, 0.7) * np.exp(-t * 34) * 0.7
    return bordes(golpe + pitido + x, 0.001, 0.1)


# ---- golpes y notas largas ----

def cuerdas(rng, notas, dura, brillo, desliza=0.0):
    """Un montón de violines que no se ponen de acuerdo."""
    t = tiempo(dura)
    out = np.zeros(len(t))
    for f in notas:
        for _ in range(3):
            hz = f * 2 ** (rng.uniform(-38, 38) / 1200) * (1 + desliza * t / dura) * (1 + 0.004 * np.sin(2 * np.pi * rng.uniform(4.5, 7) * t))
            out += signal.sawtooth(2 * np.pi * np.cumsum(hz) / SR + rng.uniform(0, 6))
    return pasa(out, 90, brillo, 2) / rms(out)


def golpe_cuerdas(rng):
    dura = 2.8
    t = tiempo(dura)
    sub = np.sin(2 * np.pi * np.cumsum(38 + 70 * np.exp(-t * 9)) / SR) * np.exp(-t * 2.2)
    c = cuerdas(rng, (466.2, 493.9, 698.5, 739.9, 1046.5, 1108.7), dura, 7500, 0.03) * np.exp(-t * 1.9)
    seco = pasa(rng.normal(size=len(t)), 300, 9000) * np.exp(-t * 26)
    return eco(np.tanh(1.5 * (0.9 * c + 1.6 * sub + 1.2 * seco)), rng, 1.8, 0.25, 5000)


def golpe_metal(rng):
    dura = 3.2
    t = tiempo(dura)
    x = np.zeros(len(t))
    for f in (83, 137.3, 211.9, 317, 402.7, 563.1, 797.7, 1093, 1511, 2089, 2903, 4007):
        x += np.sin(2 * np.pi * f * t * (1 + 0.0007 * rng.normal()) + rng.uniform(0, 6)) * np.exp(-t * (0.7 + f / 900)) * rng.uniform(0.5, 1)
    arco = signal.sawtooth(2 * np.pi * np.cumsum(710 + 260 * np.interp(t, [0, 0.5, dura], [0, 1, 0.3]) + 30 * varia(rng, len(t), 26)) / SR)
    arco = pasa(arco, 900, 6500) * np.interp(t, [0, 0.04, 0.8, dura], [0, 1, 0.35, 0]) * (1 - 0.5 * np.maximum(0, varia(rng, len(t), 45)))
    seco = pasa(rng.normal(size=len(t)), 150, 6000) * np.exp(-t * 30)
    return eco(np.tanh(0.45 * x + 0.8 * arco + 1.5 * seco), rng, 2.4, 0.3, 4500)


def golpe_coro(rng):
    """Todos los susurros a la vez, del revés, y un portazo dentro."""
    voces = sum(np.resize(limpia(f"susurro_{i}_{v}") * rng.uniform(0.7, 1), seg(1.2)) for i in range(1, 9) for v in ("Pablo", "Laura"))
    coro = estira(tono(voces, 1.5), 2.4, rng, 0.12)[:seg(2.6)]
    t = np.arange(len(coro)) / SR
    coro = coro / rms(coro) * np.interp(t, [0, 0.015, 0.5, 2.6], [0, 1, 0.55, 0])
    sub = np.sin(2 * np.pi * np.cumsum(33 + 80 * np.exp(-t * 11)) / SR) * np.exp(-t * 2.6)
    agudo = cuerdas(rng, (1244.5, 1318.5, 1396.9), len(coro) / SR, 9000, -0.08)[:len(coro)] * np.exp(-t * 2.4)
    return eco(np.tanh(1.2 * coro + 1.5 * sub + 0.55 * agudo), rng, 1.6, 0.25, 5000)


def mirada(rng):
    """Sube y sube mientras no apartas la vista: once notas que se van acercando y un temblor cada vez más rápido."""
    dura = 15.0
    t = tiempo(dura)
    k = np.clip(t / 10.0, 0, 1)
    x = np.zeros(len(t))
    for i in range(11):
        f = 150 * 2 ** (i * 0.29) * 2 ** (1.55 * k ** 1.4 * (1 - 0.05 * i)) * (1 + 0.004 * varia(rng, len(t), 4))
        x += np.sin(2 * np.pi * np.cumsum(f) / SR + rng.uniform(0, 6) + 1.6 * np.sin(2 * np.pi * np.cumsum(f * 1.007) / SR)) / (1 + 0.12 * i)
    x /= rms(x)
    aire = pasa(rng.normal(size=len(t)), 1500, 8000)
    tiembla = 1 - (0.15 + 0.5 * k) * (0.5 + 0.5 * np.sin(2 * np.pi * np.cumsum(3 + 15 * k ** 2) / SR))
    x = (x + 0.7 * k * aire / rms(aire)) * tiembla
    return bordes(np.tanh(x * 0.9) * np.interp(t, [0, 1.2, 6, 10, dura], [0, 0.09, 0.34, 1, 1]), 0.05, 0.4)


def sirena(rng):
    """La de los bombardeos, desde muy lejos."""
    dura = 13.0
    t = tiempo(dura)
    f = np.interp(t, [0, 4.6, 7.4, 12.5, dura], [np.log(118), np.log(392), np.log(398), np.log(104), np.log(98)])
    f = np.exp(f) * (1 + 0.004 * np.sin(2 * np.pi * 5.2 * t))
    x = np.zeros(len(t))
    for k, g in ((1, 1), (1.2, 0.75)):
        fase = 2 * np.pi * np.cumsum(f * k) / SR
        x += g * sum(np.sin(m * fase) / m ** 1.1 for m in range(1, 13))
    x = pasa(np.tanh(0.8 * x), 110, 2100)
    x *= np.interp(t, [0, 1.5, 9.5, dura], [0, 1, 0.9, 0]) * (0.86 + 0.14 * varia(rng, len(t), 1.3))
    return bordes(eco(x, rng, 4.5, 0.66, 1500)[:seg(16)], 0.02, 1.5)


# ---- música ----

VALS = ((57, (69, 72, 76)), (57, (69, 72, 77)), (52, (68, 71, 76)), (57, (69, 72, 76)), (50, (69, 74, 77)), (57, (69, 72, 76)),
        (52, (68, 74, 77)), (52, (68, 71, 74)))
MELODIA = ((81, 2), (80, 1), (81, 2), (77, 1), (76, 2), (74, 1), (72, 3), (74, 2), (77, 1), (76, 2), (72, 1), (71, 1), (74, 1), (77, 1), (80, 3))


def hz(nota):
    return 440 * 2 ** ((nota - 69) / 12)


def pua(f, dura):
    t = tiempo(dura)
    return sum(np.sin(2 * np.pi * f * m * t) * a * np.exp(-t * d) for m, a, d in ((1, 1, 2.6), (2.0, 0.22, 4), (6.27, 0.3, 11), (12.1, 0.08, 24)))


def caja_musica(rng):
    """Una nana que nadie ha escrito, en una caja a la que se le acaba la cuerda justo antes de terminar."""
    out = np.zeros(seg(16))
    t, pulso = 0.15, 0.42
    for i, (nota, largo) in enumerate(MELODIA):
        p = pua(hz(nota + 12) * 2 ** (rng.uniform(-13, 13) / 1200), 2.6) * rng.uniform(0.7, 1)
        out[seg(t):seg(t) + len(p)] += p[:len(out) - seg(t)]
        for j in range(largo):
            if j:
                q = pua(hz(VALS[min(7, i // 2)][1][(i + j) % 3]) * 2 ** (rng.uniform(-13, 13) / 1200), 2.0) * 0.3
                a = seg(t + j * pulso)
                out[a:a + len(q)] += q[:len(out) - a]
        t += largo * pulso
        pulso *= 1.012 if i < 9 else 1.13
    out = out[:seg(min(16, t + 1.6))]
    k = np.linspace(0, 1, len(out))
    out = dobla(out, 1 - 0.09 * np.clip((k - 0.55) / 0.45, 0, 1) ** 2 + 0.003 * varia(rng, len(out), 2))
    roce = pasa(rng.normal(size=len(out)), 2500, 6000) * 0.02 * (0.5 + 0.5 * signal.square(2 * np.pi * 9 * np.arange(len(out)) / SR, 0.2))
    return bordes(eco(out + roce, rng, 2.2, 0.4, 5000), 0.01, 0.6)


def gramofono(rng):
    """El mismo vals, tocado por una orquesta que ya no está."""
    pulso = 0.4
    out = np.zeros(seg(pulso * 3 * 8 + 1))
    for i, (bajo, acorde) in enumerate(VALS):
        for j in range(3):
            a = seg((3 * i + j) * pulso)
            t = tiempo(0.9)
            if j == 0:
                q = sum(np.sin(2 * np.pi * hz(bajo - 12) * m * t) / m ** 1.4 for m in range(1, 9)) * np.exp(-t * 3) * 0.9
            else:
                q = sum(np.sin(2 * np.pi * hz(n) * m * t) / m ** 1.5 for n in acorde for m in range(1, 7)) * np.exp(-t * 6) * 0.3
            out[a:a + len(q)] += q[:len(out) - a]
    t0 = 0.0
    for nota, largo in MELODIA:
        d = largo * pulso + 0.12
        t = tiempo(d)
        f = hz(nota) * (1 + 0.007 * np.sin(2 * np.pi * 5.6 * t) * np.clip(t * 4, 0, 1))
        v = pasa(signal.sawtooth(2 * np.pi * np.cumsum(f) / SR), 200, 3500) * np.interp(t, [0, 0.07, d - 0.12, d], [0, 1, 0.8, 0]) * 0.5
        a = seg(t0)
        out[a:a + len(v)] += v[:len(out) - a]
        t0 += largo * pulso
    out = cinta(out, rng, 0.9, 1.5, 320, 2700)
    n = np.arange(len(out)) / SR
    vuelta = np.exp(-((n % 0.77) / 0.004)) * rng.normal(size=len(out))
    return bordes(out + pasa(vuelta, 600, 5000) * 0.25, 0.02, 0.05)


# ---- fondos largos ----

def fondo_coro(rng):
    voces = sum(np.resize(limpia(f"susurro_{i}_Laura"), seg(1.5)) for i in (1, 4, 8, 10))
    x = estira(tono(voces, 0.62), 9, rng, 0.35)[:seg(13)]
    return bordes(eco(pasa(x, 120, 2600), rng, 3.0, 0.4, 2200)[:seg(13)], 3, 4)


def fondo_metal(rng):
    t = tiempo(12)
    x = np.zeros(len(t))
    for f in (61, 97.4, 148.2, 203.3, 291.7, 377.1, 512.9, 690.3):
        x += np.sin(2 * np.pi * np.cumsum(f * (1 + 0.012 * varia(rng, len(t), 0.35))) / SR) * (0.5 + 0.5 * varia(rng, len(t), 0.7)) / (f / 61) ** 0.5
    chirria = signal.sawtooth(2 * np.pi * np.cumsum(330 + 140 * varia(rng, len(t), 0.9)) / SR) * np.maximum(0, varia(rng, len(t), 0.5)) ** 2
    return bordes(eco(x + 0.9 * pasa(chirria, 300, 2600), rng, 3.5, 0.5, 2400)[:seg(12)], 2.5, 3.5)


def fondo_multitud(rng):
    """Mucha gente hablando bajo en la habitación de al lado."""
    n = seg(12)
    x = np.zeros(n)
    for _ in range(44):
        s = susurra(di(f"susurro_{rng.integers(1, 15)}_{rng.choice(['Pablo', 'Laura'])}"), rng)
        s = dobla(s[::-1] if rng.random() < 0.5 else s, rng.uniform(0.75, 1.15))
        a = rng.integers(0, n - 1)
        x[a:a + len(s)] += (s / rms(s) * rng.uniform(0.2, 1))[:n - a]
    return bordes(eco(pasa(x, 200, 2200), rng, 1.6, 0.6, 1800)[:n], 2.5, 3)


def fondo_hondo(rng):
    t = tiempo(13)
    x = sum(np.sin(2 * np.pi * np.cumsum(f * (1 + 0.01 * varia(rng, len(t), 0.5))) / SR) for f in (41.2, 43.7, 55, 58.3, 82.4, 110.6, 116.5))
    x = np.tanh(0.6 * x)
    aire = pasa(rng.normal(size=len(t)), 120, 520) * (0.6 + 0.4 * varia(rng, len(t), 0.6))
    return bordes(x / rms(x) + 0.7 * aire / rms(aire), 3, 4)


def fondo_cuerdas(rng):
    t = tiempo(11)
    x = cuerdas(rng, (311.1, 329.6, 349.2, 466.2), 11, 2600, -0.05) * (0.7 + 0.3 * varia(rng, len(t), 3))
    return bordes(eco(x, rng, 3.0, 0.5, 2600)[:len(t)], 4, 3.5)


def fondo_maquina(rng):
    """Algo que respira detrás de la pared, a golpes."""
    n = seg(12)
    x = np.zeros(n)
    t = 0.3
    while t < 11:
        d = tiempo(1.1)
        q = np.sin(2 * np.pi * np.cumsum(52 + 40 * np.exp(-d * 8)) / SR) * np.exp(-d * 5) + 0.25 * pasa(rng.normal(size=len(d)), 200, 900) * np.exp(-d * 9)
        a = seg(t)
        x[a:a + len(q)] += q[:n - a]
        t += 1.42 + rng.uniform(-0.05, 0.05)
    zumba = pasa(signal.sawtooth(2 * np.pi * 50 * np.arange(n) / SR), 60, 420)
    return bordes(eco(x + 0.16 * zumba / rms(zumba), rng, 2.6, 0.45, 1500)[:n], 1.5, 3)


# ---- la lista: nombre del archivo -> (receta, calidad) ----

def lista():
    out = {}
    for i in range(1, len(textos.SUSURROS) + 1):
        out[f"susurro/{i}"] = (lambda r, i=i: susurro(r, i), 1)
    for i in range(1, len(textos.RADIO) + 1):
        out[f"radio/{i}"] = (lambda r, i=i: radio(r, i), 0)
    for f in textos.paginas():
        out[f"pagina/{textos.clave(f)}"] = (lambda r, f=f: pagina(r, f), 0)
    out |= {
        "voz/queda_una": (lambda r: al_oido(r, "voz_queda_una"), 1), "voz/dame_tu_cara": (dame_tu_cara, 1),
        "voz/tree": (lambda r: al_oido(r, "voz_tree", hilo=0.5), 1), "voz/scarecrow": (lambda r: al_oido(r, "voz_scarecrow", 0.9), 1),
        "voz/fall": (lambda r: al_oido(r, "voz_fall", 0.9, 0.35), 1), "voz/armor": (armadura, 1),
        "voz/lights": (lambda r: megafonia(r, "voz_lights"), 1), "voz/table": (sientate, 1), "voz/echo": (eco_mazmorras, 1),
        "voz/gramophone": (baila, 0), "voz/pupil": (nina, 1), "voz/filch": (lambda r: voz_hombre(r, "voz_filch", 0.87, 1.2, 0.25, 0.3), 1),
        "garganta/1": (garganta, 1), "garganta/2": (lambda r: garganta(r, 3.1), 1),
        "respira/1": (lambda r: respira(r, False), 1), "respira/2": (lambda r: respira(r, True), 1), "respira/3": (lambda r: respira(r, False), 1),
        "golpe/1": (golpe_cuerdas, 2), "golpe/2": (golpe_metal, 2), "golpe/3": (golpe_coro, 2),
        "golpe/cara": (lambda r: suma((grito(r, 1.3, 620, 1250), 0, 1), (golpe_cuerdas(r), 0, 0.8)), 2),
        "grito/muerte": (lambda r: grito(r, 2.3, 480, 1080, ronco=0.7, capas=((1, 1), (0.5, 0.7), (1.06, 0.6), (0.25, 0.5))), 3),
        "grito/lejos_1": (lambda r: grito(r, 1.6, 560, 1050, 3.6), 1), "grito/lejos_2": (lambda r: grito(r, 2.4, 420, 780, 4.2, 0.35), 1),
        "corte/1": (corte, 2), "chispazo/1": (chispazo, 2), "chispazo/2": (chispazo, 2),
        "mirada/1": (mirada, 2), "sirena/1": (sirena, 1), "musica/caja": (caja_musica, 2), "musica/gramofono": (gramofono, 0),
        "fondo/coro": (fondo_coro, 1), "fondo/metal": (fondo_metal, 1), "fondo/multitud": (fondo_multitud, 1),
        "fondo/hondo": (fondo_hondo, 1), "fondo/cuerdas": (fondo_cuerdas, 1), "fondo/maquina": (fondo_maquina, 1)}
    for fuerza in range(1, 5):
        for v in "abc":
            out[f"estatica/{fuerza}{v}"] = (lambda r, k=fuerza: estatica(r, k), 2)
    return out


def hace(nombre):
    receta, calidad = lista()[nombre]
    x = a_nivel(receta(np.random.default_rng(zlib.crc32(nombre.encode()))), FUERTES.get(nombre, NORMAL))
    ruta = DESTINO / f"{nombre}.ogg"
    guarda(ruta, x, calidad)
    return nombre, len(x) / SR, nivel(x), float(np.max(np.abs(x))), ruta.stat().st_size


def empieza(voces):
    global VOCES
    VOCES = Path(voces)


if __name__ == "__main__":
    pedidos = [n for n in lista() if len(sys.argv) < 3 or any(a in n for a in sys.argv[2:])]
    with ProcessPoolExecutor(6, initializer=empieza, initargs=(sys.argv[1],)) as grupo:
        hechos = list(grupo.map(hace, pedidos, chunksize=4))
    for n, d, db, pico, peso in hechos:
        if not n.startswith("pagina/"):
            print(f"{n:22} {d:6.2f} s  {db:6.1f} dB  pico {pico:.2f}  {peso / 1024:6.1f} KB")
    paginas_ = [h for h in hechos if h[0].startswith("pagina/")]
    if paginas_:
        print(f"{len(paginas_)} páginas: de {min(h[1] for h in paginas_):.1f} a {max(h[1] for h in paginas_):.1f} s,"
              f" {sum(h[4] for h in paginas_) / 1024:.0f} KB, de {min(h[2] for h in paginas_):.1f} a {max(h[2] for h in paginas_):.1f} dB")
    print(f"{len(hechos)} sonidos, {sum(h[1] for h in hechos):.0f} s, {sum(h[4] for h in hechos) / 1048576:.2f} MB")
