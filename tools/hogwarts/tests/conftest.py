import os, sys
import pytest
HERE = os.path.dirname(__file__)
sys.path.insert(0, os.path.abspath(os.path.join(HERE, '..')))
REGION = os.path.abspath(os.path.join(HERE, '..', 'input', 'region'))
needs_world = pytest.mark.skipif(not os.path.isdir(REGION), reason='falta tools/hogwarts/input/region')
# Sin el mundo original, las pruebas de contenido usan el schem del plugin (el mismo volumen con el terreno oculto
# vaciado): da el mismo contenido salvo los derrumbes (1.12.6).
SCHEM = os.path.abspath(os.path.join(HERE, '..', '..', '..', 'src', 'main', 'resources', 'maps', 'hogwarts.schem'))
needs_volume = pytest.mark.skipif(not (os.path.isdir(REGION) or os.path.isfile(SCHEM)), reason='falta el mundo y el schem')


def load_volume():
    """El volumen del castillo: del mundo original si está; si no, del schem del plugin."""
    if os.path.isdir(REGION):
        from hogwarts import main
        return main.build_volume(REGION)[0]
    from hogwarts import schem
    from hogwarts.volume import Volume
    _, pal, data = schem.read(SCHEM)
    return Volume(data.astype('uint16'), pal)
