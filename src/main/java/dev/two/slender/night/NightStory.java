package dev.two.slender.night;

import dev.two.slender.hub.HubBuilder;
import dev.two.slender.map.BlockPos;
import java.util.List;
import java.util.Optional;

/**
 * Una noche por fases, como dato: por dónde pasa, lo fuerte que es cada fase, qué hay que buscar y dónde se espera entre
 * fases. Las reglas son las mismas para todas. Puro.
 *
 * @param id       nombre corto: el del fichero guardado y el del diario de partidas
 * @param sections id del mapa de cada fase, en orden
 * @param levels   nivel de cada fase, de 1 a {@link #TOP_LEVEL}: de él salen páginas, tiempo, poderes y estática
 * @param texts    prefijo de sus textos; si falta alguno, vale el de siempre (vacío: los de siempre)
 * @param room     origen de la sala donde se espera (ver {@code hub.Sala})
 * @param bell     fase desde la que suena el timbre ({@link BellRule}); 0, nunca
 */
public record NightStory(String id, List<String> sections, List<Integer> levels, String texts, BlockPos room,
                         Hunt norris, Hunt cromos, Hunt braseros, int snitchFirst, int snitchLast, int bell) {
    /** Niveles que tiene la noche ({@code noche.paginas-base} y {@link Ability#unlock()}). */
    public static final int TOP_LEVEL = 7;

    /** Lo que busca una misión: sale en {@code count} fases entre {@code first} y {@code last}, y hacen falta {@code goal}. */
    public record Hunt(int first, int last, int count, int goal) {
    }

    public static final NightStory HOGWARTS = new NightStory("hogwarts",
            List.of("hw_terrenos", "hw_comedor", "hw_mazmorras", "hw_ala_este", "hw_patio", "hw_aulas", "hw_torres"),
            List.of(1, 2, 3, 4, 5, 6, 7), "", HubBuilder.ORIGIN,
            new Hunt(2, 6, 1, 1), new Hunt(1, 7, 7, 5), new Hunt(2, 7, 4, 4), 3, 7, 0);

    /** La sala va a 300 bloques de la estación, que no se vean, y a su altura: ahí se mide quién se cae. */
    public static final NightStory INSTITUTO = new NightStory("instituto",
            List.of("ins_patio", "ins_b", "ins_a", "ins_c", "ins_arriba"),
            List.of(1, 3, 4, 6, 7), "instituto-", new BlockPos(HubBuilder.ORIGIN.x() + 300, HubBuilder.ORIGIN.y(), HubBuilder.ORIGIN.z()),
            new Hunt(2, 4, 1, 1), new Hunt(1, 5, 5, 4), new Hunt(2, 5, 3, 3), 2, 5, 2);

    public static final List<NightStory> ALL = List.of(HOGWARTS, INSTITUTO);

    public NightStory {
        sections = List.copyOf(sections);
        levels = List.copyOf(levels);
        if (sections.size() != levels.size() || levels.stream().anyMatch(l -> l < 1 || l > TOP_LEVEL)) {
            throw new IllegalArgumentException("Noche " + id + ": cada fase necesita su nivel, de 1 a " + TOP_LEVEL);
        }
    }

    public int phases() {
        return this.sections.size();
    }

    /** id del mapa de la fase (1…{@link #phases()}). */
    public String sectionOf(int phase) {
        return this.sections.get(phase - 1);
    }

    public int level(int phase) {
        return this.levels.get(phase - 1);
    }

    /** ¿Suena el timbre en esa fase? */
    public boolean rings(int phase) {
        return this.bell > 0 && phase >= this.bell;
    }

    public Hunt hunt(MissionType t) {
        return switch (t) {
            case NORRIS -> this.norris;
            case CROMOS -> this.cromos;
            case BRASEROS -> this.braseros;
        };
    }

    public static Optional<NightStory> byId(String id) {
        return ALL.stream().filter(s -> s.id.equals(id)).findFirst();
    }

    /** La noche que se empieza en la puerta de ese mapa suelto: pasa en el mismo sitio. */
    public static Optional<NightStory> ofMap(String mapId) {
        return Optional.of(INSTITUTO).filter(s -> s.id.equals(mapId));
    }

    /** La noche de la que es fase ese mapa; vacío si es un mapa suelto. */
    public static Optional<NightStory> ofSection(String mapId) {
        return ALL.stream().filter(s -> s.sections.contains(mapId)).findFirst();
    }

    /** Qué fase es ese mapa en su noche; 0 si es un mapa suelto. */
    public static int phaseOf(String mapId) {
        return ofSection(mapId).map(s -> s.sections.indexOf(mapId) + 1).orElse(0);
    }
}
