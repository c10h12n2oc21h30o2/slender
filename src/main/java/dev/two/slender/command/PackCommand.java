package dev.two.slender.command;

import dev.two.slender.SlenderPlugin;
import dev.two.slender.config.Msg;
import dev.two.slender.game.Preview;
import dev.two.slender.game.Voices;
import dev.two.slender.logic.Tones;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.SoundCategory;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** Las órdenes del paquete propio (1.20): quién lo lleva, mandarlo otra vez, oír sus sonidos de uno en uno y ver la figura. */
final class PackCommand {
    private static final String AGAIN = "reenviar";
    private final SlenderPlugin plugin;
    private final Preview preview;

    PackCommand(SlenderPlugin plugin) {
        this.plugin = plugin;
        this.preview = new Preview(plugin);
    }

    /** /slender paquete: el tuyo (el de todos, si eres admin) · /slender paquete reenviar [jugador]. */
    void pack(CommandSender s, String[] a) {
        Msg m = this.plugin.msg();
        boolean admin = s.hasPermission("slender.admin");
        if (a.length >= 2 && a[1].equalsIgnoreCase(AGAIN)) {
            Player to = a.length >= 3 && admin ? Bukkit.getPlayerExact(a[2]) : s instanceof Player p ? p : null;
            if (to == null) {
                m.send(s, a.length >= 3 ? "libro-sin-jugador" : "players-only", "player", a.length >= 3 ? a[2] : "");
            } else if (this.plugin.packs().refused(to)) {
                m.send(s, "paquete-rechazado", "player", to.getName());
            } else if (this.plugin.packs().offer(to)) {
                m.send(s, "paquete-mandado", "player", to.getName());
            } else {
                m.send(s, "paquete-no", "player", to.getName(), "state", this.plugin.packs().phone(to) ? "lo lleva Geyser" : this.plugin.packs().where());
            }
            return;
        }
        if (admin) {
            m.send(s, "paquete-estado", "state", this.plugin.packs().where());
        }
        for (Player p : admin ? List.copyOf(Bukkit.getOnlinePlayers()) : s instanceof Player self ? List.of(self) : List.<Player>of()) {
            s.sendMessage(m.get("paquete-jugador", "player", p.getName(), "state", this.plugin.packs().of(p)));
        }
    }

    /** /slender oir [grupo|sonido]: listas en las que se pincha. */
    void hear(CommandSender s, String[] a) {
        Msg m = this.plugin.msg();
        if (!(s instanceof Player p)) {
            m.send(s, "players-only");
            return;
        }
        String what = a.length >= 2 ? a[1].toLowerCase(Locale.ROOT) : "";
        if (what.isEmpty()) {
            m.send(p, "oir-grupos");
            p.sendMessage(links(Tones.PACK.groups()));
        } else if (!Tones.PACK.group(what).isEmpty()) {
            m.send(p, "oir-grupo");
            p.sendMessage(links(Tones.PACK.group(what)));
        } else if (Tones.PACK.get(what).isEmpty()) {
            m.send(p, "oir-no-existe", "tone", what);
        } else if (!this.plugin.packs().has(p)) {
            m.send(p, "oir-sin-paquete");
        } else {
            p.playSound(p, "slender:" + what, SoundCategory.MASTER, 1F, 1F);
        }
    }

    /** /slender ver [jugador]: la figura delante de él, en todas sus posturas, y luego la estática. */
    void see(CommandSender s, String[] a) {
        Msg m = this.plugin.msg();
        Player to = a.length >= 2 ? Bukkit.getPlayerExact(a[1]) : s instanceof Player p ? p : null;
        if (to == null) {
            m.send(s, a.length >= 2 ? "libro-sin-jugador" : "players-only", "player", a.length >= 2 ? a[1] : "");
        } else if (this.plugin.games().gameOf(to.getUniqueId()).isPresent()) {
            m.send(s, "ver-en-partida", "player", to.getName());
        } else {
            this.preview.play(to, this.plugin.cfg(), new Voices(this.plugin.packs()::has, this.plugin.cfg().packVoices))
                    .ifPresentOrElse(what -> m.send(s, "ver-que", "player", to.getName(), "what", what), () -> m.send(s, "ver-no-cabe", "player", to.getName()));
        }
    }

    private static Component links(List<String> names) {
        Component out = Component.empty();
        for (String n : names) {
            out = out.append(Component.text(n, NamedTextColor.WHITE).clickEvent(ClickEvent.runCommand("/slender oir " + n)))
                    .append(Component.text("  ", NamedTextColor.DARK_GRAY));
        }
        return out;
    }

    /** /slender movil <versión>: contesta por él la extensión de Geyser. A uno de Java no le hace nada. */
    void greet(CommandSender s, String[] a) {
        if (s instanceof Player p) {
            this.plugin.packs().greeted(p, a.length >= 2 ? a[1] : "?");
        }
    }

    List<String> complete(CommandSender s, String[] a) {
        boolean admin = s.hasPermission("slender.admin");
        if (a[0].equalsIgnoreCase("oir")) {
            return admin && a.length == 2 ? Stream.concat(Tones.PACK.groups().stream(), Tones.PACK.names().stream()).toList() : List.of();
        }
        if (a[0].equalsIgnoreCase("ver")) {
            return admin && a.length == 2 ? Bukkit.getOnlinePlayers().stream().map(Player::getName).toList() : List.of();
        }
        return a.length == 2 ? List.of(AGAIN) : a.length == 3 && admin ? Bukkit.getOnlinePlayers().stream().map(Player::getName).toList() : List.of();
    }
}
