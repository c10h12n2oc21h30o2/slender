package dev.two.slender.game;

import dev.two.slender.config.Msg;
import dev.two.slender.logic.TitleFit;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.bossbar.BossBar.Color;
import net.kyori.adventure.bossbar.BossBar.Overlay;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class Hud {
    private final BossBar bar;
    private final Set<UUID> viewers;

    public Hud() {
        this.bar = BossBar.bossBar((Component)Component.empty(), 0.0F, Color.RED, Overlay.PROGRESS);
        this.viewers = new HashSet();
    }

    public void show(Player var1) {
        var1.showBossBar(this.bar);
        this.viewers.add(var1.getUniqueId());
    }

    public void hide(Player var1) {
        var1.hideBossBar(this.bar);
        this.viewers.remove(var1.getUniqueId());
    }

    public void update(Component var1, float var2) {
        this.bar.name(var1);
        this.bar.progress(Math.max(0.0F, Math.min(1.0F, var2)));
    }

    /** El color de la partida (1.19): la bruma, que coge el del cielo, y el rojo de la huida. Van con la barra. */
    public void mood(boolean haze, boolean red) {
        this.flag(BossBar.Flag.CREATE_WORLD_FOG, haze);
        this.flag(BossBar.Flag.DARKEN_SCREEN, red);
    }

    private void flag(BossBar.Flag flag, boolean on) {
        if (on) {
            this.bar.addFlag(flag);
        } else {
            this.bar.removeFlag(flag);
        }
    }

    public void hideAll() {
        Iterator var1 = (new ArrayList(this.viewers)).iterator();

        while(var1.hasNext()) {
            UUID var2 = (UUID)var1.next();
            Player var3 = Bukkit.getPlayer(var2);
            if (var3 != null) {
                var3.hideBossBar(this.bar);
            }
        }

        this.viewers.clear();
    }

    /** El rótulo en el tamaño en que quepa (1.17); si no cabe de una vez, uno detrás de otro. */
    public static void title(Player p, Component title, int in, int stay, int out) {
        List<TextComponent> parts = new ArrayList<>();
        sentences(title, Style.empty(), parts);
        List<TitleFit.Card> cards = TitleFit.cards(parts.stream().map(TextComponent::content).toList());
        int each = cards.size() < 2 ? stay : Math.max(40, stay * 2 / 3);
        for (int i = 0; i < cards.size(); i++) {
            TitleFit.Card c = cards.get(i);
            Runnable show = () -> title(p, c.big() < 0 ? Component.empty() : light(parts.get(c.big())),
                    c.small() < 0 ? Component.empty() : parts.get(c.small()), in, each, out);
            if (i == 0) {
                show.run();
            } else {
                Bukkit.getScheduler().runTaskLater(JavaPlugin.getProvidingPlugin(Hud.class), show, (long) i * (in + each + out));
            }
        }
    }

    private static void sentences(Component c, Style inherited, List<TextComponent> out) {
        Style style = inherited.merge(c.style());
        if (c instanceof TextComponent t) {
            TitleFit.sentences(t.content()).forEach(s -> out.add(Component.text(s, style)));
        }
        c.children().forEach(child -> sentences(child, style, out));
    }

    /** Sin negrita, si con ella no cabe. */
    private static Component light(TextComponent c) {
        return TitleFit.big(c.content(), true) ? c : c.decoration(TextDecoration.BOLD, false);
    }

    /** Lo que va junto a la batería para ir a un sitio: flecha, distancia y, si lo hay, desnivel. */
    public static Component hint(Msg msg, String key, ExitHint h, String... more) {
        Component line = msg.get(key, Stream.concat(Stream.of("arrow", h.arrow(), "distance", String.valueOf(h.distance())), Stream.of(more))
                .toArray(String[]::new));
        return h.heightKey().isEmpty() ? line : line.append(msg.get(h.heightKey(), "height", String.valueOf(h.height())));
    }

    public static void title(Player var0, Component var1, Component var2, int var3, int var4, int var5) {
        var0.showTitle((Title)Title.title(var1, var2, Times.times(Duration.ofMillis((long)var3 * 50L), Duration.ofMillis((long)var4 * 50L), Duration.ofMillis((long)var5 * 50L))));
    }
}
