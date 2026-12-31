package dev.two.slender.map;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;

public final class MapStore {
    private final File dir;
    private final Logger log;

    public MapStore(File dir, Logger log) {
        this.dir = dir;
        this.log = log;
        if (!dir.exists() && !dir.mkdirs()) {
            log.warning("No se pudo crear " + String.valueOf(dir));
        }

    }

    public Map<String, ArenaMap> loadAll() {
        LinkedHashMap<String, ArenaMap> out = new LinkedHashMap<>();
        File[] listFiles = this.dir.listFiles((file, text) -> {
            return text.endsWith(".yml");
        });
        if (listFiles == null) {
            return out;
        } else {
            File[] files = listFiles;
            int length = listFiles.length;

            for(int i = 0; i < length; ++i) {
                File file = files[i];

                try {
                    YamlConfiguration configuration = YamlConfiguration.loadConfiguration(file);
                    ArenaMap map = ArenaMap.fromMap(configuration.getValues(false));
                    out.put(map.id(), map);
                } catch (RuntimeException e) {
                    Logger log = this.log;
                    String name = file.getName();
                    log.warning("Mapa ignorado (" + name + "): " + e.getMessage());
                }
            }

            return out;
        }
    }

    public void save(ArenaMap map) {
        YamlConfiguration yml = new YamlConfiguration();
        Map<String, Object> map2 = map.toMap();
        map2.forEach(yml::set);

        try {
            dev.two.slender.io.AtomicFiles.write(new File(this.dir, map.id() + ".yml"), yml.saveToString());
        } catch (IOException e) {
            Logger log = this.log;
            String id = map.id();
            log.severe("No se pudo guardar el mapa " + id + ": " + e.getMessage());
        }

    }

    public void delete(String id) {
        File file = new File(this.dir, id + ".yml");
        if (file.exists() && !file.delete()) {
            this.log.warning("No se pudo borrar " + String.valueOf(file));
        }

    }

    private File hubFile() {
        return new File(this.dir.getParentFile(), "hub.yml");
    }

    public Optional<Hub> loadHub() {
        File hubFile = this.hubFile();
        if (!hubFile.exists()) {
            return Optional.empty();
        } else {
            try {
                return Optional.of(Hub.fromMap(YamlConfiguration.loadConfiguration(hubFile).getValues(false)));
            } catch (RuntimeException e) {
                this.log.warning("hub.yml ignorado: " + e.getMessage());
                return Optional.empty();
            }
        }
    }

    public void saveHub(Hub hub) {
        YamlConfiguration yml = new YamlConfiguration();
        Map<String, Object> map = hub.toMap();
        map.forEach(yml::set);

        try {
            dev.two.slender.io.AtomicFiles.write(this.hubFile(), yml.saveToString());
        } catch (IOException e) {
            this.log.severe("No se pudo guardar hub.yml: " + e.getMessage());
        }

    }
}
