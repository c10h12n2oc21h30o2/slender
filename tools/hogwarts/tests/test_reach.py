"""Las reglas de movimiento del juego (hogwarts/reach.py) sobre mundos de juguete."""
from hogwarts import reach
from hogwarts.volume import Volume

STONE = 'minecraft:stone'
WALL = 'minecraft:cobblestone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]'


def strip(length=8, height=12, extra=()):
    """Un pasillo de 1 de ancho con suelo en y=0 (los pies van en y=1)."""
    vol = Volume.empty(length, height, 1)
    for x in range(length):
        vol.set(x, 0, 0, STONE)
    for x, y, state in extra:
        vol.set(x, y, 0, state)
    return vol


def columns(vol, start=(0, 1, 0)):
    return reach.explore(reach.Grid(vol), [start], (0, 0, vol.shape[2] - 1, vol.shape[1] - 1), 0)


def stands(vol, x, y):
    return reach.stands(columns(vol), x, y, 0)


def test_one_block_step_can_be_jumped_but_not_a_wall():
    assert stands(strip(extra=[(4, 1, STONE)]), 4, 2)
    vol = strip(extra=[(4, 1, WALL)])
    assert not stands(vol, 4, 2) and not stands(vol, 6, 1)      # ni encima del muro ni al otro lado


def test_a_slab_helps_over_a_wall():
    slab = 'minecraft:stone_slab[type=bottom,waterlogged=false]'
    assert stands(strip(extra=[(3, 1, slab), (4, 1, WALL), (5, 1, slab)]), 6, 1)
    assert not stands(strip(extra=[(3, 1, slab), (4, 1, WALL)]), 6, 1)      # sin losa al otro lado no hay vuelta


def test_two_way_only():
    """Se puede saltar desde 3 bloques, pero no volver: lo de abajo no cuenta."""
    high = [(x, y, STONE) for x in range(3) for y in range(1, 4)]
    vol = strip(extra=high)
    cols = reach.explore(reach.Grid(vol), [(1, 4, 0)], (0, 0, 7, 0), 0)
    assert reach.stands(cols, 2, 4, 0) and not reach.stands(cols, 5, 1, 0)


def test_step_across_a_section_boundary():
    """Un camino (15/16) y luego un bloque entero en la altura 64: el escalón que se perdía."""
    vol = Volume.empty(4, 70, 1)
    vol.set(0, 63, 0, 'minecraft:dirt_path')
    vol.set(1, 63, 0, STONE)
    vol.set(2, 64, 0, STONE)
    cols = reach.explore(reach.Grid(vol), [(0, 64, 0)], (0, 0, 3, 0), 0)
    assert reach.stands(cols, 1, 64, 0) and reach.stands(cols, 2, 65, 0)


def test_doors_open_and_fence_gates_stay_shut():
    door = [(3, 1, 'minecraft:oak_door[half=lower,open=false]'), (3, 2, 'minecraft:oak_door[half=upper,open=false]')]
    assert stands(strip(extra=door), 6, 1)
    iron = [(3, 1, 'minecraft:iron_door[half=lower,open=false]'), (3, 2, 'minecraft:iron_door[half=upper,open=false]')]
    assert not stands(strip(extra=iron), 6, 1)
    assert not stands(strip(extra=[(3, 1, 'minecraft:oak_fence_gate[open=false]')]), 6, 1)
    assert stands(strip(extra=[(3, 1, 'minecraft:oak_fence_gate[open=true]')]), 6, 1)


def test_ladders_climb_vines_do_not():
    for block, climbs in (('minecraft:ladder[facing=west]', True), ('minecraft:vine[east=true]', False)):
        tower = [(4, y, STONE) for y in range(1, 5)] + [(3, y, block) for y in range(1, 5)]
        assert stands(strip(extra=tower), 4, 5) is climbs, block


def test_trapdoors_open_over_a_ladder():
    """Las trampillas (no las de hierro) se abren con clic: no cortan una escalera de mano, ni al subir ni al bajar."""
    tower = [(4, y, STONE) for y in range(1, 5)] + [(3, y, 'minecraft:ladder[facing=west]') for y in range(1, 4)]
    trap = 'minecraft:oak_trapdoor[facing=east,half=top,open=false,powered=false,waterlogged=false]'
    assert stands(strip(extra=tower + [(3, 4, trap)]), 4, 5)
    assert not stands(strip(extra=tower + [(3, 4, trap.replace('oak', 'iron'))]), 4, 5)


def test_a_bare_block_name_is_its_default_state():
    """Los mundos guardan el estado por defecto como el nombre a secas: una losa así es la de abajo, no un bloque."""
    assert reach.shape('minecraft:dark_oak_slab') == reach.shape('minecraft:dark_oak_slab[type=bottom,waterlogged=false]')


def test_page_on_a_wall_within_reach():
    vol = strip(extra=[(5, y, STONE) for y in range(1, 9)])
    grid, cols = reach.Grid(vol), columns(vol)
    assert reach.page_reachable(grid, cols, (4, 2, 0), 'WEST')
    assert not reach.page_reachable(grid, cols, (4, 7, 0), 'WEST')


def test_battery_spots():
    vol = strip(extra=[(5, 1, STONE), (7, 1, STONE), (7, 2, STONE), (7, 3, STONE), (7, 4, STONE)])
    grid, cols = reach.Grid(vol), columns(vol)
    assert reach.battery_reachable(grid, cols, (3, 1, 0), 0)
    assert not reach.battery_reachable(grid, cols, (5, 1, 0), 0)    # dentro de un bloque
    assert not reach.battery_reachable(grid, cols, (7, 5, 0), 0)    # en lo alto de una columna


def test_extra_blocks_count():
    """Lo que pone el plugin encima del schem (rejas, derrumbes) tapa el paso."""
    vol = strip()
    wall = {(4, 1, 0): STONE, (4, 2, 0): STONE}
    cols = reach.explore(reach.Grid(vol, extra=wall), [(0, 1, 0)], (0, 0, 7, 0), 0)
    assert not reach.stands(cols, 6, 1, 0)
