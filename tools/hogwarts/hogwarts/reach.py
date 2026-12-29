"""Por dónde anda de verdad un jugador dentro del juego. Más estricto que walk (que marca regiones y derrumbes):
alturas en píxeles (16 = 1 bloque), vallas y muros de bloque y medio, puertas de valla cerradas (el juego no deja
abrirlas), sin nadar ni trepar enredaderas, y solo cuenta donde además se puede volver al spawn."""
from collections import deque

PLAYER, JUMP = 29, 20       # alto del jugador y lo que sube de un salto
EMPTY = (0, 0, False, True)     # (desde, hasta, escalera, corta el paso) de la caja de colisión de una celda
FULL = (0, 16, False, True)
TALL = (0, 24, False, True)
FACE = {'NORTH': (0, -1), 'SOUTH': (0, 1), 'EAST': (1, 0), 'WEST': (-1, 0)}

_EMPTY = set('air cave_air void_air water bubble_column torch wall_torch soul_torch soul_wall_torch redstone_torch '
             'redstone_wall_torch redstone_wire tripwire tripwire_hook lever fire soul_fire cobweb short_grass grass '
             'tall_grass fern large_fern dead_bush seagrass tall_seagrass kelp kelp_plant sugar_cane sweet_berry_bush '
             'rail powered_rail detector_rail activator_rail nether_portal end_portal light lily_pad crimson_roots '
             'warped_roots nether_sprouts wheat carrots potatoes beetroots melon_stem pumpkin_stem '
             'attached_melon_stem attached_pumpkin_stem nether_wart bamboo_sapling poppy dandelion blue_orchid allium '
             'azure_bluet oxeye_daisy cornflower lily_of_the_valley wither_rose sunflower lilac rose_bush peony '
             'brown_mushroom red_mushroom crimson_fungus warped_fungus structure_void leaf_litter wildflowers '
             'pink_petals bush firefly_bush short_dry_grass tall_dry_grass cactus_flower hanging_roots '
             'pale_hanging_moss spore_blossom glow_lichen sculk_vein resin_clump torchflower pitcher_plant '
             'powder_snow frogspawn closed_eyeblossom open_eyeblossom vine twisting_vines twisting_vines_plant '
             'weeping_vines weeping_vines_plant cave_vines cave_vines_plant'.split())
_EMPTY_SUFFIX = ('_sign', '_banner', '_button', '_pressure_plate', '_sapling', '_coral', '_coral_fan', '_tulip',
                 '_wall_fan', '_torch')
_LOW = {'flower_pot': 6, 'cake': 8, 'campfire': 7, 'soul_campfire': 7, 'stonecutter': 9, 'daylight_detector': 6,
        'chest': 14, 'trapped_chest': 14, 'ender_chest': 14, 'enchanting_table': 12, 'end_portal_frame': 13,
        'brewing_stand': 14, 'conduit': 11, 'sea_pickle': 6, 'turtle_egg': 7, 'farmland': 15, 'dirt_path': 15,
        'soul_sand': 14, 'mud': 14, 'honey_block': 15, 'lectern': 14, 'repeater': 2, 'comparator': 2}


def shape(state: str) -> tuple:
    name, _, tail = state.partition('[')
    name = name.removeprefix('minecraft:')
    props = dict(p.split('=', 1) for p in tail.rstrip(']').split(',') if '=' in p)
    is_open = props.get('open') == 'true'
    if name in ('ladder', 'scaffolding'):
        return (0, 0, True, True)
    if name in _EMPTY or name.endswith(_EMPTY_SUFFIX):
        return EMPTY
    if name.endswith(('_fence', '_wall')):
        return TALL
    if name.endswith('_fence_gate'):
        return EMPTY if is_open else TALL
    if name.endswith('_door'):
        return FULL if name == 'iron_door' and not is_open else EMPTY
    if name.endswith('_trapdoor'):
        iron = name == 'iron_trapdoor'          # las demás se abren con clic: se pisan cerradas, pero no cortan
        if is_open:
            return EMPTY if iron else (0, 0, False, False)
        lo, hi = (13, 16) if props.get('half') == 'top' else (0, 3)
        return (lo, hi, False, iron)
    if name.endswith('_slab'):
        t = props.get('type', 'bottom')
        return (0, 8, False, True) if t == 'bottom' else (8, 16, False, True) if t == 'top' else FULL
    if name.endswith('_carpet'):
        return (0, 1, False, True)
    if name == 'snow':
        n = int(props.get('layers', 1))
        return EMPTY if n < 2 else (0, 2 * (n - 1), False, True)
    if name.endswith('_bed'):
        return (0, 9, False, True)
    if name.endswith(('_head', '_skull')) and name != 'piston_head':
        return (4, 12, False, True) if '_wall_' in name else (0, 8, False, True)
    if name.endswith('candle'):
        return (0, 6, False, True)
    if name.endswith('lantern') and name not in ('sea_lantern', 'jack_o_lantern'):
        return (1, 10, False, True) if props.get('hanging') == 'true' else (0, 9, False, True)
    if name in _LOW:
        return (0, _LOW[name], False, True)
    return FULL


class Grid:
    """Las formas de un volumen (x, y, z del schem), más lo que el plugin pone encima (extra) y lo que quita."""

    def __init__(self, vol, extra=None, cleared=()):
        self.data = vol.data
        self.h, self.l, self.w = vol.data.shape
        self.palette = [shape(s) for s in vol.palette]
        self.over = {tuple(k): shape(v) for k, v in (extra or {}).items()}
        for c in cleared:
            self.over[tuple(c)] = EMPTY

    def at(self, x, y, z):
        s = self.over.get((x, y, z))
        if s is None:
            if not (0 <= x < self.w and 0 <= y < self.h and 0 <= z < self.l):
                return EMPTY
            s = self.palette[self.data[y, z, x]]
        if not s[3] and self.at(x, y - 1, z)[2]:        # trampilla sobre una escalera: abierta, se trepa
            return (s[0], s[1], True, False)
        return s


class _Walk:
    def __init__(self, grid, box, floor_y, zone):
        self.g, self.box, self.floor, self.zone = grid, box, floor_y * 16, zone
        self.cache = {}

    def inside(self, x, z):
        x1, z1, x2, z2 = self.box
        return x1 <= x <= x2 and z1 <= z <= z2 and (self.zone is None or bool(self.zone[z, x]))

    def free(self, x, z, a, b):
        for cy in range((a >> 4) - 1, ((b - 1) >> 4) + 1):
            lo, hi, _, blocks = self.g.at(x, cy, z)
            if blocks and hi and cy * 16 + lo < b and cy * 16 + hi > a:
                return False
        return True

    def surfaces(self, x, z, sy):
        """Alturas donde estar de pie cuyo píxel cae en la sección sy (16 bloques)."""
        k = (x, z, sy)
        out = self.cache.get(k)
        if out is None:
            out = set()
            # el tope de la celda de debajo (o de un muro dos más abajo) puede caer en esta sección
            for cy in range(sy * 16 - 2, sy * 16 + 16):
                _, hi, ladder, _ = self.g.at(x, cy, z)
                if hi and (cy * 16 + hi) >> 8 == sy and self.free(x, z, cy * 16 + hi, cy * 16 + hi + PLAYER):
                    out.add(cy * 16 + hi)
                if ladder and cy >> 4 == sy and self.free(x, z, cy * 16, cy * 16 + PLAYER):
                    out.add(cy * 16)
            out = self.cache[k] = sorted(out)
        return out

    def moves(self, x, z, s):
        for nx, nz in ((x + 1, z), (x - 1, z), (x, z + 1), (x, z - 1)):
            if not self.inside(nx, nz):
                continue
            for sy in range((s + 1) >> 8, ((s + JUMP) >> 8) + 1):     # subir andando o saltando
                for t in self.surfaces(nx, nz, sy):
                    if s < t <= s + JUMP and self.free(x, z, s + PLAYER, t + PLAYER):
                        yield nx, nz, t
            sy = s >> 8                                               # seguir al mismo nivel o bajar
            while sy * 256 + 255 >= self.floor - 16:
                below = [t for t in self.surfaces(nx, nz, sy) if t <= s]
                if below:
                    t = below[-1]
                    if t >= self.floor and self.free(nx, nz, t, s + PLAYER):
                        yield nx, nz, t
                    break
                sy -= 1
        if self.g.at(x, s >> 4, z)[2] and self.free(x, z, s + 16, s + 16 + PLAYER):     # escaleras de mano
            yield x, z, s + 16
        if self.g.at(x, (s - 16) >> 4, z)[2] and s - 16 >= self.floor and self.free(x, z, s - 16, s - 16 + PLAYER):
            yield x, z, s - 16

    def node(self, x, y, z):
        """Los pies en la columna, a la altura más cercana a la celda y."""
        near = []
        for sy in {(y - 2) >> 4, y >> 4, (y + 2) >> 4}:
            near += self.surfaces(x, z, sy)
        return (x, z, min(near, key=lambda t: abs(t - y * 16))) if near else None


def explore(grid, starts, box, floor_y, zone=None) -> dict:
    """{(x, z): [alturas en px]} de donde se llega andando desde `starts` [(x, y, z)] y se puede volver.
    box = (x1, z1, x2, z2); floor_y = altura de caída (como fallY); zone = máscara [z, x] o None."""
    walk = _Walk(grid, box, floor_y, zone)
    roots = [n for n in (walk.node(*s[:3]) for s in starts) if n]
    seen = set(roots)
    q = deque(roots)
    back = {}
    while q:
        n = q.popleft()
        for m in walk.moves(*n):
            back.setdefault(m, []).append(n)
            if m not in seen:
                seen.add(m)
                q.append(m)
    ok = set(roots)
    q = deque(roots)
    while q:
        n = q.popleft()
        for m in back.get(n, ()):
            if m not in ok:
                ok.add(m)
                q.append(m)
    cols = {}
    for x, z, s in ok:
        cols.setdefault((x, z), []).append(s)
    return cols


def stands(cols, x, y, z) -> bool:
    """¿Se puede estar con los pies en la celda y (o sobre algo bajo que hay en la de debajo)?"""
    return any((y - 1) * 16 < s <= y * 16 + 16 for s in cols.get((x, z), ()))


def _blocked(grid, a, b) -> bool:
    d = [b[i] - a[i] for i in range(3)]
    n = int(sum(v * v for v in d) ** 0.5 / 0.08) + 1
    for k in range(1, n):
        p = [a[i] + d[i] * k / n for i in range(3)]
        x, y, z = int(p[0] // 1), int(p[1] // 1), int(p[2] // 1)
        lo, hi = grid.at(x, y, z)[:2]
        if hi and lo <= (p[1] - y) * 16 <= hi:
            return True
    return False


def page_reachable(grid, cols, front, facing) -> bool:
    """El marco cuelga en la celda `front` mirando a `facing`: hay pared detrás y desde algún sitio se le puede
    hacer clic (3 bloques de alcance, sin nada en medio)."""
    x, y, z = front
    fx, fz = FACE[facing]
    if grid.at(x - fx, y, z - fz)[1] < 16 or grid.at(x, y, z) == FULL:
        return False
    target = (x + 0.5 - fx * 0.42, y + 0.5, z + 0.5 - fz * 0.42)
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            for s in cols.get((x + dx, z + dz), ()):
                eye = (x + dx + 0.5, s / 16 + 1.62, z + dz + 0.5)
                if sum((eye[i] - target[i]) ** 2 for i in range(3)) <= 3.35 ** 2 and not _blocked(grid, eye, target):
                    return True
    return False


def battery_reachable(grid, cols, pos, floor_y) -> bool:
    """La pila cae desde `pos` hasta lo primero sólido; se recoge pasando a un bloque."""
    x, y, z = pos
    if grid.at(x, y, z) == FULL:
        return False
    rest = next((cy * 16 + hi for cy in range(y, max(floor_y - 2, y - 60), -1)
                 for hi in (grid.at(x, cy, z)[1],) if hi and cy * 16 + hi <= y * 16 + 3), None)
    if rest is None:
        return False
    return any(-8 <= rest - s <= 36 for dx in (-1, 0, 1) for dz in (-1, 0, 1) for s in cols.get((x + dx, z + dz), ()))
