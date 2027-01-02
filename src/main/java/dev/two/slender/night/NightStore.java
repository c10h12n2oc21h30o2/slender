package dev.two.slender.night;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.io.IOException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;

/** Noches guardadas en plugins/Slender/noches/<id>.yml. Un fichero roto se ignora con aviso. */
public final class NightStore {
    private final File dir;
    private final Logger log;
    /**
     * Lo justo de cada noche guardada para elegir la de un jugador sin volver a leerlas todas: de quién es, de qué historia, de
     * cuándo, y cómo estaba su fichero (fecha y tamaño) al apuntarlo. Si el fichero cambia por fuera, se vuelve a leer.
     */
    private final Map<String, Entry> index = new HashMap<>();
    /** Ficheros de noche leídos y descifrados (para las pruebas). */
    private int parsed;

    private record Entry(String story, long updated, Set<UUID> members, long modified, long length) {
        static Entry of(File f, NightState s) {
            return new Entry(s.story.id(), s.updated, Set.copyOf(s.members.keySet()), f.lastModified(), f.length());
        }

        /** Un fichero que no se deja leer: no es de nadie, y no se reintenta (ni se avisa otra vez) hasta que cambie. */
        static Entry broken(File f) {
            return new Entry("", Long.MIN_VALUE, Set.of(), f.lastModified(), f.length());
        }

        boolean stillIs(File f) {
            return f.lastModified() == this.modified && f.length() == this.length;
        }
    }

    public NightStore(File dir, Logger log) {
        this.dir = dir;
        this.log = log;
        if (!dir.exists() && !dir.mkdirs()) {
            log.warning("No se pudo crear " + dir);
        }
    }

    public void save(NightState s) {
        YamlConfiguration y = new YamlConfiguration();
        NightCodec.toMap(s).forEach(y::set);
        File f = new File(this.dir, s.id + ".yml");
        try {
            dev.two.slender.io.AtomicFiles.write(f, y.saveToString());
            this.index.put(s.id, Entry.of(f, s));
        } catch (IOException e) {
            this.index.remove(s.id); // no se sabe cómo ha quedado: la próxima consulta lo lee del disco
            this.log.severe("No se pudo guardar la noche " + s.id + ": " + e.getMessage());
        }
    }

    public Optional<NightState> load(String id) {
        return this.read(new File(this.dir, id + ".yml"));
    }

    /**
     * La noche guardada más reciente de esa historia en la que está ese jugador.
     *
     * <p>Se llama al abrir el menú, en el hilo del servidor: en vez de leer y descifrar todas las noches cada vez, se
     * mira la lista de ficheros, se leen solo los nuevos o cambiados, y de las del jugador se carga la más reciente.
     */
    public Optional<NightState> latestFor(UUID member, NightStory story) {
        String[] names = this.dir.list((d, n) -> n.endsWith(".yml"));
        if (names == null) {
            return Optional.empty();
        }
        Set<String> present = new HashSet<>();
        for (String name : names) {
            String id = name.substring(0, name.length() - ".yml".length());
            present.add(id);
            File f = new File(this.dir, name);
            Entry known = this.index.get(id);
            if (known == null || !known.stillIs(f)) {
                this.index.put(id, this.read(f).map(s -> Entry.of(f, s)).orElseGet(() -> Entry.broken(f)));
            }
        }
        this.index.keySet().retainAll(present);
        List<String> mine = new ArrayList<>();
        for (Map.Entry<String, Entry> e : this.index.entrySet()) {
            if (e.getValue().story().equals(story.id()) && e.getValue().members().contains(member)) {
                mine.add(e.getKey());
            }
        }
        mine.sort(Comparator.comparingLong((String id) -> this.index.get(id).updated()).reversed()
                .thenComparing(Comparator.naturalOrder()));
        for (String id : mine) {
            Optional<NightState> s = this.load(id);
            if (s.isPresent() && s.get().story == story && s.get().members.containsKey(member)) {
                return s;
            }
        }
        return Optional.empty();
    }

    /** Cuántos ficheros de noche se han leído y descifrado hasta ahora. */
    int parsed() {
        return this.parsed;
    }

    /** Apunta un miembro nuevo en la noche guardada sin tocar nada más (unirse a mitad de fase). */
    public boolean addMember(String id, UUID member, String name) {
        Optional<NightState> s = this.load(id);
        if (s.isEmpty()) {
            return false;
        }
        s.get().members.putIfAbsent(member, name);
        this.save(s.get());
        return true;
    }

    private File worksFile() {
        return new File(this.dir, "obras.txt");
    }

    /** Lo que ha puesto la fase en curso (mundo y "x y z|estado" por línea), por si el servidor se cae. */
    public void saveWorks(String world, List<String> lines) {
        List<String> all = new ArrayList<>();
        all.add(world);
        all.addAll(lines);
        try {
            dev.two.slender.io.AtomicFiles.write(this.worksFile(), all.isEmpty() ? "" : String.join("\n", all) + "\n");
        } catch (IOException e) {
            this.log.warning("No se pudo apuntar " + this.worksFile() + ": " + e.getMessage());
        }
    }

    public Optional<Map.Entry<String, List<String>>> loadWorks() {
        File f = this.worksFile();
        if (!f.isFile()) {
            return Optional.empty();
        }
        try {
            List<String> all = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
            if (all.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(Map.entry(all.get(0), List.copyOf(all.subList(1, all.size()))));
        } catch (IOException e) {
            this.log.warning("No se pudo leer " + f + ": " + e.getMessage());
            return Optional.empty();
        }
    }

    public void clearWorks() {
        File f = this.worksFile();
        if (f.exists() && !f.delete()) {
            this.log.warning("No se pudo borrar " + f);
        }
    }

    /** Apunta un objeto guardado a un miembro en la noche guardada sin tocar nada más (dar a mitad de fase). */
    public boolean addFound(String id, UUID member, dev.two.slender.night.items.FoundItem f) {
        Optional<NightState> s = this.load(id);
        if (s.isEmpty() || !s.get().loadouts.containsKey(member) || !s.get().loadouts.get(member).addFound(f)) {
            return false;
        }
        this.save(s.get());
        return true;
    }

    public void delete(String id) {
        File f = new File(this.dir, id + ".yml");
        this.index.remove(id);
        if (f.exists() && !f.delete()) {
            this.log.warning("No se pudo borrar " + f);
        }
    }

    private Optional<NightState> read(File f) {
        if (!f.exists()) {
            return Optional.empty();
        }
        this.parsed++;
        try {
            return Optional.of(NightCodec.fromMap(YamlConfiguration.loadConfiguration(f).getValues(false)));
        } catch (RuntimeException e) {
            this.log.warning("Noche guardada ignorada (" + f.getName() + "): " + e.getMessage());
            return Optional.empty();
        }
    }
}
