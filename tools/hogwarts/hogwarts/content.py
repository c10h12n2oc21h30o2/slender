"""Contenido de cada sección (spawns, páginas, pilas, salida, tablón, notas, frases, sonidos y luces)
y compilación a src/main/resources/maps/hogwarts/secciones.json (coordenadas del schem).

Los ficheros data/contenido/<id>.json van en coordenadas ORIGINALES, como secciones_def.json."""
import json, os, random, sys
from collections import deque
import numpy as np
from . import reach as gamereach, sections, walk, signs as signs_mod
from .volume import Volume

HERE = os.path.dirname(__file__)
CONTENT_DIR = os.path.join(HERE, '..', 'data', 'contenido')
OX, OY, OZ = sections.OFFSET
FACES = {'NORTH': (0, -1), 'SOUTH': (0, 1), 'EAST': (1, 0), 'WEST': (-1, 0)}
CANDLE = 'minecraft:candle[candles=4,lit=true,waterlogged=false]'
CHECKS: dict = {}  # id → resultado de Context.check (lo usan los tests)


def sound_field(key: str) -> str:
    return key.upper().replace('.', '_')


def pos(p) -> str:
    return f'{int(p[0])},{int(p[1])},{int(p[2])}'


def loc(p) -> str:
    return f'{p[0] + 0.5},{float(p[1])},{p[2] + 0.5},{float(p[3]) if len(p) > 3 else 0.0}'


def conv(p):
    """Original → schem."""
    return [p[0] + OX, p[1] + OY, p[2] + OZ] + list(p[3:])


def load_content(sid: str):
    path = os.path.join(CONTENT_DIR, f'{sid}.json')
    if not os.path.exists(path):
        return None
    with open(path, encoding='utf-8') as f:
        return json.load(f)


def encode_cells(mask: np.ndarray) -> str:
    """Celdas de una máscara (Y, Z, X) como índices x + z*W + y*W*L ordenados, en diferencias varint y base64."""
    import base64
    H, L, W = mask.shape
    ys, zs, xs = np.nonzero(mask)
    idx = np.sort(xs.astype(np.int64) + zs * W + ys * W * L)
    out = bytearray()
    prev = 0
    for v in idx.tolist():
        d = v - prev
        prev = v
        while d >= 0x80:
            out.append((d & 0x7F) | 0x80)
            d >>= 7
        out.append(d)
    return base64.b64encode(bytes(out)).decode('ascii')


def decode_cells(text: str) -> list[int]:
    import base64
    out, cur, shift, acc = [], 0, 0, 0
    for b in base64.b64decode(text):
        acc |= (b & 0x7F) << shift
        if b & 0x80:
            shift += 7
            continue
        cur += acc
        out.append(cur)
        acc, shift = 0, 0
    return out


def pick_altar(floor: np.ndarray, air: np.ndarray, busy, spawn, region_reached: np.ndarray):
    """Caldero de LA NOCHE ENTERA: celda de suelo con las 8 de alrededor también de suelo, aire en ella y las dos de
    encima, a > 2 bloques de todo lo de `busy`, a ≥ 25 del spawn; la más cercana al centro de la zona alcanzada."""
    H, L, W = floor.shape
    ok = floor.copy()
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            sh = np.zeros_like(floor)
            sh[:, max(0, -dz):L - max(0, dz), max(0, -dx):W - max(0, dx)] = \
                floor[:, max(0, dz):L - max(0, -dz), max(0, dx):W - max(0, -dx)]
            ok &= sh
    up = np.zeros_like(air)
    up[:-1] = air[1:]
    up2 = np.zeros_like(air)
    up2[:-2] = air[2:]
    ok &= air & up & up2
    for bx, by, bz in busy:
        ok[max(0, by - 2):by + 3, max(0, bz - 2):bz + 3, max(0, bx - 2):bx + 3] = False
    ys, zs, xs = np.nonzero(ok)
    sx, _, sz = spawn
    far = (xs - sx) ** 2 + (zs - sz) ** 2 >= 25 ** 2
    ys, zs, xs = ys[far], zs[far], xs[far]
    if len(xs) == 0:
        raise ValueError('sin sitio para el caldero')
    ry, rz, rx = np.nonzero(region_reached)
    cy, cz, cx = ry.mean(), rz.mean(), rx.mean()
    i = int(np.argmin((xs - cx) ** 2 + (zs - cz) ** 2 + 4 * (ys - cy) ** 2))
    return int(xs[i]), int(ys[i]), int(zs[i])


LAKE_MARGIN = 10


def lake_zone(vol: Volume, margin: int = LAKE_MARGIN) -> np.ndarray:
    """Secciones al aire libre (Terrenos): columnas (Z, X) a ≤ margin bloques de tierra (lo de arriba no es agua ni
    aire). Más allá, en el lago, la corriente devuelve a los jugadores a la orilla."""
    from scipy import ndimage
    H, L, W = vol.data.shape
    names = vol.names()
    # la barrera del borde (contención del lago) no cuenta como tierra
    airy = np.array([n.split('[')[0] in AIRY + ('minecraft:barrier',) for n in names])
    wet = np.array([n.split('[')[0] in WET for n in names])
    top = np.full((L, W), -1)
    for y in range(H - 1, -1, -1):
        m = (top < 0) & ~airy[vol.data[y]]
        top[m] = y
    zz, xx = np.indices((L, W))
    land = (top >= 0) & ~wet[vol.data[np.maximum(top, 0), zz, xx]]
    return ndimage.distance_transform_edt(~land) <= margin


# ---------------------------------------------------------------- caminos de farolillos (1.11)

LANTERN = 'minecraft:soul_lantern[hanging=false,waterlogged=false]'
LANTERN_WET = 'minecraft:soul_lantern[hanging=false,waterlogged=true]'
LANTERN_EVERY = 14   # pasos entre farolillos
LANTERN_GAP = 8      # distancia mínima entre dos farolillos (los dos caminos comparten el principio)
SAFE_FALL = 3        # caída máxima que se admite en un camino marcado
WET_COST = 4         # cada paso por agua cuenta como 4 en tierra


def _snap(reached: np.ndarray, p, radius: int):
    """La celda alcanzada más cercana a p (x, y, z) a ≤ radius, o None."""
    x, y, z = p
    H, L, W = reached.shape
    if 0 <= y < H and 0 <= z < L and 0 <= x < W and reached[y, z, x]:
        return (x, y, z)
    y0, z0, x0 = max(0, y - radius), max(0, z - radius), max(0, x - radius)
    box = reached[y0:y + radius + 1, z0:z + radius + 1, x0:x + radius + 1]
    ys, zs, xs = np.nonzero(box)
    if len(xs) == 0:
        return None
    ys, zs, xs = ys + y0, zs + z0, xs + x0
    i = int(np.argmin((xs - x) ** 2 + (zs - z) ** 2 + 2 * (ys - y) ** 2))
    return int(xs[i]), int(ys[i]), int(zs[i])


def _moves(st, pas, climb, y, z, x, max_fall):
    """Pasos andando desde los pies (y, z, x), como walk.flood pero sin caídas de más de max_fall."""
    H, L, W = st.shape
    for dz, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        nz, nx = z + dz, x + dx
        if not (0 <= nz < L and 0 <= nx < W):
            continue
        if st[y, nz, nx]:
            yield y, nz, nx
            continue
        if y + 2 < H and st[y + 1, nz, nx] and pas[y + 2, z, x]:
            yield y + 1, nz, nx
            continue
        if y >= 1 and st[y - 1, nz, nx]:
            yield y - 1, nz, nx
            continue
        if y + 1 < H and pas[y, nz, nx] and pas[y + 1, nz, nx]:
            yy = y - 1
            while yy >= 0 and pas[yy, nz, nx] and not st[yy, nz, nx]:
                yy -= 1
            if yy >= 0 and st[yy, nz, nx] and y - yy <= max_fall:
                yield yy, nz, nx
    if climb[y, z, x]:
        if y + 1 < H and st[y + 1, z, x]:
            yield y + 1, z, x
        if y >= 1 and st[y - 1, z, x]:
            yield y - 1, z, x


def safe_path(vol: Volume, ctx: sections.Context, reached: np.ndarray, start, goal, max_fall: int = SAFE_FALL,
              wet_cost: int = WET_COST, radius: int = 4):
    """Camino andando más corto y seguro (A*) de start a goal (x, y, z), solo por celdas alcanzadas, sin trepar (es el
    camino que siguen los jugadores a oscuras), sin caídas de más de max_fall y evitando el agua. Lista de (x, y, z) o
    None si no hay."""
    import heapq
    st = walk.standable(vol, ctx.pas, climbing=False)
    a, b = _snap(reached & st, start, radius), _snap(reached & st, goal, radius)
    if a is None or b is None:
        return None
    climb = np.zeros_like(st)
    wet = wet_mask(vol)
    gx, gz = b[0], b[2]
    s0, target = (a[1], a[2], a[0]), (b[1], b[2], b[0])
    best, parent = {s0: 0}, {s0: None}
    heap = [(abs(a[0] - gx) + abs(a[2] - gz), 0, s0)]
    while heap:
        _, d, c = heapq.heappop(heap)
        if c == target:
            break
        if d > best[c]:
            continue
        for n in _moves(st, ctx.pas, climb, *c, max_fall):
            if not reached[n]:
                continue
            nd = d + (wet_cost if wet[n] else 1)
            if nd < best.get(n, 1 << 60):
                best[n], parent[n] = nd, c
                heapq.heappush(heap, (nd + abs(n[2] - gx) + abs(n[1] - gz), nd, n))
    if target not in parent:
        return None
    out, c = [], target
    while c is not None:
        out.append((int(c[2]), int(c[0]), int(c[1])))
        c = parent[c]
    return out[::-1]


# ---------------------------------------------------------------- zona jugable limitada (1.12)

def walk_steps(vol: Volume, ctx: sections.Context, reached: np.ndarray, start) -> np.ndarray:
    """Pasos andando (BFS, caídas de cualquier altura) desde start (x, y, z) a cada celda alcanzada; -1 si no se llega."""
    climb = walk.climbable(vol) & ctx.pas
    steps = np.full(reached.shape, -1, np.int32)
    x, y, z = start
    steps[y, z, x] = 0
    q = deque([(y, z, x)])
    H = reached.shape[0]
    while q:
        c = q.popleft()
        d = steps[c] + 1
        for n in _moves(ctx.st, ctx.pas, climb, *c, H):
            if reached[n] and steps[n] < 0:
                steps[n] = d
                q.append(n)
    return steps


def two_way_steps(vol: Volume, ctx: sections.Context, reached: np.ndarray, start, max_fall: int = SAFE_FALL) -> dict:
    """Celdas (y, z, x) a las que se llega andando desde start y desde las que se vuelve a start, por seco, sin trepar
    y sin caídas de más de max_fall: {celda: (pasos de ida, pasos de vuelta)} (1.12.6)."""
    wet = wet_mask(vol)
    ok = reached & ~wet
    noclimb = np.zeros_like(ctx.st)
    s0 = (start[1], start[2], start[0])
    go = {s0: 0}
    q = deque([s0])
    pred = {}
    while q:
        c = q.popleft()
        for n in _moves(ctx.st, ctx.pas, noclimb, *c, max_fall):
            if ok[n]:
                pred.setdefault(n, []).append(c)
                if n not in go:
                    go[n] = go[c] + 1
                    q.append(n)
    back = {s0: 0}
    q = deque([s0])
    while q:
        c = q.popleft()
        for m in pred.get(c, ()):
            if m not in back:
                back[m] = back[c] + 1
                q.append(m)
    return {k: (go[k], back[k]) for k in go if k in back}


def play_zone(vol: Volume, ctx: sections.Context, reached: np.ndarray, start, limit: int, routes=(), corridor: int = 6,
              margin: int = 3) -> np.ndarray:
    """Columnas (Z, X) jugables: las que tienen celdas a ≤ limit pasos de start, más un pasillo de `corridor` bloques a
    lo largo de cada camino de `routes`; cerradas, sin agujeros, con `margin` de holgura y de una pieza con start."""
    from scipy import ndimage
    steps = walk_steps(vol, ctx, reached, start)
    cols = ((steps >= 0) & (steps <= limit)).any(axis=0)
    cor = np.zeros_like(cols)
    for route in routes:
        for x, _, z in route:
            cor[z, x] = True
    if cor.any():
        cor = ndimage.binary_dilation(cor, iterations=corridor)
    zone = ndimage.binary_closing(cols | cor, iterations=4, border_value=0)
    zone = ndimage.binary_fill_holes(zone)
    zone = ndimage.binary_dilation(zone, iterations=margin)
    lab, _ = ndimage.label(zone)
    return lab == lab[start[2], start[0]]


# bloques sin la cara de arriba entera: un farolillo encima quedaría flotando
PARTIAL = ('_slab', '_stairs', '_pane', 'iron_bars', '_fence', '_wall', '_door', '_trapdoor', '_sign', '_banner',
           'leaves', 'chain', 'lantern', 'ladder', 'barrier', '_carpet', 'head', 'skull', 'lectern', 'cauldron', 'chest',
           'bed', 'anvil', 'brewing_stand', 'hopper', 'campfire', 'bell', 'flower_pot', 'end_rod', 'lightning_rod',
           'scaffolding', 'cobweb', 'candle', 'cake', 'grindstone', 'composter', 'potted_', 'dragon_egg',
           'enchanting_table', 'daylight_detector', 'stonecutter', 'snow', 'turtle_egg', 'sea_pickle',
           'pointed_dripstone', 'amethyst', 'decorated_pot', 'conduit', 'azalea', 'dripleaf', 'heavy_core',
           'piston_head', 'frogspawn', 'sniffer_egg', 'beacon', 'spawner')


def solid_top(state: str) -> bool:
    """¿Se puede poner algo encima sin que flote? Bloque macizo, seco y con la cara de arriba entera."""
    base = state.split('[')[0]
    if walk.is_passable(state) or base in WET or 'waterlogged=true' in state:
        return False
    return not any(k in base for k in PARTIAL) or 'type=top' in state or 'type=double' in state


def lanterns_along(vol: Volume, ctx: sections.Context, reached: np.ndarray, paths, busy, every: int = LANTERN_EVERY,
                   gap: int = LANTERN_GAP) -> list:
    """Farolillos a un lado de los caminos (a 1 o 2 bloques, a su altura o uno arriba o abajo): uno cada `every`
    pasos (el primero a medio tramo del inicio y otro al final), alcanzables, con suelo entero debajo, nunca sobre un
    camino, a > 1 bloque de `busy` y a ≥ gap entre sí.
    Mejor en seco; si en ese tramo no hay sitio (la boca anegada de la cueva), en agua quieta y anegado.
    Devuelve (x, y, z, estado)."""
    on = {p for path in paths for p in path}
    busy = [tuple(b) for b in busy]
    out = []
    H, L, W = reached.shape

    def spot(x, y, z, wet_ok):
        if (x, y, z) in on or not (0 <= x < W and 0 <= z < L and 1 <= y < H) or not reached[y, z, x]:
            return None
        here = vol.get(x, y, z)
        if here.split('[')[0] in AIRY:
            state = LANTERN
        elif wet_ok and here == 'minecraft:water[level=0]':
            state = LANTERN_WET
        else:
            return None
        if not solid_top(vol.get(x, y - 1, z)):
            return None
        if any(max(abs(bx - x), abs(by - y), abs(bz - z)) <= 1 for bx, by, bz in busy):
            return None
        if any((lx - x) ** 2 + (lz - z) ** 2 < gap * gap and abs(ly - y) < 4 for lx, ly, lz, _ in out):
            return None
        return state

    def place(path, m, wet_ok):
        n = len(path)
        for k in (0, 1, -1, 2, -2, 3, -3):
            i = m + k
            if not 0 <= i < n:
                continue
            x, y, z = path[i]
            px = path[min(i + 1, n - 1)][0] - path[max(i - 1, 0)][0]
            pz = path[min(i + 1, n - 1)][2] - path[max(i - 1, 0)][2]
            # pegado al camino antes que a 2; los lados (perpendiculares a la marcha) antes que delante y detrás; a su
            # altura antes que uno arriba o abajo (en una ladera a su altura hay roca o vacío)
            cands = [(dist, dx, dy, dz) for dist in (1, 2) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                     for dy in (0, 1, -1)]
            cands.sort(key=lambda c: (c[0], abs(c[1] * px + c[3] * pz), abs(c[2])))
            for dist, dx, dy, dz in cands:
                cell = (x + dx * dist, y + dy, z + dz * dist)
                state = spot(*cell, wet_ok)
                if state:
                    out.append((*cell, state))
                    return True
        return False

    for path in paths:
        n = len(path)
        marks = list(range(every // 2, n, every))
        if n >= 3 and (not marks or n - 3 - marks[-1] >= every // 2):
            marks.append(n - 3)
        for m in marks:
            if not place(path, m, False):
                place(path, m, True)
    return out


def _check_inside(sid: str, zone: np.ndarray, c: dict, spawns, gate) -> None:
    """Todo lo que se usa tiene que quedar dentro de la zona limitada."""
    pts = [('spawn', s[:3]) for s in spawns] + [('verja', g) for g in gate]
    pts += [('salida', conv(c['exit'][0:3])), ('salida', conv(c['exit'][3:6]))]
    for p in c['pages']:
        x, y, z = conv(p[:3])[:3]
        pts.append((f'página {p[4]}', (x + FACES[p[3]][0], y, z + FACES[p[3]][1])))
    pts += [('pila', conv(b)) for b in c['batteries']] + [('nota', conv(n['pos'])) for n in c['notes']]
    pts += [('vela', conv(l[:3])) for l in c['lights']] + [('sonido', conv(s[:3])) for s in c['sounds']]
    out = [(n, p[0] - OX, p[2] - OZ) for n, p in pts if not zone[p[2], p[0]]]
    if out:
        raise ValueError(f'{sid}: fuera de la zona: {out}')


def board_cells(at) -> list[tuple[int, int, int]]:
    """Las tablas del tablón que pone el plugin (Decor.board): 3×6 con un remate encima."""
    x, y, z = at
    return [(x, y + h, z + d) for h in (1, 2, 3) for d in range(6)] + [(x, y + 4, z + 2), (x, y + 4, z + 3)]


def ambient_glow(cells, air, busy, spacing: int = 7) -> list[tuple[int, int, int]]:
    """Dónde poner la luz ambiental (bloques de luz invisibles): encima de la cabeza (o a su altura) de casillas de
    suelo, cada vez que la más cercana queda a más de `spacing`. `air(x, y, z)` dice si ahí hay aire."""
    near: dict = {}
    out: list = []
    key = lambda x, y, z: (x // spacing, y // spacing, z // spacing)
    for x, y, z in sorted(cells, key=lambda c: (c[1], c[2], c[0])):
        bx, by, bz = key(x, y + 2, z)
        if any((x - a) ** 2 + (y + 2 - b) ** 2 + (z - c) ** 2 <= spacing ** 2
               for i in (-1, 0, 1) for j in (-1, 0, 1) for k in (-1, 0, 1)
               for a, b, c in near.get((bx + i, by + j, bz + k), ())):
            continue
        for spot in ((x, y + 2, z), (x, y + 1, z)):
            if air(*spot) and spot not in busy:
                near.setdefault(key(*spot), []).append(spot)
                out.append(spot)
                break
    return out


def game_reach(vol, c, spawns, gate, seal, lanterns, bounds, fall_y, zone):
    """(rejilla, columnas alcanzables con la verja cerrada, lista de lo que no se alcanza)."""
    extra = {(x, y, z): s for x, y, z, s in seal}
    extra.update({tuple(conv(l[:3])[:3]): l[3] for l in c['lights']})
    extra.update({tuple(l[:3]): l[3] for l in lanterns})
    if c.get('board'):
        extra.update({q: 'minecraft:dark_oak_planks' for q in board_cells(tuple(conv(c['board']['pos'])[:3]))})
    box = (bounds[0] - 1, bounds[1] - 1, bounds[2] + 1, bounds[3] + 1)
    starts = [tuple(s[:3]) for s in spawns]
    game = gamereach.Grid(vol, {**extra, **{tuple(g[:3]): c['gate_block'] for g in gate}})
    cols = gamereach.explore(game, starts, box, fall_y, zone)
    lost = []
    for p in c['pages']:
        x, y, z = conv(p[:3])[:3]
        if not gamereach.page_reachable(game, cols, (x + FACES[p[3]][0], y, z + FACES[p[3]][1]), p[3]):
            lost.append(f'página {p[4]} {p[:3]}')
    lost += [f'pila {b[:3]}' for b in c['batteries'] if not gamereach.battery_reachable(game, cols, conv(b)[:3], fall_y)]
    a, b = conv(c['exit'][0:3])[:3], conv(c['exit'][3:6])[:3]
    opened = gamereach.explore(gamereach.Grid(vol, extra, cleared=[tuple(g[:3]) for g in gate]), starts, box, fall_y, zone)
    if not any(gamereach.stands(opened, x, y, z) for x in range(a[0], b[0] + 1) for y in range(a[1], b[1] + 1)
               for z in range(a[2], b[2] + 1)):
        lost.append('la salida')
    return game, cols, lost


def compile_section(d: sections.SectionDef, c: dict, ctx: sections.Context, others) -> dict:
    gate = [tuple(conv(g)) for g in c['gate']]
    spawns = [conv(s) for s in c['spawns']]
    # las velas de la sección son suelo nuevo: los derrumbes se calculan con ellas puestas
    sctx = ctx.with_blocks([(*conv(l[:3])[:3], l[3]) for l in c['lights']])
    res = sctx.check(d, spawns=spawns, keep=frozenset(gate), others=others if d.rest else None)
    CHECKS[d.id] = res
    mask = res['reached_mask'] & res['region']
    ys, zs, xs = np.nonzero(mask)
    bounds = [int(xs.min()) - 3, int(zs.min()) - 3, int(xs.max()) + 3, int(zs.max()) + 3]
    e = c['exit']
    exit_ = [pos(conv(e[0:3])), pos(conv(e[3:6]))]
    for x, y, z in (conv(e[0:3])[:3], conv(e[3:6])[:3]):
        bounds = [min(bounds[0], x - 2), min(bounds[1], z - 2), max(bounds[2], x + 2), max(bounds[3], z + 2)]
    seal = sections.rubble(res['seal'], random.Random(1234))
    b = c.get('board')
    board = None
    if b:
        board = {'pos': pos(conv(b['pos'])), 'title': b['title'],
                 'places': [[n, x + OX, z + OZ] for n, x, z in b['places']]}
    lights = [conv(l[:3]) for l in c['lights']]
    wet = wet_mask(sctx.vol)
    floor_m = res['reached_mask'] & res['region'] & ~wet
    busy = [tuple(conv(b))[:3] for b in c['batteries']] + [tuple(sp[:3]) for sp in spawns] + list(gate)
    busy += [tuple(conv(n['pos']))[:3] for n in c['notes']] + [tuple(l[:3]) for l in lights] + [tuple(x[:3]) for x in seal]
    for p in c['pages']:
        wx, wy, wz = conv(p[:3])[:3]
        busy.append((wx + FACES[p[3]][0], wy, wz + FACES[p[3]][1]))
    # caminos marcados con farolillos de alma (1.11): del spawn a cada destino de 'paths'
    reach = res['reached_mask'] & res['region']
    routes = []
    for g in c.get('paths', []):
        r = safe_path(sctx.vol, sctx, reach, tuple(spawns[0][:3]), tuple(conv(g)[:3]))
        if r is None:
            raise ValueError(f'{d.id}: no hay camino seguro del spawn a {g}')
        routes.append(r)
    # zona (solo al aire libre): el lago, y con 'limit' (1.12) además ≤ limit pasos del spawn más el pasillo de los caminos
    zone = None
    if d.outdoor:
        zone = lake_zone(sctx.vol)
        if c.get('limit'):
            from scipy import ndimage
            zone = zone & play_zone(sctx.vol, sctx, reach, tuple(spawns[0][:3]), c['limit'], routes=routes)
            lab, _ = ndimage.label(zone)
            zone = lab == lab[spawns[0][2], spawns[0][0]]
            floor_m &= zone[None]   # Slender, el caldero y los baúles, solo dentro
            _check_inside(d.id, zone, c, spawns, gate)
    # el caldero puesto a mano en el contenido ('altar') manda sobre el automático; los farolillos no lo tapan
    altar = tuple(conv(c['altar'])[:3]) if c.get('altar') else None
    if altar:
        busy.append(altar)
    lanterns = []
    if routes:
        lanterns = lanterns_along(sctx.vol, sctx, reach, routes, busy)
        for x, y, z, _ in lanterns:
            floor_m[y, z, x] = False   # Slender no aparece dentro de un farolillo
        busy += [l[:3] for l in lanterns]
    # dentro del juego (1.15): páginas, pilas y salida a las que se llega andando y se vuelve, o no se compila; y
    # Slender, el caldero y los baúles solo en casillas así
    game, cols, lost = game_reach(sctx.vol, c, spawns, gate, seal, lanterns, bounds, int(ys.min()) - 6,
                                  None if zone is None else zone)
    res['game'] = (game, cols, lost)
    if lost:
        raise ValueError(f'{d.id}: no se alcanza en el juego: ' + '; '.join(lost))
    for y, z, x in zip(*np.nonzero(floor_m)):
        if not gamereach.stands(cols, int(x), int(y), int(z)):
            floor_m[y, z, x] = False
    if altar and not gamereach.stands(cols, *altar):
        raise ValueError(f'{d.id}: al caldero no se llega: {altar}')
    altar = altar or pick_altar(floor_m, air_mask(sctx.vol), busy, spawns[0][:3], res['reached_mask'] & res['region'])
    taken = {tuple(p[:3]) for p in busy} | {tuple(conv(p[:3])[:3]) for p in c['pages']} | {tuple(altar)}
    taken |= {(x + FACES[p[3]][0], y, z + FACES[p[3]][1]) for p in c['pages'] for x, y, z in [conv(p[:3])[:3]]}
    if c.get('board'):
        taken |= set(board_cells(tuple(conv(c['board']['pos'])[:3])))
    empty = sctx.vol.mask(lambda s: s == 'minecraft:air')
    glow = np.zeros_like(floor_m)
    for x, y, z in ambient_glow([(int(x), int(y), int(z)) for y, z, x in zip(*np.nonzero(floor_m))],
                                lambda x, y, z: y < empty.shape[0] and bool(empty[y, z, x]), taken):
        glow[y, z, x] = True
    return {
        'id': d.id, 'name': d.name, 'order': d.order, 'icon': d.icon, 'story': d.order,
        'bounds': bounds, 'fallY': int(ys.min()) - 6,
        'spawns': [loc(s) for s in spawns],
        'pages': [f'{pos(conv(p[:3]))}|{p[3]}|{p[4]}' for p in c['pages']],
        'batteries': [pos(conv(p)) for p in c['batteries']],
        'gate': [pos(g) for g in gate], 'gateBlock': c['gate_block'], 'exit': exit_,
        # celdas de la verja que estaban en agua: reja anegada al cerrar y agua al abrir
        'gateWet': [i for i, g in enumerate(gate) if wet[g[1], g[2], g[0]]],
        'seal': [[x, y, z, s] for x, y, z, s in seal],
        'board': board,
        'notes': [{'pos': pos(conv(n['pos'])), 'facing': n['facing'], 'lines': n['lines'], 'support': n['support']}
                  for n in c['notes']],
        'lights': [f'{pos(l)}|flicker' for l in lights],
        'lightBlocks': [[pos(conv(l[:3])), l[3]] for l in c['lights']],
        'sounds': [f'{pos(conv(s[:3]))}|{s[3]}|{s[4]}|{s[5]}|{s[6]}|{s[7]}' for s in c['sounds']],
        'phrases': c['phrases'],
        # pies alcanzables y secos (Director: Slender no aparece tras un derrumbe ni dentro de roca vaciada)
        'floor': encode_cells(floor_m),
        # luz ambiental (bloques de luz invisibles que pone el plugin)
        'glow': encode_cells(glow),
        # caldero de LA NOCHE ENTERA (celda de los pies)
        'altar': pos(altar),
        # zona del lago (solo al aire libre): columnas x + z·W; fuera, la corriente devuelve a la orilla
        **({'zone': encode_cells(zone[None])} if zone is not None else {}),
        # farolillos de alma de los caminos (solo si el contenido tiene 'paths')
        **({'lanterns': [[pos(l[:3]), l[3]] for l in lanterns]} if c.get('paths') else {}),
    }


def compile_all(vol: Volume, ctx: sections.Context = None) -> dict:
    ctx = ctx or sections.Context(vol)
    defs = sections.load_defs()
    others = ctx.indoor_union(defs)
    out = []
    for d in defs:
        c = load_content(d.id)
        if c is None:
            raise FileNotFoundError(f'falta data/contenido/{d.id}.json')
        out.append(compile_section(d, c, ctx, others))
    h, l, w = vol.data.shape
    return {'version': 1, 'size': [w, h, l], 'sections': out}


def write_all(vol: Volume, out_dir: str) -> None:
    if not all(load_content(d.id) for d in sections.load_defs()):
        print('secciones.json: falta contenido, no se escribe')
        return
    data = compile_all(vol)
    path = os.path.join(out_dir, 'maps', 'hogwarts', 'secciones.json')
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(data, f, ensure_ascii=False, separators=(',', ':'))
    print('secciones.json:', ', '.join(f"{s['id']}={len(s['pages'])}p/{len(s['seal'])}d" for s in data['sections']))


# ---------------------------------------------------------------- ayudas para escribir el contenido a mano

def _fps(points: np.ndarray, k: int, rng: random.Random, min_d: float = 0) -> list[int]:
    """Muestreo del punto más lejano: k índices repartidos."""
    if len(points) == 0:
        return []
    chosen = [rng.randrange(len(points))]
    d = np.linalg.norm(points - points[chosen[0]], axis=1)
    while len(chosen) < k:
        i = int(np.argmax(d))
        if d[i] <= min_d:
            break
        chosen.append(i)
        d = np.minimum(d, np.linalg.norm(points - points[i], axis=1))
    return chosen


NON_FULL = ('_slab', '_stairs', '_pane', 'iron_bars', '_fence', '_wall', '_door', '_trapdoor', '_sign', '_banner',
            'leaves', 'chain', 'lantern', 'ladder', 'barrier', '_carpet', 'head', 'skull', 'lectern', 'cauldron',
            'chest', 'bed', 'anvil', 'brewing_stand', 'hopper', 'campfire', 'bell', 'flower_pot', 'end_rod',
            'lightning_rod', 'scaffolding', 'cobweb', 'candle', 'cake', 'grindstone', 'composter', 'glass',
            'water', 'shulker', 'barrel', 'bookshelf', 'loom', 'blast_furnace', 'command', 'piston', 'observer',
            'dispenser', 'dropper', 'note_block', 'jukebox', 'crafting', 'furnace', 'smoker', 'beehive', 'enchanting',
            'potted_', 'dragon_egg', 'daylight_detector', 'stonecutter', 'snow', 'turtle_egg', 'sea_pickle',
            'pointed_dripstone', 'amethyst', 'decorated_pot', 'conduit', 'azalea', 'dripleaf', 'heavy_core', 'frogspawn',
            'sniffer_egg', 'beacon', 'spawner')
AIRY = ('minecraft:air', 'minecraft:cave_air')


def air_mask(vol: Volume) -> np.ndarray:
    return vol.mask(lambda st: st.split('[')[0] in AIRY)


WET = ('minecraft:water', 'minecraft:bubble_column', 'minecraft:kelp', 'minecraft:kelp_plant', 'minecraft:seagrass',
       'minecraft:tall_seagrass')


def wet_mask(vol: Volume) -> np.ndarray:
    """Celdas con agua (o bloques anegados): ahí no van pilas, velas ni notas."""
    return vol.mask(lambda st: st.split('[')[0] in WET or 'waterlogged=true' in st)


def dry_feet(vol: Volume, ctx: sections.Context, reached: np.ndarray) -> np.ndarray:
    """(x, y, z) alcanzables, de aire (no pisan un cartel ni una planta), con suelo debajo y sin agua en los pies
    ni en la cabeza."""
    wet = wet_mask(vol)
    air = vol.mask(lambda st: st.split('[')[0] in ('minecraft:air', 'minecraft:cave_air'))
    ys, zs, xs = np.nonzero(reached)
    ok = ~ctx.pas[ys - 1, zs, xs] & air[ys, zs, xs] & ~wet[np.minimum(ys + 1, wet.shape[0] - 1), zs, xs]
    return np.c_[xs[ok], ys[ok], zs[ok]]


def wall_candidates(vol: Volume, ctx: sections.Context, reached: np.ndarray):
    """(x, y, z, cara) de paredes macizas con aire delante a la altura de los ojos y suelo alcanzable debajo."""
    full = vol.mask(lambda s: not any(k in s for k in NON_FULL)) & ~ctx.pas
    air = air_mask(vol)
    out = []
    feet = reached
    for f, (dx, dz) in FACES.items():
        H, L, W = full.shape
        ys, zs, xs = np.nonzero(full)
        fx, fz = xs + dx, zs + dz
        ok = (fx >= 0) & (fx < W) & (fz >= 0) & (fz < L) & (ys >= 1)
        ys, zs, xs, fx, fz = ys[ok], zs[ok], xs[ok], fx[ok], fz[ok]
        ok = ctx.pas[ys, fz, fx] & feet[ys - 1, fz, fx] & air[ys, fz, fx]
        for y, z, x in zip(ys[ok], zs[ok], xs[ok]):
            out.append((int(x), int(y), int(z), f))
    return out


def sign_labels(vol: Volume):
    """Carteles traducidos (posición schem, nombre de sala)."""
    from . import extras
    path = os.path.join(HERE, '..', '..', '..', 'src', 'main', 'resources', 'maps', 'hogwarts', 'extra.json.gz')
    data = extras.read(path)
    out = []
    for s in data['signs']:
        text = ' '.join(l.strip() for l in s['lines'] if l.strip() and not set(l.strip()) <= set('<->|IV '))
        if text:
            out.append((s['pos'], text))
    return out


def propose(sid: str, vol: Volume, ctx: sections.Context, seed: int = 7) -> dict:
    """Propuesta de contenido (coordenadas originales) para editar a mano."""
    defs = {d.id: d for d in sections.load_defs()}
    d = defs[sid]
    others = ctx.indoor_union(defs.values()) if d.rest else None
    res = ctx.check(d, others=others)
    reached = res['reached_mask'] & res['region']
    rng = random.Random(seed)
    labels = sign_labels(vol)
    lab_pos = np.array([p for p, _ in labels])
    cands = wall_candidates(vol, ctx, reached)
    named = []
    for x, y, z, f in cands:
        dd = np.abs(lab_pos - np.array([x, y, z])).max(axis=1)
        j = int(np.argmin(dd))
        if dd[j] <= 6:
            named.append((x, y, z, f, labels[j][1]))
    pts = np.array([[x, y * 2, z] for x, y, z, _, _ in named], float)
    pick = _fps(pts, 40, rng, 6)
    seen_l, pages = set(), []
    for i in pick:
        x, y, z, f, lab = named[i]
        if lab in seen_l:
            continue
        seen_l.add(lab)
        pages.append([x - OX, y - OY, z - OZ, f, lab[:40]])
        if len(pages) == 14:
            break
    feet = dry_feet(vol, ctx, reached)
    bat = [feet[i] for i in _fps(feet.astype(float) * [1, 2, 1], 10, rng, 5)]
    lig = [feet[i] for i in _fps(feet.astype(float) * [1, 2, 1], 10, random.Random(seed + 1), 5)]
    sx, sy, sz = res['starts'][0]
    near = feet[np.argsort(np.abs(feet - [sx, sy, sz]).sum(axis=1))]
    spawns = []
    air = air_mask(vol)
    for x, y, z in near:
        if not (air[y, z, x] and air[y + 1, z, x]):
            continue
        if all(abs(x - a) + abs(z - c) >= 2 for a, _, c, _ in spawns) and abs(y - sy) <= 1:
            spawns.append([int(x), int(y), int(z), 0])
        if len(spawns) == 4:
            break
    notes = []
    wet = wet_mask(vol)
    cands = [(x, y, z, f) for x, y, z, f in cands
             if not wet[y, z + FACES[f][1], x + FACES[f][0]] and not wet[y - 1, z + FACES[f][1], x + FACES[f][0]]]
    for i in _fps(np.array([[x, y * 2, z] for x, y, z, _ in cands], float), 3, random.Random(seed + 2), 6):
        x, y, z, f = cands[i]
        dx, dz = FACES[f]
        notes.append({'pos': [x + dx - OX, y - OY, z + dz - OZ], 'facing': f, 'lines': ['', '', '', ''],
                      'support': vol.get(x, y, z)})
    return {'spawns': [[x - OX, y - OY, z - OZ, yaw] for x, y, z, yaw in spawns],
            'pages': pages,
            'batteries': [[int(x) - OX, int(y) - OY, int(z) - OZ] for x, y, z in bat],
            'lights': [[int(x) - OX, int(y) - OY, int(z) - OZ, CANDLE] for x, y, z in lig],
            'notes': notes}


def seal_clusters(res: dict, top: int = 25):
    """Grupos de celdas de derrumbe (huecos tapados): candidatos a salida/gate."""
    cells = set(res['seal'])
    seen, out = set(), []
    for c in res['seal']:
        if c in seen:
            continue
        comp, q = [], deque([c])
        seen.add(c)
        while q:
            x, y, z = q.popleft()
            comp.append((x, y, z))
            for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                n = (x + dx, y + dy, z + dz)
                if n in cells and n not in seen:
                    seen.add(n)
                    q.append(n)
        out.append(comp)
    out.sort(key=len)
    return out


def exit_zone(ctx: sections.Context, d: sections.SectionDef, gate: list, spawns: list, others=None, reach: int = 5):
    """Caja de salida justo detrás del gate (coordenadas schem): lo que se alcanza al abrirlo, fuera de la región."""
    res = ctx.check(d, spawns=spawns, keep=frozenset(gate), others=others)
    blocked = np.zeros_like(res['region'])
    for x, y, z in res['seal']:
        blocked[y, z, x] = True
    r = walk.flood(ctx.vol, ctx.st, [tuple(spawns[0][:3])], blocked)
    g = np.array(gate)
    gx, gy, gz = g.mean(0)
    ys, zs, xs = np.nonzero(r & ~res['region'])
    near = (np.abs(xs - gx) <= reach) & (np.abs(zs - gz) <= reach) & (np.abs(ys - gy) <= reach)
    if not near.any():
        return None
    xs, ys, zs = xs[near], ys[near], zs[near]
    return [int(xs.min()), int(ys.min()), int(zs.min()), int(xs.max()), int(ys.max()) + 2, int(zs.max())]


def find_board(ctx: sections.Context, reached: np.ndarray, start, radius: int = 25, strict: bool = True):
    """Pared al este de un pasillo donde cabe el tablón (6 de ancho en z, 4 de alto): (x, y, z) schem o None."""
    sx, sy, sz = start
    best = None
    for y in range(sy - 2, sy + 3):
        for x in range(sx - radius, sx + radius):
            for z in range(sz - radius, sz + radius):
                ok = True
                for dz in range(6):
                    if not reached[y + 1, z + dz, x - 1]:
                        ok = False
                        break
                    for dy in range(1, 5):
                        if not ctx.pas[y + dy, z + dz, x - 1]:
                            ok = False
                            break
                    for dy in range(1, 4):
                        if strict and ctx.pas[y + dy, z + dz, x]:
                            ok = False
                            break
                        if not strict and reached[y + dy, z + dz, x]:
                            ok = False
                            break
                    if not ok:
                        break
                if ok and not strict and not reached[y + 1, z:z + 6, x - 1].all():
                    ok = False
                if ok:
                    d = abs(x - sx) + abs(z - sz) + abs(y - sy)
                    if best is None or d < best[0]:
                        best = (d, (x, y, z))
    if best is None and strict:
        return find_board(ctx, reached, start, radius, strict=False)
    return best[1] if best else None
