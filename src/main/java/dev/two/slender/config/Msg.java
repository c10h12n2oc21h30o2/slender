package dev.two.slender.config;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;

public final class Msg {
    private static final int KEPT = 256;
    private final Map<String, String> raw = new HashMap<>();
    private final MiniMessage mm = MiniMessage.miniMessage();
    /** Los últimos textos, ya leídos: los de la barra y el marcador se repiten muchas veces por segundo. */
    private final Map<String, Component> read = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Component> eldest) {
            return this.size() > KEPT;
        }
    };
    private final ConfigurationSection messages;
    /** Delante de cada clave, si con él hay texto (ver {@link #under}). */
    private final String prefix;

    public Msg(ConfigurationSection section) {
        this(section, "");
    }

    private Msg(ConfigurationSection section, String prefix) {
        this.messages = section;
        this.prefix = prefix;
    }

    /** Estos mismos textos, pero con los que empiecen por {@code prefix} en el lugar de los de siempre. */
    public Msg under(String prefix) {
        return prefix.isEmpty() ? this : new Msg(this.messages, prefix);
    }

    public String raw(String key) {
        return this.raw.computeIfAbsent(key, (text) -> {
            String string = this.messages == null ? null : this.messages.getString(this.prefix + text);
            if (string == null && this.messages != null) {
                string = this.messages.getString(text);
            }
            return string == null ? "<red>" + text + "</red>" : string;
        });
    }

    public String fill(String text, String... pairs) {
        String raw = this.raw(text);

        for(int i = 0; i + 1 < pairs.length; i += 2) {
            raw = raw.replace("{" + pairs[i] + "}", pairs[i + 1]);
        }

        return raw;
    }

    public Component get(String key, String... pairs) {
        return this.parse(this.fill(key, pairs));
    }

    public Component parse(String text) {
        synchronized (this.read) {
            return this.read.computeIfAbsent(text, this.mm::deserialize);
        }
    }

    public Component prefixed(String key, String... pairs) {
        return this.parse(this.raw("prefix")).append(this.get(key, pairs));
    }

    public void send(CommandSender to, String key, String... pairs) {
        to.sendMessage(this.prefixed(key, pairs));
    }
}
