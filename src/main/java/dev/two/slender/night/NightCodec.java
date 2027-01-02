package dev.two.slender.night;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import dev.two.slender.night.items.FoundItem;
import dev.two.slender.night.items.GroupBonus;
import dev.two.slender.night.items.House;
import dev.two.slender.night.items.ItemType;
import dev.two.slender.night.items.Loadout;
import dev.two.slender.night.items.RewardCard;

/** NightState ↔ mapa plano para yml (claves sin puntos, como MapStore). */
public final class NightCodec {
    private NightCodec() {
    }

    public static Map<String, Object> toMap(NightState s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.id);
        m.put("historia", s.story.id());
        List<String> members = new ArrayList<>();
        s.members.forEach((id, name) -> members.add(id + ";" + name));
        m.put("miembros", members);
        m.put("fase", s.phase);
        m.put("velas", s.candles);
        m.put("mision-tipo", s.mission.type().name());
        m.put("mision-fases", new ArrayList<>(s.mission.phases()));
        m.put("mision-encontradas", new ArrayList<>(s.mission.foundIn()));
        m.put("mision-fallida", s.mission.failed());
        m.put("mision-premiada", s.missionRewarded);
        m.put("snitch-fase", s.snitchPhase);
        m.put("snitch-atrapada", s.snitchCaught);
        List<String> lost = new ArrayList<>();
        s.lost.forEach((id, phase) -> lost.add(id + ";" + phase));
        m.put("perdidos", lost);
        m.put("creada", s.created);
        m.put("actualizada", s.updated);
        List<String> houses = new ArrayList<>();
        List<String> levels = new ArrayList<>();
        List<String> found = new ArrayList<>();
        List<String> cards = new ArrayList<>();
        s.loadouts.forEach((id, l) -> {
            houses.add(id + ";" + l.house().name());
            levels.add(id + ";" + l.itemLevel() + ";" + l.passiveLevel() + ";" + l.extraCharges());
            for (FoundItem f : l.found()) {
                found.add(id + ";" + f.type().name() + ":" + f.level());
            }
            if (!l.pendingCards().isEmpty()) {
                cards.add(id + ";" + String.join(",", l.pendingCards().stream().map(Enum::name).toList()));
            }
        });
        m.put("casas", houses);
        m.put("niveles", levels);
        m.put("encontrados", found);
        m.put("cartas", cards);
        m.put("voto-opciones", s.voteOptions.stream().map(Enum::name).toList());
        m.put("voto-ganador", s.nextBonus == null ? "" : s.nextBonus.name());
        return m;
    }

    public static NightState fromMap(Map<String, ?> m) {
        if (!(m.get("id") instanceof String id) || !(m.get("miembros") instanceof List<?> members)) {
            throw new IllegalArgumentException("Noche guardada sin id o sin miembros");
        }
        NightState s = new NightState();
        s.id = id;
        // hasta la 1.22 no se apuntaba: todas eran de Hogwarts
        Object story = m.get("historia");
        s.story = story == null ? NightStory.HOGWARTS : NightStory.byId(story.toString())
                .orElseThrow(() -> new IllegalArgumentException("Historia desconocida: " + story));
        for (Object o : members) {
            String[] p = o.toString().split(";", 2);
            s.members.put(UUID.fromString(p[0]), p.length > 1 ? p[1] : "?");
        }
        s.phase = num(m, "fase").intValue();
        if (s.phase < 1 || s.phase > s.story.phases()) {
            throw new IllegalArgumentException("La noche " + s.story.id() + " no tiene fase " + s.phase);
        }
        s.candles = num(m, "velas").intValue();
        Set<Integer> found = new LinkedHashSet<>(ints(m.get("mision-encontradas")));
        s.mission = MissionModel.restore(s.story, MissionType.valueOf(String.valueOf(m.get("mision-tipo"))), ints(m.get("mision-fases")),
                found, Boolean.TRUE.equals(m.get("mision-fallida")));
        s.missionRewarded = Boolean.TRUE.equals(m.get("mision-premiada"));
        s.snitchPhase = num(m, "snitch-fase").intValue();
        s.snitchCaught = Boolean.TRUE.equals(m.get("snitch-atrapada"));
        if (m.get("perdidos") instanceof List<?> lost) {
            for (Object o : lost) {
                String[] p = o.toString().split(";", 2);
                s.lost.put(UUID.fromString(p[0]), Integer.parseInt(p[1]));
            }
        }
        s.created = num(m, "creada").longValue();
        s.updated = num(m, "actualizada").longValue();
        for (String line : strings(m.get("casas"))) {
            String[] p = line.split(";", 2);
            s.loadouts.put(UUID.fromString(p[0]), new Loadout(House.valueOf(p[1])));
        }
        for (String line : strings(m.get("niveles"))) {
            String[] p = line.split(";");
            Loadout l = s.loadouts.get(UUID.fromString(p[0]));
            if (l != null && p.length >= 4) {
                l.setLevels(Integer.parseInt(p[1]), Integer.parseInt(p[2]));
                l.setExtraCharges(Integer.parseInt(p[3]));
            }
        }
        for (String line : strings(m.get("encontrados"))) {
            String[] p = line.split(";", 2);
            Loadout l = s.loadouts.get(UUID.fromString(p[0]));
            String[] t = p[1].split(":", 2);
            if (l != null) {
                l.addFound(new FoundItem(ItemType.valueOf(t[0]), Integer.parseInt(t[1])));
            }
        }
        for (String line : strings(m.get("cartas"))) {
            String[] p = line.split(";", 2);
            Loadout l = s.loadouts.get(UUID.fromString(p[0]));
            if (l != null && p.length > 1 && !p[1].isEmpty()) {
                l.offer(java.util.Arrays.stream(p[1].split(",")).map(RewardCard::valueOf).toList());
            }
        }
        for (String o : strings(m.get("voto-opciones"))) {
            s.voteOptions.add(GroupBonus.valueOf(o));
        }
        Object winner = m.get("voto-ganador");
        s.nextBonus = winner == null || winner.toString().isEmpty() ? null : GroupBonus.valueOf(winner.toString());
        return s;
    }

    private static List<String> strings(Object o) {
        List<String> out = new ArrayList<>();
        if (o instanceof List<?> l) {
            for (Object x : l) {
                out.add(String.valueOf(x));
            }
        }
        return out;
    }

    private static Number num(Map<String, ?> m, String k) {
        if (m.get(k) instanceof Number n) {
            return n;
        }
        throw new IllegalArgumentException("Noche guardada sin " + k);
    }

    private static List<Integer> ints(Object o) {
        List<Integer> out = new ArrayList<>();
        if (o instanceof List<?> l) {
            for (Object x : l) {
                out.add(((Number) x).intValue());
            }
        }
        return out;
    }
}
