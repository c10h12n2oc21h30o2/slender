package dev.two.slender.map;

import java.util.List;

/** Un mapa que puede ser fase de una noche: además de construirse, dice dónde va el caldero y por dónde se anda. */
public interface PhaseMap extends MapBuilder {
    /** Dónde va el caldero (celda de los pies, coordenadas del mundo); null si no tiene. */
    BlockPos altarWorld();

    /** Cuántas celdas de suelo alcanza un jugador. */
    int floorCount();

    /** La celda i de suelo alcanzable, en coordenadas del mundo. */
    BlockPos floorWorld(int i);

    /** Donde empiezan los jugadores, en coordenadas del mundo. */
    List<BlockPos> spawnCellsWorld();

    /** ¿Hay agua alrededor a la que no se puede ir? Lo que caiga en ella se devuelve. */
    default boolean flooded() {
        return false;
    }

    /** Las casas que se encienden, una por página: las lámparas de cada una. Vacío si no tiene. */
    default List<List<BlockPos>> houses() {
        return List.of();
    }

    /** La campana que toca al tenerlas todas, o null. */
    default BlockPos bell() {
        return null;
    }

    /** Los platos de la mesa: se quedan tantos como jugadores. */
    default List<BlockPos> plates() {
        return List.of();
    }
}
