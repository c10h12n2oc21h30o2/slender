package dev.two.slender.map.builders.instituto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.two.slender.logic.BlockShape;
import dev.two.slender.map.schem.Schematic;
import dev.two.slender.map.schem.SchematicReader;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 1.22: las pilas de fuera del instituto, sobre el terreno de verdad. */
class InstitutoOutsideTest {
    private static final int NEAR = 3;

    /** En el suelo, a cielo de quien pasa, y donde la hierba no las tape. */
    @Test
    void batteriesLieInPlainSight() {
        Schematic school = SchematicReader.resource("maps/instituto.schem");
        List<String> bad = new ArrayList<>();
        for (int[] c : InstitutoLayout.BATTERIES_OUT) {
            String where = c[0] + "," + c[1];
            if (BlockShape.hi(BlockShape.of(school.state(c[0], 1, c[1]))) != 16) {
                bad.add(where + " sin suelo: " + school.state(c[0], 1, c[1]));
            }
            if (!school.isAir(c[0], 2, c[1]) || !school.isAir(c[0], 3, c[1])) {
                bad.add(where + " dentro de " + school.state(c[0], 2, c[1]));
            }
            int plants = 0;
            for (int x = c[0] - NEAR; x <= c[0] + NEAR; x++) {
                for (int z = c[1] - NEAR; z <= c[1] + NEAR; z++) {
                    plants += school.state(x, 2, z).matches(".*(short_grass|tall_grass|fern|bush|cane).*") ? 1 : 0;
                }
            }
            if (plants > 7) {
                bad.add(where + " entre " + plants + " plantas");
            }
        }
        assertEquals(List.of(), bad);
    }
}
