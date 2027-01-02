package dev.two.slender.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class MsgTest {
    private static Msg msg() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("prefix", "");
        y.set("noche-premisa", "Llegáis tarde en el Expreso.");
        y.set("noche-listos", "Empieza en {seconds} s");
        y.set("instituto-noche-premisa", "El último autobús os deja a las {hour}.");
        return new Msg(y);
    }

    private static String plain(Msg m, String key, String... pairs) {
        return PlainTextComponentSerializer.plainText().serialize(m.get(key, pairs));
    }

    /** Cada noche tiene sus textos; los que no tenga propios son los de siempre, no la clave en rojo. */
    @Test
    void underAPrefix() {
        Msg base = msg();
        Msg school = base.under("instituto-");
        assertEquals("El último autobús os deja a las 22:40.", plain(school, "noche-premisa", "hour", "22:40"));
        assertEquals("Empieza en 5 s", plain(school, "noche-listos", "seconds", "5"));
        assertEquals("no-existe", plain(school, "no-existe"), "sin el prefijo, que es como hay que buscarla");
        assertEquals("Llegáis tarde en el Expreso.", plain(base, "noche-premisa"), "los de siempre no cambian");
    }

    @Test
    void withoutPrefixItIsTheSame() {
        Msg base = msg();
        assertSame(base, base.under(""));
    }
}
