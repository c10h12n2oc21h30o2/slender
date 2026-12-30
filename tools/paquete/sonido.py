"""Las herramientas de sonido: susurros, cinta vieja, eco, estirados, filtros y el volumen final. Todo a 44,1 kHz, mono."""
import subprocess
import wave
from pathlib import Path

import numpy as np
from scipy import signal
from scipy.ndimage import maximum_filter1d, uniform_filter1d

SR = 44100
TTS = 16000


def lee(ruta):
    """Un wav de las voces de Windows, sin el silencio de los extremos, a 16 kHz."""
    with wave.open(str(ruta)) as w:
        assert w.getframerate() == TTS and w.getnchannels() == 1
        x = np.frombuffer(w.readframes(w.getnframes()), np.int16).astype(float) / 32768
    fuerte = np.flatnonzero(uniform_filter1d(np.abs(x), 160) > 0.004)
    return x[max(0, fuerte[0] - 400):fuerte[-1] + 1200]


def sube(x):
    """De 16 a 44,1 kHz."""
    return signal.resample_poly(x, 441, 160)


def seg(t):
    return int(round(t * SR))


def tiempo(dur):
    return np.arange(seg(dur)) / SR


def pasa(x, bajo=None, alto=None, orden=2, sr=SR):
    if bajo and alto:
        sos = signal.butter(orden, [bajo, alto], "bandpass", fs=sr, output="sos")
    elif bajo:
        sos = signal.butter(orden, bajo, "highpass", fs=sr, output="sos")
    else:
        sos = signal.butter(orden, alto, "lowpass", fs=sr, output="sos")
    return signal.sosfilt(sos, x)


def suma(*trozos):
    """Mezcla trozos (señal, segundo en el que entra, ganancia)."""
    out = np.zeros(max(seg(t) + len(x) for x, t, _ in trozos))
    for x, t, g in trozos:
        out[seg(t):seg(t) + len(x)] += g * x
    return out


def bordes(x, entra=0.005, sale=0.02):
    x = x.copy()
    a, b = seg(entra), seg(sale)
    if a:
        x[:a] *= np.sin(np.linspace(0, np.pi / 2, a)) ** 2
    if b:
        x[-b:] *= np.cos(np.linspace(0, np.pi / 2, b)) ** 2
    return x


def rms(x):
    return np.sqrt(np.mean(x * x) + 1e-12)


def nivel(x):
    """El medio segundo más fuerte, en dB: la misma medida que se hizo con los sonidos del juego (Loudness)."""
    n = min(len(x), seg(0.5))
    hasta = np.concatenate([[0], np.cumsum(x * x)])
    return 10 * np.log10(np.max(hasta[n:] - hasta[:-n]) / n + 1e-12)


def a_nivel(x, db, tope=0.89):
    """Al volumen que toca; los picos que se salgan, aplastados sin que se note."""
    for _ in range(4):
        x = pasa(x, 28)  # sin esto queda un zumbido mudo que chasca al cortar
        x = x * 10 ** ((db - nivel(x)) / 20)
        pico = maximum_filter1d(np.abs(x), seg(0.004))
        x = x * uniform_filter1d(np.minimum(1, tope / np.maximum(pico, 1e-9)), seg(0.004))
    return bordes(np.clip(x, -tope, tope), 0.002, 0.015)


def varia(rng, n, hz, sr=SR):
    """Un azar suave entre -1 y 1 que cambia unas hz veces por segundo."""
    k = max(4, int(n / sr * hz) + 4)
    puntos = rng.uniform(-1, 1, k)
    return np.interp(np.linspace(0, k - 1, n), np.arange(k), puntos)


def dobla(x, factor):
    """Más rápido o más lento, con el tono detrás: factor > 1 = más agudo. factor puede ir cambiando."""
    if np.isscalar(factor):
        donde = np.arange(0, len(x) - 1, factor)
    else:
        donde = np.cumsum(factor)
        donde = donde[donde < len(x) - 1]
    return np.interp(donde, np.arange(len(x)), x)


def a_paso(x, paso):
    """Como dobla, con el paso dicho para cada punto del sonido: aunque se frene, se llega siempre al final."""
    sale = np.cumsum(1 / paso)
    return np.interp(np.interp(np.arange(int(sale[-1])), sale, np.arange(len(x))), np.arange(len(x)), x)


def eco(x, rng, dura, mezcla, oscuro=3500, espera=0.012):
    """Una sala: cuanto más tarda en apagarse, más grande."""
    n = seg(dura)
    t = np.arange(n) / SR
    ir = np.zeros(n)
    for lo, hi, k in ((90, 500, 1.0), (500, 1800, 0.85), (1800, 20000, 0.6)):
        if lo < oscuro:
            ir += pasa(rng.normal(size=n), lo, min(hi, oscuro)) * np.exp(-6.9 * t / (dura * k))
    ir /= np.sqrt(np.sum(ir * ir))
    mojado = signal.fftconvolve(x, ir)
    mojado *= rms(x) / rms(mojado[:len(x)])
    return suma((x, 0, 1 - mezcla), (mojado, espera, mezcla))


def al_reves(x, rng, dura, mezcla):
    """El eco antes que la voz: crece y se convierte en la frase."""
    cola = eco(x[::-1], rng, dura, 1.0)[::-1]
    return suma((cola, 0, mezcla), (x, (len(cola) - len(x)) / SR - 0.012, 1))


def estira(x, veces, rng, ventana=0.28):
    """Estirado extremo (paulstretch): una frase se vuelve un coro sin palabras."""
    n = 2 ** int(np.round(np.log2(ventana * SR)))
    w = (1 - np.linspace(-1, 1, n) ** 2) ** 1.25
    x = np.concatenate([np.zeros(n // 2), x, np.zeros(n)])
    out = np.zeros(int(len(x) * veces) + 2 * n)
    pos, k = 0.0, 0
    while pos + n < len(x) and k * (n // 2) + n < len(out):
        mag = np.abs(np.fft.rfft(x[int(pos):int(pos) + n] * w))
        y = np.fft.irfft(mag * np.exp(2j * np.pi * rng.random(len(mag)))) * w
        i = k * (n // 2)
        out[i:i + n] += y
        pos += n / 2 / veces
        k += 1
    return out[:k * (n // 2)]


def _lpc(tramas, orden):
    n = tramas.shape[1]
    f = np.fft.rfft(tramas, 2 * n)
    r = np.fft.irfft(np.abs(f) ** 2)[:, :orden + 1]
    r[:, 0] = r[:, 0] * 1.0003 + 1e-9
    a = np.zeros((len(r), orden + 1))
    a[:, 0] = 1
    err = r[:, 0].copy()
    for i in range(1, orden + 1):
        k = -np.einsum("ij,ij->i", a[:, :i], r[:, i:0:-1]) / err
        b = a.copy()
        a[:, 1:i + 1] = b[:, 1:i + 1] + k[:, None] * b[:, i - 1::-1][:, :i] if i > 1 else k[:, None]
        err *= 1 - k * k
    return a, np.sqrt(np.maximum(err, 1e-12) / n)


def susurra(x, rng, vocales=0.75):
    """La misma boca, sin voz: se queda con la forma de cada sonido y cambia la cuerda vocal por aire. A 16 kHz."""
    n, salto, orden = 400, 80, 18
    x = np.concatenate([np.zeros(n), signal.lfilter([1, -0.95], 1, x), np.zeros(n)])
    w = np.hanning(n)
    idx = np.arange(0, len(x) - n, salto)
    tramas = x[idx[:, None] + np.arange(n)] * w
    a, g = _lpc(tramas, orden)
    corr = np.fft.irfft(np.abs(np.fft.rfft(tramas, 2 * n)) ** 2)[:, :n]
    sonoro = np.max(corr[:, 46:230], axis=1) / (corr[:, 0] + 1e-9) > 0.32
    sonoro = uniform_filter1d(sonoro.astype(float), 5)
    aire = rng.normal(size=len(x) + n)
    out = np.zeros(len(x))
    for j, i in enumerate(idx):
        y = signal.lfilter([g[j]], a[j], aire[i:i + n + 60])[60:]
        out[i:i + n] += w * (y * 5.2 * (vocales * sonoro[j] + (1 - sonoro[j]) * 0.6) + 0.55 * (1 - sonoro[j]) * x[i:i + n])
    out = signal.lfilter([1], [1, -0.55], out)
    out = sube(pasa(out[n:-n] * salto / n * 2, 260, sr=TTS))
    # el aire de arriba, que las voces de Windows no traen
    env = uniform_filter1d(np.abs(pasa(out, 3500)), seg(0.008))
    return out + 0.5 * pasa(rng.normal(size=len(out)), 7600, 14000) * env


def cinta(x, rng, lento=1.0, roto=1.0, bajo=280, alto=3600, satura=2.6):
    """Una grabación vieja: la voz baila, chisporrotea y se satura."""
    n = int(len(x) / lento)
    t = np.arange(n) / SR
    baile = 1 + 0.011 * roto * np.sin(2 * np.pi * 0.62 * t + rng.uniform(0, 6)) + 0.0035 * np.sin(2 * np.pi * 6.7 * t) \
        + 0.006 * roto * varia(rng, n, 2)
    y = dobla(x, lento * baile)
    y = pasa(y / (np.max(np.abs(y)) + 1e-9), bajo, alto, 3)
    y = np.tanh(satura * y) / np.tanh(satura)
    y *= 1 - 0.35 * roto * np.maximum(0, varia(rng, len(y), 5))
    antes, despues = seg(0.22), seg(0.3)
    y = np.concatenate([np.zeros(antes), y, np.zeros(despues)])
    siseo = pasa(rng.normal(size=len(y)), 1200, 7000) * 0.008
    chispas = np.zeros(len(y))
    donde = rng.integers(0, len(y), int(len(y) / SR * 26 * roto) + 1)
    chispas[donde] = rng.exponential(0.5, len(donde)) * rng.choice([-1, 1], len(donde))
    chispas = pasa(chispas, 900, 9000) * 0.55
    y += siseo + chispas
    # el botón: entra y se corta
    clic = np.exp(-np.arange(seg(0.03)) / seg(0.004)) * rng.normal(size=seg(0.03))
    y[:len(clic)] += pasa(clic, 200, 5000) * 0.5
    y[-len(clic):] += pasa(clic, 150, 3000) * 0.6
    return bordes(y, 0, 0.004)


def desplaza(x, hz):
    """Sube todas las frecuencias lo mismo: suena a emisora mal sintonizada."""
    a = signal.hilbert(x)
    return np.real(a * np.exp(2j * np.pi * hz * np.arange(len(x)) / SR))


def formantes(x, freqs, anchos, ganancias):
    out = np.zeros(len(x))
    for f, b, g in zip(freqs, anchos, ganancias):
        r = np.exp(-np.pi * b / SR)
        out += g * signal.lfilter([(1 - r) * 2], [1, -2 * r * np.cos(2 * np.pi * f / SR), r * r], x)
    return out


def ffmpeg():
    import imageio_ffmpeg
    return imageio_ffmpeg.get_ffmpeg_exe()


def tono(x, veces, boca=None):
    """Cambia el tono sin cambiar lo que dura; boca: cuánto cambia el tamaño de la cabeza."""
    raiz = f"rubberband=pitch={veces}:formant=preserved" if boca is None else f"rubberband=pitch={veces}"
    p = subprocess.run([ffmpeg(), "-v", "error", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-", "-af", raiz,
                        "-f", "f32le", "-"], input=x.astype(np.float32).tobytes(), capture_output=True, check=True)
    return np.frombuffer(p.stdout, np.float32).astype(float)


def guarda(ruta, x, calidad):
    """En ogg, siempre igual para el mismo sonido."""
    ruta = Path(ruta)
    ruta.parent.mkdir(parents=True, exist_ok=True)
    datos = (np.clip(x, -1, 1) * 32767).astype("<i2").tobytes()
    subprocess.run([ffmpeg(), "-v", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-", "-c:a", "libvorbis",
                    "-q:a", str(calidad), "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(ruta)],
                   input=datos, check=True)
