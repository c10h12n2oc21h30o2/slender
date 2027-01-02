package dev.two.slender.night;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Progreso guardado de una noche (spec §4, §8, §9). Campos públicos y mutables, como SurvivorState. */
public final class NightState {
    public String id;
    /** Qué noche es: sus fases, sus misiones, su sala y sus textos. */
    public NightStory story = NightStory.HOGWARTS;
    public final LinkedHashMap<UUID, String> members = new LinkedHashMap<>();
    public int phase = 1;
    public int candles = 2;
    public MissionModel mission;
    public boolean missionRewarded;
    public int snitchPhase;
    public boolean snitchCaught;
    /** Perdidos: dueño → fase en la que se perdió (se saltan la siguiente). */
    public final Map<UUID, Integer> lost = new LinkedHashMap<>();
    public long created;
    public long updated;
    /** Casas y objetos (1.10): lo de cada miembro. */
    public final Map<UUID, dev.two.slender.night.items.Loadout> loadouts = new LinkedHashMap<>();
    /** Opciones del voto de grupo pendiente en la sala (vacía si no hay voto). */
    public final java.util.List<dev.two.slender.night.items.GroupBonus> voteOptions = new java.util.ArrayList<>();
    /** Bono de grupo para la fase siguiente, o null. */
    public dev.two.slender.night.items.GroupBonus nextBonus;

    public static NightState create(NightStory story, UUID first, String name, Random r) {
        NightState s = new NightState();
        s.story = story;
        s.id = new UUID(r.nextLong(), r.nextLong()).toString().substring(0, 8);
        s.members.put(first, name);
        s.mission = MissionModel.create(story, MissionType.values()[r.nextInt(MissionType.values().length)], r);
        s.snitchPhase = story.snitchFirst() + r.nextInt(story.snitchLast() - story.snitchFirst() + 1);
        s.created = System.currentTimeMillis();
        s.updated = s.created;
        return s;
    }
}
