import json, os
import numpy as np
import pytest
from conftest import needs_world, needs_volume, load_volume, REGION
from hogwarts import content, sections, walk, registry, reach as gamereach
from hogwarts.volume import Volume

DATA = os.path.join(os.path.dirname(__file__), '..', 'data')
FACE = {'NORTH': (0, -1), 'SOUTH': (0, 1), 'EAST': (1, 0), 'WEST': (-1, 0)}
NON_FULL = ('_slab', '_stairs', '_pane', 'iron_bars', '_fence', '_wall', 'glass_pane', '_door', '_trapdoor', '_sign',
            '_banner', 'leaves', 'chain', 'lantern', 'ladder', 'barrier', '_carpet', 'head', 'skull', 'lectern',
            'cauldron', 'chest', 'bed', 'anvil', 'brewing_stand', 'hopper', 'campfire', 'bell', 'flower_pot',
            'end_rod', 'lightning_rod', 'scaffolding', 'cobweb', 'candle', 'cake', 'grindstone', 'composter',
            'potted_', 'dragon_egg', 'enchanting_table', 'daylight_detector', 'stonecutter', 'snow', 'turtle_egg',
            'sea_pickle', 'pointed_dripstone', 'amethyst', 'decorated_pot', 'conduit', 'azalea', 'dripleaf',
            'heavy_core', 'piston_head', 'frogspawn', 'sniffer_egg', 'beacon', 'spawner')

def test_sound_field():
    assert content.sound_field('block.bell.use') == 'BLOCK_BELL_USE'

def test_fmt_helpers():
    assert content.pos([1, 2, 3]) == '1,2,3'
    assert content.loc([1, 2, 3, 90]) == '1.5,2.0,3.5,90.0'


# ---------------------------------------------------------------- caminos de farolillos (1.11)

def _ground(width, length, height=8):
    vol = Volume.empty(width, height, length)
    for x in range(width):
        for z in range(length):
            vol.set(x, 0, z, 'minecraft:stone')
    return vol


def test_safe_path_and_lanterns_on_a_strip():
    vol = _ground(24, 5)
    ctx = sections.Context(vol)
    reached = walk.flood(vol, ctx.st, [(1, 1, 2)])
    path = content.safe_path(vol, ctx, reached, (1, 1, 2), (22, 1, 2))
    assert path[0] == (1, 1, 2) and path[-1] == (22, 1, 2)
    assert len(path) == 22
    lan = content.lanterns_along(vol, ctx, reached, [path], busy=[], every=6, gap=4)
    assert lan and not {l[:3] for l in lan} & set(path)
    for x, y, z, state in lan:
        assert y == 1 and abs(z - 2) == 1, (x, y, z)    # a un lado del camino, nunca encima
        assert state == content.LANTERN
    xs = sorted(l[0] for l in lan)
    assert all(b - a >= 4 for a, b in zip(xs, xs[1:])), xs
    assert xs[0] <= 4 and xs[-1] >= 18, xs              # empieza cerca del spawn y marca el final


def test_safe_path_avoids_big_falls():
    """Una repisa a 5 bloques que solo baja de un salto: flood llega, el camino seguro no."""
    vol = _ground(12, 3, 10)
    for x in range(4):
        for z in range(3):
            for y in range(1, 6):
                vol.set(x, y, z, 'minecraft:stone')
    ctx = sections.Context(vol)
    reached = walk.flood(vol, ctx.st, [(1, 6, 1)])
    assert reached[1, 1, 8]
    assert content.safe_path(vol, ctx, reached, (1, 6, 1), (8, 1, 1)) is None


def test_safe_path_prefers_dry_ground():
    """Un charco en línea recta y un rodeo seco un poco más largo: va por lo seco."""
    vol = _ground(16, 7)
    for x in range(4, 12):
        for z in range(0, 5):
            vol.set(x, 0, z, 'minecraft:stone')
            vol.set(x, 1, z, 'minecraft:water[level=0]')
    ctx = sections.Context(vol)
    reached = walk.flood(vol, ctx.st, [(1, 1, 2)])
    path = content.safe_path(vol, ctx, reached, (1, 1, 2), (14, 1, 2))
    assert path and not any('water' in vol.get(*p) for p in path), path


def test_safe_path_does_not_climb():
    """Un camino marcado no trepa: aunque las enredaderas sean el atajo, va por la escalera."""
    vol = _ground(24, 7, 12)
    for x in range(14, 24):                 # una meseta a 4 de altura
        for z in range(7):
            for y in range(1, 5):
                vol.set(x, y, z, 'minecraft:stone')
    for y in range(1, 6):                   # enredaderas en la pared, en línea recta
        vol.set(13, y, 2, 'minecraft:vine[east=true]')
    for i, x in enumerate(range(10, 14)):   # escalera de bloques, a un lado
        for y in range(1, i + 2):
            vol.set(x, y, 5, 'minecraft:stone')
    ctx = sections.Context(vol)
    reached = walk.flood(vol, ctx.st, [(1, 1, 2)])
    path = content.safe_path(vol, ctx, reached, (1, 1, 2), (22, 5, 2))
    assert path, 'hay escalera: tiene que haber camino'
    assert not any('vine' in vol.get(*p) for p in path), path
    assert any(z == 5 for _, _, z in path), path


def test_lanterns_floor_must_be_whole():
    """Encima de una losa de abajo el farolillo flotaría: ahí no."""
    vol = _ground(24, 5)
    for x in range(24):
        for z in range(5):
            if z != 2 or x in (0, 23):
                vol.set(x, 0, z, 'minecraft:stone_slab[type=bottom,waterlogged=false]')
    ctx = sections.Context(vol)
    reached = walk.flood(vol, ctx.st, [(1, 1, 2)])
    path = content.safe_path(vol, ctx, reached, (1, 1, 2), (22, 1, 2))
    assert content.lanterns_along(vol, ctx, reached, [path], busy=[], every=6, gap=4) == []


def test_flooded_end_gets_a_waterlogged_lantern():
    """La boca de la cueva está anegada: sin sitio seco cerca, el último farolillo va en agua quieta."""
    vol = _ground(24, 5)
    for x in range(15, 24):
        for z in range(5):
            vol.set(x, 1, z, 'minecraft:water[level=0]')
    ctx = sections.Context(vol)
    reached = walk.flood(vol, ctx.st, [(1, 1, 2)])
    path = content.safe_path(vol, ctx, reached, (1, 1, 2), (22, 1, 2))
    lan = content.lanterns_along(vol, ctx, reached, [path], busy=[], every=6, gap=4)
    dry = [l for l in lan if l[3] == content.LANTERN]
    wet = [l for l in lan if l[3] == content.LANTERN_WET]
    assert dry and all(l[0] < 15 for l in dry)
    assert wet and max(l[0] for l in wet) >= 18, lan
    assert all(vol.get(*l[:3]) == 'minecraft:water[level=0]' for l in wet)


def test_lanterns_on_a_hillside():
    """Camino por una ladera: a su altura hay roca (arriba) o vacío (abajo); el farolillo va un bloque más arriba."""
    vol = Volume.empty(24, 8, 5)
    for x in range(24):
        vol.set(x, 0, 0, 'minecraft:stone')
        vol.set(x, 0, 1, 'minecraft:stone')
        for y in range(2):
            vol.set(x, y, 2, 'minecraft:stone')
        for z in (3, 4):
            for y in range(3):
                vol.set(x, y, z, 'minecraft:stone')
    ctx = sections.Context(vol)
    reached = walk.flood(vol, ctx.st, [(1, 2, 2)])
    path = content.safe_path(vol, ctx, reached, (1, 2, 2), (22, 2, 2))
    assert all(p[1:] == (2, 2) for p in path), path
    lan = content.lanterns_along(vol, ctx, reached, [path], busy=[], every=6, gap=4)
    assert len(lan) >= 3, lan
    assert all(l[1:3] == (3, 3) for l in lan), lan


def test_play_zone_limit_and_corridor():
    """Zona jugable (1.12): lo que está a ≤ limit pasos del spawn más un pasillo a lo largo de los caminos."""
    vol = _ground(80, 31)
    ctx = sections.Context(vol)
    reached = walk.flood(vol, ctx.st, [(2, 1, 15)])
    route = content.safe_path(vol, ctx, reached, (2, 1, 15), (77, 1, 15))
    steps = content.walk_steps(vol, ctx, reached, (2, 1, 15))
    assert steps[1, 15, 2] == 0 and steps[1, 15, 12] == 10 and steps[1, 5, 8] == 16
    z = content.play_zone(vol, ctx, reached, (2, 1, 15), 20, routes=[route])
    assert z.shape == (31, 80)
    assert z[15, 2] and z[5, 8] and z[15, 18]          # dentro del límite
    assert z[15, 60] and z[15, 77]                      # el pasillo hasta el final del camino
    assert not z[0, 60] and not z[30, 45]               # lejos del límite y del pasillo
    bare = content.play_zone(vol, ctx, reached, (2, 1, 15), 20)
    assert bare[15, 2] and not bare[15, 60]


def test_lanterns_keep_off_busy_cells():
    vol = _ground(24, 5)
    ctx = sections.Context(vol)
    reached = walk.flood(vol, ctx.st, [(1, 1, 2)])
    path = content.safe_path(vol, ctx, reached, (1, 1, 2), (22, 1, 2))
    busy = [(x, 1, z) for x in range(0, 12) for z in (1, 3)]
    lan = content.lanterns_along(vol, ctx, reached, [path], busy=busy, every=6, gap=4)
    for x, y, z, _ in lan:
        assert all(max(abs(bx - x), abs(by - y), abs(bz - z)) > 1 for bx, by, bz in busy), (x, y, z)

@pytest.fixture(scope='module')
def built():
    vol = load_volume()
    ctx = sections.Context(vol)
    data = content.compile_all(vol, ctx)
    return vol, ctx, data

def S(data):
    return {s['id']: s for s in data['sections']}

def p3(s):
    return tuple(int(float(v)) for v in s.split('|')[0].split(',')[:3])

@needs_volume
def test_counts(built):
    _, _, data = built
    assert len(data['sections']) == 7
    for s in data['sections']:
        assert (8 if s['id'] == 'hw_terrenos' else 12) <= len(s['pages']) <= 16, s['id']
        assert len(s['batteries']) >= 8, s['id']
        assert 3 <= len(s['spawns']) <= 4, s['id']
        assert 2 <= len(s['notes']) <= 3, s['id']
        assert len(s['phrases']) == 10, s['id']
        assert 4 <= len(s['sounds']) <= 8, s['id']
        assert 8 <= len(s['lights']) <= 12, s['id']
        assert s['gate'] and len(s['exit']) == 2, s['id']

@needs_volume
def test_page_walls(built):
    vol, ctx, data = built
    for s in data['sections']:
        res = content.CHECKS[s['id']]
        for pg in s['pages']:
            (x, y, z), f = p3(pg), pg.split('|')[1]
            wall = vol.get(x, y, z)
            assert not ctx.pas[y, z, x] and not any(k in wall for k in NON_FULL), (s['id'], pg, wall)
            dx, dz = FACE[f]
            assert ctx.pas[y, z + dz, x + dx], (s['id'], pg, 'delante no hay aire')
            # se llega a la página: pies delante (en esa celda o justo debajo) o en una celda de al lado
            # (se coge con clic desde ahí; p. ej. si debajo hay una vela)
            r = res['reached_mask']
            fx, fz = x + dx, z + dz
            near = [(fx + a, fz + b) for a, b in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1))]
            assert any(r[yy, zz, xx] for xx, zz in near for yy in (y, y - 1)), (s['id'], pg, 'delante no se llega')

@needs_volume
def test_spawns_batteries_standable(built):
    vol, ctx, data = built
    for s in data['sections']:
        res = content.CHECKS[s['id']]
        sealed = {tuple(c[:3]) for c in s['seal']} | {p3(g) for g in s['gate']}
        for sp in s['spawns'] + s['batteries']:
            x, y, z = p3(sp)
            assert res['reached_mask'][y, z, x], (s['id'], sp)
            assert (x, y, z) not in sealed and (x, y + 1, z) not in sealed, (s['id'], sp)

@needs_volume
def test_reachable_exit_with_gate_open(built):
    vol, ctx, data = built
    for s in data['sections']:
        res = content.CHECKS[s['id']]
        blocked = np.zeros_like(ctx.st)
        for c in s['seal']:
            blocked[c[1], c[2], c[0]] = True
        r = walk.flood(vol, ctx.st, [p3(s['spawns'][0])], blocked)
        (x1, y1, z1), (x2, y2, z2) = (p3(e) for e in s['exit'])
        box = r[min(y1, y2):max(y1, y2) + 1, min(z1, z2):max(z1, z2) + 1, min(x1, x2):max(x1, x2) + 1]
        assert box.any(), (s['id'], 'no se llega a la salida con el gate abierto')

@needs_volume
def test_note_lines(built):
    _, _, data = built
    for s in data['sections']:
        for n in s['notes']:
            assert len(n['lines']) == 4 and all(len(l) <= 15 for l in n['lines']), n

@needs_volume
def test_sounds_exist(built):
    _, _, data = built
    fields = {content.sound_field(k) for k in registry.load_sounds(os.path.join(DATA, 'sounds_26.3.json'))}
    for s in data['sections']:
        for z in s['sounds']:
            assert z.split('|')[2] in fields, z

@needs_volume
def test_lights_lightable(built):
    _, _, data = built
    for s in data['sections']:
        lp = {l.split('|')[0] for l in s['lights']}
        for p, state in s['lightBlocks']:
            base = state.split('[')[0]
            assert base in ('minecraft:candle', 'minecraft:redstone_lamp', 'minecraft:campfire', 'minecraft:copper_bulb')
            assert 'lit=true' in state and p in lp

@needs_volume
def test_board_names_fit(built):
    _, _, data = built
    for s in data['sections']:
        if s['board']:
            assert all(len(p[0]) <= 13 for p in s['board']['places']), s['id']
            assert all(len(t) <= 15 for t in s['board']['title'])


OPP = {'NORTH': 'SOUTH', 'SOUTH': 'NORTH', 'EAST': 'WEST', 'WEST': 'EAST'}

def placed(vol, s):
    """Copia del volumen con lo que pone HogwartsBuilder: derrumbes, verja cerrada, velas, notas y aire de páginas."""
    v = Volume(vol.data.copy(), vol.palette)
    for x, y, z, st in s['seal']:
        v.set(x, y, z, st)
    for g in s['gate']:
        x, y, z = p3(g)
        v.set(x, y, z, s['gateBlock'])
    for p, st in s['lightBlocks']:
        x, y, z = p3(p)
        v.set(x, y, z, st)
    for n in s['notes']:
        x, y, z = p3(n['pos'])
        dx, dz = FACE[OPP[n['facing']]]
        v.set(x + dx, y, z + dz, n['support'])
        v.set(x, y, z, 'minecraft:oak_wall_sign[facing=%s]' % n['facing'].lower())
    for pg in s['pages']:
        (x, y, z), f = p3(pg), pg.split('|')[1]
        dx, dz = FACE[f]
        v.set(x + dx, y, z + dz, 'minecraft:air')
    if s.get('board'):
        for x, y, z in content.board_cells(p3(s['board']['pos'])):
            v.set(x, y, z, 'minecraft:dark_oak_planks')
    return v

@needs_volume
def test_sealed_with_real_blocks(built):
    """Con los bloques tal cual quedan en el mundo, desde los spawns no se sale de la sección (sin máscara 'blocked')."""
    vol, ctx, data = built
    for s in data['sections']:
        res = content.CHECKS[s['id']]
        v = placed(vol, s)
        pas = walk.passable(v)
        st = walk.standable(v, pas)
        r = walk.flood(v, st, [p3(sp) for sp in s['spawns']])
        leak = int((r & ~res['region']).sum())
        assert leak == 0, (s['id'], leak)
        # con la verja abierta (aire, como en la huida) se llega a la salida
        for g in s['gate']:
            x, y, z = p3(g)
            v.set(x, y, z, 'minecraft:air')
        pas = walk.passable(v)
        st = walk.standable(v, pas)
        r = walk.flood(v, st, [p3(s['spawns'][0])])
        (x1, y1, z1), (x2, y2, z2) = (p3(e) for e in s['exit'])
        box = r[min(y1, y2):max(y1, y2) + 1, min(z1, z2):max(z1, z2) + 1, min(x1, x2):max(x1, x2) + 1]
        assert box.any(), (s['id'], 'no se llega a la salida con la verja abierta')

WET = ('minecraft:water', 'minecraft:bubble_column', 'minecraft:kelp', 'minecraft:kelp_plant', 'minecraft:seagrass',
       'minecraft:tall_seagrass')

def wet(state):
    return state.split('[')[0] in WET or 'waterlogged=true' in state

@needs_volume
def test_content_not_underwater(built):
    """Pilas, velas y notas en seco: una pila en el fondo del lago sube flotando y una nota no se lee."""
    vol, _, data = built
    for s in data['sections']:
        for b in s['batteries']:
            x, y, z = p3(b)
            assert not wet(vol.get(x, y, z)) and not wet(vol.get(x, y + 1, z)), (s['id'], 'pila', b, vol.get(x, y, z))
        for p, _st in s['lightBlocks']:
            x, y, z = p3(p)
            assert not wet(vol.get(x, y, z)), (s['id'], 'vela', p)
        for n in s['notes']:
            x, y, z = p3(n['pos'])
            assert not wet(vol.get(x, y, z)), (s['id'], 'nota', n['pos'])

@needs_volume
def test_floor_for_slender(built):
    """'floor' = celdas de pies alcanzables y secas de la sección: Slender solo aparece ahí (no tras un derrumbe ni
    dentro de la roca vaciada)."""
    vol, ctx, data = built
    H, L, W = vol.data.shape
    for s in data['sections']:
        floor = content.decode_cells(s['floor'])
        assert len(floor) > 1000, s['id']
        cells = {(i % W, i // (W * L), (i // W) % L) for i in floor}
        for sp in s['spawns']:
            assert p3(sp) in cells, (s['id'], sp)
        assert not cells & {tuple(c[:3]) for c in s['seal']}, s['id']
        assert not any(wet(vol.get(x, y, z)) for x, y, z in cells), s['id']
        assert list(floor) == sorted(floor)

def test_cells_codec_roundtrip():
    m = np.zeros((4, 5, 6), bool)
    m[1, 2, 3] = m[3, 4, 5] = m[0, 0, 0] = True
    enc = content.encode_cells(m)
    assert content.decode_cells(enc) == [0, 3 + 2 * 6 + 1 * 6 * 5, 5 + 4 * 6 + 3 * 6 * 5]

def test_phrases_unique_across_sections():
    """En LA NOCHE ENTERA se juegan las 7 seguidas: ninguna frase de página se repite entre secciones."""
    seen = {}
    for d in sections.load_defs():
        for ph in content.load_content(d.id)['phrases']:
            assert ph not in seen, (ph, seen.get(ph), d.id)
            seen[ph] = d.id


AIRY = ('minecraft:air', 'minecraft:cave_air')

@needs_volume
def test_page_front_is_air(built):
    """Delante de la página solo hay aire: el plugin la vacía y si no se llevaría media puerta, una escalera…"""
    vol, _, data = built
    for s in data['sections']:
        for pg in s['pages']:
            (x, y, z), f = p3(pg), pg.split('|')[1]
            dx, dz = FACE[f]
            assert vol.get(x + dx, y, z + dz).split('[')[0] in AIRY, (s['id'], pg, vol.get(x + dx, y, z + dz))

@needs_volume
def test_gate_wet_cells(built):
    """Las celdas de la verja que estaban en agua van marcadas para poner la reja anegada (y agua al abrir)."""
    vol, _, data = built
    for s in data['sections']:
        expect = [i for i, g in enumerate(s['gate']) if wet(vol.get(*p3(g)))]
        assert s['gateWet'] == expect, s['id']

@needs_volume
def test_spawns_free(built):
    """Pies y cabeza del spawn en aire (no en una puerta, una trampilla o un cartel)."""
    vol, _, data = built
    for s in data['sections']:
        for sp in s['spawns']:
            x, y, z = p3(sp)
            assert vol.get(x, y, z).split('[')[0] in AIRY and vol.get(x, y + 1, z).split('[')[0] in AIRY, (s['id'], sp, vol.get(x, y, z))

@needs_volume
def test_altar_spot(built):
    """Caldero de LA NOCHE ENTERA: suelo abierto, alcanzable y seco, lejos del spawn y sin tapar nada."""
    vol, _, data = built
    H, L, W = vol.data.shape
    for s in data['sections']:
        floor = set(content.decode_cells(s['floor']))
        idx = lambda x, y, z: x + z * W + y * W * L
        x, y, z = p3(s['altar'])
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                assert idx(x + dx, y, z + dz) in floor, (s['id'], 'alrededor', dx, dz)
        for dy in (0, 1, 2):
            assert vol.get(x, y + dy, z).split('[')[0] in AIRY, (s['id'], 'sin aire', dy)
        assert not wet(vol.get(x, y, z)), s['id']
        sx, sy, sz = p3(s['spawns'][0])
        if not content.load_content(s['id']).get('altar'):     # el puesto a mano puede ir junto al spawn
            assert ((x - sx) ** 2 + (z - sz) ** 2) ** 0.5 >= 25, (s['id'], 'cerca del spawn')
        busy = [p3(b) for b in s['batteries']] + [p3(sp) for sp in s['spawns']] + [p3(g) for g in s['gate']]
        busy += [p3(n['pos']) for n in s['notes']] + [p3(l) for l, _ in s['lightBlocks']] + [tuple(c[:3]) for c in s['seal']]
        for pg in s['pages']:
            (px, py, pz), f = p3(pg), pg.split('|')[1]
            busy.append((px + FACE[f][0], py, pz + FACE[f][1]))
        for bx, by, bz in busy:
            assert max(abs(bx - x), abs(by - y), abs(bz - z)) > 2, (s['id'], 'tapa algo', (bx, by, bz))


def test_spawn_near_pages():
    """El spawn no deja al grupo lejos de todo: al menos 2 páginas a ≤ 45 bloques en horizontal y ≤ 12 de altura
    (en Terrenos salía en una ladera a 211 pasos de la primera página)."""
    for d in sections.load_defs():
        c = content.load_content(d.id)
        sx, sy, sz = c['spawns'][0][:3]
        near = [p for p in c['pages'] if ((p[0] - sx) ** 2 + (p[2] - sz) ** 2) ** 0.5 <= 45 and abs(p[1] - sy) <= 12]
        assert len(near) >= 2, (d.id, [p[4] for p in near])


def test_sections_json_matches_content():
    """secciones.json está regenerado con los spawns del contenido."""
    path = os.path.join(os.path.dirname(__file__), '..', '..', '..', 'src', 'main', 'resources', 'maps', 'hogwarts',
                        'secciones.json')
    with open(path, encoding='utf-8') as f:
        data = json.load(f)
    for s in data['sections']:
        c = content.load_content(s['id'])
        assert s['spawns'] == [content.loc(content.conv(p)) for p in c['spawns']], s['id']
        assert s['gate'] == [content.pos(content.conv(g)) for g in c['gate']], s['id']
        assert s['exit'] == [content.pos(content.conv(c['exit'][0:3])), content.pos(content.conv(c['exit'][3:6]))], s['id']
        if c.get('altar'):
            assert s['altar'] == content.pos(content.conv(c['altar'])), s['id']
        assert ('zone' in s) == (s['id'] == 'hw_terrenos'), s['id']
        assert ('lanterns' in s) == (s['id'] == 'hw_terrenos'), s['id']


@needs_volume
def test_lake_zone(built):
    """Terrenos: zona del lago (≤ 10 bloques de tierra). Dentro todo lo que se usa; fuera los bordes y esquinas."""
    vol, _, data = built
    s = S(data)
    H, L, W = vol.data.shape
    for sid, sec in s.items():
        if sid != 'hw_terrenos':
            assert 'zone' not in sec, sid
    zone = set(content.decode_cells(s['hw_terrenos']['zone']))
    inside = lambda x, z: (x + z * W) in zone
    sec = s['hw_terrenos']
    pts = [p3(p) for p in sec['spawns']] + [p3(p) for p in sec['pages']] + [p3(b) for b in sec['batteries']]
    pts += [p3(e) for e in sec['exit']] + [p3(sec['altar'])]
    for x, _, z in pts:
        assert inside(x, z), (x, z)
    for x, z in ((0, 0), (W - 1, 0), (0, L - 1), (W - 1, L - 1), (W // 2, 0), (0, L // 2)):
        assert not inside(x, z), (x, z)
    # 1.12: Terrenos se limita a ≤ 150 pasos del spawn (más el pasillo a la salida): fuera la muralla oeste y las orillas
    for ox, _, oz in ((-247, 88, 609), (-245, 93, 565), (-111, 40, 676), (-34, 40, 561), (-75, 40, 607)):
        x, _, z = content.conv((ox, 0, oz))
        assert not inside(x, z), (ox, oz)
    assert 0.05 < len(zone) / (W * L) < 0.2, len(zone) / (W * L)
    floor = content.decode_cells(sec['floor'])
    assert all((i % (W * L)) in zone for i in floor), 'Slender y los baúles solo dentro del límite'
    for n in sec['notes']:
        x, _, z = p3(n['pos'])
        assert inside(x, z), n['pos']
    for l, _ in sec['lightBlocks']:
        x, _, z = p3(l)
        assert inside(x, z), l
    for snd in sec['sounds']:
        x, _, z = p3(snd)
        assert inside(x, z), snd


@needs_volume
def test_terrenos_pages_within_limit(built):
    """1.12: todas las páginas de Terrenos a ≤ 150 pasos andando del spawn, y 12-14 sitios."""
    vol, ctx, data = built
    sec = S(data)['hw_terrenos']
    res = content.CHECKS['hw_terrenos']
    steps = content.walk_steps(vol, ctx, res['reached_mask'] & res['region'], p3(sec['spawns'][0]))
    assert 8 <= len(sec['pages']) <= 14
    for pg in sec['pages']:
        (x, y, z), f = p3(pg), pg.split('|')[1]
        fx, fz = x + FACE[f][0], z + FACE[f][1]
        box = steps[max(0, y - 3):y + 2, fz - 2:fz + 3, fx - 2:fx + 3]
        assert box.max() >= 0 and box[box >= 0].min() <= 150, (pg, box[box >= 0].min() if box.max() >= 0 else None)


@needs_volume
def test_terrenos_lanterns(built):
    """Terrenos (1.11): farolillos de alma a un lado de los caminos del spawn a la Puerta del reloj y a la reja de la
    salida. En aire con suelo seco, fuera de lo que se usa, separados, dentro del lago y sin que Slender aparezca encima."""
    vol, _, data = built
    s = S(data)
    for sid, sec in s.items():
        assert ('lanterns' in sec) == (sid == 'hw_terrenos'), sid
    sec = s['hw_terrenos']
    lan = [p3(p) for p, _ in sec['lanterns']]
    states = [st for _, st in sec['lanterns']]
    assert 6 <= len(lan) <= 40, len(lan)     # un solo camino: el de la salida
    H, L, W = vol.data.shape
    floor = set(content.decode_cells(sec['floor']))
    zone = set(content.decode_cells(sec['zone']))
    lights = {p for p, _ in sec['lightBlocks']}
    busy = [p3(x) for x in sec['spawns']] + [p3(b) for b in sec['batteries']] + [p3(g) for g in sec['gate']]
    busy += [p3(sec['altar'])] + [p3(n['pos']) for n in sec['notes']]
    for pg in sec['pages']:
        (x, y, z), f = p3(pg), pg.split('|')[1]
        busy.append((x + FACE[f][0], y, z + FACE[f][1]))
    assert sum('waterlogged=true' in st for st in states) <= 3, 'casi todos en seco'
    for i, (x, y, z) in enumerate(lan):
        if 'waterlogged=true' in states[i]:
            assert vol.get(x, y, z) == 'minecraft:water[level=0]', (x, y, z)
        else:
            assert vol.get(x, y, z).split('[')[0] in ('minecraft:air', 'minecraft:cave_air'), (x, y, z)
        assert states[i].startswith('minecraft:soul_lantern[hanging=false')
        below = vol.get(x, y - 1, z)
        base = below.split('[')[0]
        full = not any(k in base for k in NON_FULL) or 'type=top' in below or 'type=double' in below
        assert base not in content.WET and 'waterlogged=true' not in below and not walk.is_passable(below), (x, y, z, below)
        assert full, ('farolillo flotando', x, y, z, below)
        assert f'{x},{y},{z}' not in lights
        assert (x + z * W + y * W * L) not in floor, ('Slender aparecería encima', x, y, z)
        assert (x + z * W) in zone, (x, z)
        assert all(max(abs(bx - x), abs(by - y), abs(bz - z)) > 1 for bx, by, bz in busy), (x, y, z)
        for ox, oy, oz in lan[i + 1:]:
            assert (ox - x) ** 2 + (oz - z) ** 2 >= content.LANTERN_GAP ** 2 or abs(oy - y) >= 4, ((x, y, z), (ox, oy, oz))
    goals = [content.conv(g) for g in content.load_content('hw_terrenos')['paths']] + [list(p3(sec['spawns'][0]))]
    for gx, _, gz in goals:
        assert min(((x - gx) ** 2 + (z - gz) ** 2) ** 0.5 for x, _, z in lan) <= 16, (gx, gz)


@needs_volume
def test_terrenos_pages_two_way(built):
    """1.12.6: a cada página de Terrenos se llega andando por seco, sin trepar ni saltar acantilados (caídas de ≤ 3), y
    se vuelve al spawn igual; ida y vuelta ≤ 130 pasos cada una. Y hay al menos 8 (una partida suelta pide 8)."""
    vol, ctx, data = built
    sec = S(data)['hw_terrenos']
    res = content.CHECKS['hw_terrenos']
    sctx = ctx.with_blocks([(*p3(p), st) for p, st in sec['lightBlocks']])
    both = content.two_way_steps(sctx.vol, sctx, res['reached_mask'] & res['region'], p3(sec['spawns'][0]))
    assert len(sec['pages']) >= 8
    bad = []
    for pg in sec['pages']:
        (x, y, z), f = p3(pg), pg.split('|')[1]
        fx, fz = x + FACE[f][0], z + FACE[f][1]
        near = [both[k] for k in ((yy, zz, xx) for yy in (y - 2, y - 1, y) for zz in (fz - 1, fz, fz + 1)
                                  for xx in (fx - 1, fx, fx + 1)) if k in both]
        if not any(g <= 130 and b <= 130 for g, b in near):
            bad.append(pg.split('|')[2])
    assert not bad, bad


# ---------------------------------------------------------------- Terrenos: salida y caldero cerca (1.14)

def _terrenos_open(built):
    """Terrenos tal como queda construido y con la verja ya abierta, sin contar como suelo lo que solo se trepa."""
    vol, _, data = built
    sec = S(data)['hw_terrenos']
    v = placed(vol, sec)
    for g in sec['gate']:
        v.set(*p3(g), 'minecraft:air')
    ctx = sections.Context(v)
    ctx.st = walk.standable(v, ctx.pas, climbing=False)
    return v, ctx, sec


def _exit_cells(sec):
    (x1, y1, z1), (x2, y2, z2) = (p3(e) for e in sec['exit'])
    return [(y, z, x) for y in range(y1, y2 + 1) for z in range(z1, z2 + 1) for x in range(x1, x2 + 1)]


@needs_volume
def test_terrenos_exit_near_spawn(built):
    """La salida está a mano: desde el spawn, a ≤ 100 pasos en seco, sin trepar ni acantilados; y desde cualquier
    página, a ≤ 150 (antes: una cueva al otro lado del lago, más de 250 y nadando)."""
    v, ctx, sec = _terrenos_open(built)
    start = p3(sec['spawns'][0])
    reached = walk.flood(v, ctx.st, [start])
    both = content.two_way_steps(v, ctx, reached, start)
    exit_ = [k for k in _exit_cells(sec) if k in both]
    assert exit_, 'a la salida no se llega andando por seco'
    assert min(both[k][0] for k in exit_) <= 100, min(both[k][0] for k in exit_)
    far = {}
    for pg in sec['pages']:
        (x, y, z), f = p3(pg), pg.split('|')[1]
        fx, fz = x + FACE[f][0], z + FACE[f][1]
        near = [(yy, zz, xx) for yy in (y - 2, y - 1, y) for zz in (fz - 1, fz, fz + 1) for xx in (fx - 1, fx, fx + 1)
                if (yy, zz, xx) in both]
        assert near, ('página sin ida y vuelta', pg)
        xs, ys, zs = near[0][2], near[0][0], near[0][1]
        out = content.two_way_steps(v, ctx, walk.flood(v, ctx.st, [(xs, ys, zs)]), (xs, ys, zs))
        steps = [out[k][0] for k in _exit_cells(sec) if k in out]
        if not steps or min(steps) > 150:
            far[pg.split('|')[2]] = min(steps, default=None)
    assert not far, far


@needs_volume
def test_terrenos_altar_near_spawn(built):
    """El caldero está junto al inicio y a su altura: ida y vuelta en ≤ 30 pasos sin trepar."""
    v, ctx, sec = _terrenos_open(built)
    start = p3(sec['spawns'][0])
    both = content.two_way_steps(v, ctx, walk.flood(v, ctx.st, [start]), start)
    x, y, z = p3(sec['altar'])
    assert abs(y - start[1]) <= 2, ('altura', y - start[1])
    near = [both[k] for k in ((y, z + dz, x + dx) for dx in (-1, 0, 1) for dz in (-1, 0, 1)) if k in both]
    assert any(go <= 30 and back <= 30 for go, back in near), near


@needs_volume
def test_shipped_items_reachable_as_built():
    """1.15: en el mapa tal como lo levanta el plugin (schem + secciones.json) se llega andando, y se vuelve, a cada
    página, pila, caldero y casilla de suelo; y con la verja abierta, a la salida."""
    vol = load_volume()
    path = os.path.join(os.path.dirname(__file__), '..', '..', '..', 'src', 'main', 'resources', 'maps', 'hogwarts',
                        'secciones.json')
    with open(path, encoding='utf-8') as f:
        shipped = json.load(f)
    H, L, W = vol.data.shape
    for s in shipped['sections']:
        v = placed(vol, s)
        for p, st in s.get('lanterns', []):
            v.set(*p3(p), st)
        zone = None
        if 'zone' in s:
            zone = np.zeros((L, W), bool)
            zone.reshape(-1)[content.decode_cells(s['zone'])] = True
        floor = [(i % W, i // (W * L), i // W % L) for i in content.decode_cells(s['floor'])]
        b = s['bounds']
        def walkable(grid):
            return gamereach.explore(grid, [p3(x) for x in s['spawns']], (b[0] - 1, b[1] - 1, b[2] + 1, b[3] + 1),
                                     min(y for _, y, _ in floor) - 6, zone)
        grid = gamereach.Grid(v)
        cols = walkable(grid)
        bad = [pg.split('|')[2] for pg in s['pages']
               if not gamereach.page_reachable(grid, cols, (p3(pg)[0] + FACE[pg.split('|')[1]][0], p3(pg)[1],
                                               p3(pg)[2] + FACE[pg.split('|')[1]][1]), pg.split('|')[1])]
        bad += [q for q in s['batteries'] if not gamereach.battery_reachable(grid, cols, p3(q), 0)]
        assert not bad, (s['id'], bad)
        off = [c for c in floor if not gamereach.stands(cols, *c)]
        assert not off, (s['id'], len(off), off[:5])
        assert gamereach.stands(cols, *p3(s['altar'])), (s['id'], 'caldero')
        for g in s['gate']:
            v.set(*p3(g), 'minecraft:air')
        opened = walkable(gamereach.Grid(v))
        (x1, y1, z1), (x2, y2, z2) = (p3(e) for e in s['exit'])
        assert any(gamereach.stands(opened, x, y, z) for x in range(x1, x2 + 1) for y in range(y1, y2 + 1)
                   for z in range(z1, z2 + 1)), (s['id'], 'salida')


@needs_volume
def test_items_reachable_in_game(built):
    """1.15: páginas, pilas, caldero y casillas de los baúles, solo donde se llega andando y se vuelve (compile_all
    lanza si no), y eso mismo es lo que lleva el plugin."""
    _, _, data = built
    path = os.path.join(os.path.dirname(__file__), '..', '..', '..', 'src', 'main', 'resources', 'maps', 'hogwarts',
                        'secciones.json')
    with open(path, encoding='utf-8') as f:
        shipped = S(json.load(f))
    for s in data['sections']:
        ship = shipped[s['id']]
        assert (ship['pages'], ship['batteries'], ship['altar']) == (s['pages'], s['batteries'], s['altar']), s['id']
        sobran = set(content.decode_cells(ship['floor'])) - set(content.decode_cells(s['floor']))
        assert not sobran, (s['id'], len(sobran))


def test_board_and_sounds_mark_the_pages():
    """El tablón dice dónde están las páginas y, en el castillo, cada sonido de ambiente suena junto a una."""
    for d in sections.load_defs():
        c = content.load_content(d.id)
        board = [(pl[0], pl[1], pl[2], 3) for pl in (c.get('board') or {}).get('places', [])]
        sounds = [(s[4], s[0], s[2], 2) for s in c['sounds']] if d.id != 'hw_terrenos' else []
        for marks in (board, sounds):
            free = list(c['pages'])
            dist = lambda p, m: max(abs(p[0] - m[1]), abs(p[2] - m[2]))
            for m in sorted(marks, key=lambda m: min(dist(p, m) for p in c['pages'])):
                best = min(free, key=lambda p: dist(p, m))
                assert dist(best, m) <= m[3], (d.id, m)
                free.remove(best)


@needs_volume
def test_ambient_glow():
    """1.15: luz tenue invisible cerca de casi todo el suelo, en huecos de aire que no pisan nada."""
    vol = load_volume()
    path = os.path.join(os.path.dirname(__file__), '..', '..', '..', 'src', 'main', 'resources', 'maps', 'hogwarts',
                        'secciones.json')
    with open(path, encoding='utf-8') as f:
        shipped = json.load(f)
    H, L, W = vol.data.shape
    cells = lambda text: [(i % W, i // (W * L), i // W % L) for i in content.decode_cells(text)]
    for s in shipped['sections']:
        v = placed(vol, s)
        glow = cells(s['glow'])
        assert 10 < len(glow) < 900, (s['id'], len(glow))
        taken = {p3(q) for q in s['batteries'] + s['gate']} | {p3(q) for q in s.get('altar', '').split(';') if q}
        for x, y, z in glow:
            assert v.get(x, y, z) == 'minecraft:air' and (x, y, z) not in taken, (s['id'], x, y, z)
        lamps = np.array(glow)
        floor = cells(s['floor'])
        lit = sum(1 for c in floor if ((lamps - np.array(c)) ** 2).sum(axis=1).min() <= 8 ** 2)
        assert lit >= 0.97 * len(floor), (s['id'], lit, len(floor))


def test_shipped_bar_gates_fill_their_opening():
    """1.16: las rejas van de pared a pared (a los lados, más reja o algo macizo) y unidas; sueltas se rodeaban."""
    vol = load_volume()
    path = os.path.join(os.path.dirname(__file__), '..', '..', '..', 'src', 'main', 'resources', 'maps', 'hogwarts',
                        'secciones.json')
    with open(path, encoding='utf-8') as f:
        shipped = json.load(f)
    for s in shipped['sections']:
        if 'iron_bars' not in s['gateBlock']:
            continue
        v = placed(vol, s)
        cells = {p3(g) for g in s['gate']}
        xs, zs = {x for x, _, _ in cells}, {z for _, _, z in cells}
        if len(xs) > 1 and len(zs) > 1:
            continue        # la arcada de Terrenos es una U, no un plano
        along = (0, 1) if len(xs) == 1 else (1, 0)
        faces = ('north', 'south') if along == (0, 1) else ('east', 'west')
        assert all(face + '=true' in s['gateBlock'] for face in faces), (s['id'], s['gateBlock'])
        for x, y, z in cells:
            for sign in (-1, 1):
                n = (x + sign * along[0], y, z + sign * along[1])
                assert n in cells or gamereach.shape(v.get(*n))[1] >= 16, (s['id'], (x, y, z), n, v.get(*n))


def exit_reached_with_gate_closed(vol, s):
    """Casillas de la salida a las que se llega desde los spawns sin abrir la verja."""
    v = placed(vol, s)
    for p, st in s.get('lanterns', []):
        v.set(*p3(p), st)
    H, L, W = vol.data.shape
    zone = None
    if 'zone' in s:
        zone = np.zeros((L, W), bool)
        zone.reshape(-1)[content.decode_cells(s['zone'])] = True
    floor_y = min(i // (W * L) for i in content.decode_cells(s['floor'])) - 6
    b = s['bounds']
    cols = gamereach.explore(gamereach.Grid(v), [p3(x) for x in s['spawns']],
                             (b[0] - 1, b[1] - 1, b[2] + 1, b[3] + 1), floor_y, zone)
    (x1, y1, z1), (x2, y2, z2) = (p3(e) for e in s['exit'])
    gate = {p3(g) for g in s['gate']}
    return [(x, y, z) for x in range(x1, x2 + 1) for y in range(y1, y2 + 1) for z in range(z1, z2 + 1)
            if (x, y, z) not in gate and gamereach.stands(cols, x, y, z)]


@needs_volume
def test_shipped_closed_gate_blocks_the_exit():
    """1.16: con la verja cerrada no se llega a la salida (en el patio y las mazmorras se rodeaba)."""
    vol = load_volume()
    path = os.path.join(os.path.dirname(__file__), '..', '..', '..', 'src', 'main', 'resources', 'maps', 'hogwarts',
                        'secciones.json')
    with open(path, encoding='utf-8') as f:
        shipped = json.load(f)
    for s in shipped['sections']:
        if s['id'] not in ('hw_mazmorras', 'hw_patio', 'hw_terrenos'):
            continue    # en las demás la zona de salida asoma una o dos casillas a este lado de la verja
        got = exit_reached_with_gate_closed(vol, s)
        assert not got, (s['id'], len(got), got[:5])


def note_readable(grid, cols, pos, facing):
    """Un cartel se lee desde donde se llega, a menos de 6 bloques, de frente y sin nada en medio."""
    x, y, z = pos
    fx, fz = FACE[facing]
    target = (x + 0.5 - fx * 0.42, y + 0.5, z + 0.5 - fz * 0.42)
    for dx in range(-6, 7):
        for dz in range(-6, 7):
            for h in cols.get((x + dx, z + dz), ()):
                off = (x + dx + 0.5 - target[0], h / 16 + 1.62 - target[1], z + dz + 0.5 - target[2])
                d = sum(o * o for o in off) ** 0.5
                if d <= 6 and off[0] * fx + off[2] * fz >= 0.45 * d and not gamereach._blocked(
                        grid, (x + dx + 0.5, h / 16 + 1.62, z + dz + 0.5), target):
                    return True
    return False


def reach_as_built(vol, s):
    v = placed(vol, s)
    for p, st in s.get('lanterns', []):
        v.set(*p3(p), st)
    b = s['bounds']
    grid = gamereach.Grid(v)
    floor_y = min(i // (vol.data.shape[2] * vol.data.shape[1]) for i in content.decode_cells(s['floor'])) - 6
    zone = None
    if 'zone' in s:
        zone = np.zeros(vol.data.shape[1:], bool)
        zone.reshape(-1)[content.decode_cells(s['zone'])] = True
    return v, grid, gamereach.explore(grid, [p3(x) for x in s['spawns']],
                                      (b[0] - 1, b[1] - 1, b[2] + 1, b[3] + 1), floor_y, zone)


@needs_volume
def test_shipped_notes_can_be_read():
    """1.16: había notas en lo alto de una pared o donde no se llega; no las leía nadie."""
    vol = load_volume()
    path = os.path.join(os.path.dirname(__file__), '..', '..', '..', 'src', 'main', 'resources', 'maps', 'hogwarts',
                        'secciones.json')
    with open(path, encoding='utf-8') as f:
        shipped = json.load(f)
    bad = []
    for s in shipped['sections']:
        _, grid, cols = reach_as_built(vol, s)
        bad += [(s['id'], n['pos']) for n in s['notes'] if not note_readable(grid, cols, p3(n['pos']), n['facing'])]
    assert not bad, bad


def test_shipped_notes_are_not_overwritten():
    """El constructor vacía al final la celda del marco de cada página: una nota allí, o su pared, desaparece."""
    path = os.path.join(os.path.dirname(__file__), '..', '..', '..', 'src', 'main', 'resources', 'maps', 'hogwarts',
                        'secciones.json')
    with open(path, encoding='utf-8') as f:
        shipped = json.load(f)
    for s in shipped['sections']:
        frames = {(p3(pg)[0] + FACE[pg.split('|')[1]][0], p3(pg)[1], p3(pg)[2] + FACE[pg.split('|')[1]][1])
                  for pg in s['pages']}
        for n in s['notes']:
            x, y, z = p3(n['pos'])
            fx, fz = FACE[n['facing']]
            assert not {(x, y, z), (x - fx, y, z - fz)} & frames, (s['id'], n['pos'])
