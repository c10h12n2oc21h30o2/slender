package dev.two.slender.command;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import dev.two.slender.SlenderPlugin;
import dev.two.slender.config.Msg;
import dev.two.slender.game.Game;
import dev.two.slender.hub.Garita;
import dev.two.slender.logic.JoinRules;
import dev.two.slender.logic.Mood;
import dev.two.slender.logic.Tones;
import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.Loc;
import dev.two.slender.map.MapBuilder;
import dev.two.slender.map.builders.instituto.InstitutoSections;
import dev.two.slender.night.NightStory;
import dev.two.slender.player.SkinCapture;
import dev.two.slender.world.WorldSetup;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class SlenderCommand implements CommandExecutor, TabCompleter {
    private static final List<String> PLAYER_SUBS = List.of("join", "leave", "list", "libro", "stats", "paquete");
    private static final List<String> ADMIN_SUBS = List.of("build", "start", "stop", "tp", "reload", "skin", "map", "hub", "noche", "susto", "oir", "ver");
    private static final String HUB = "vestibulo";
    private static final String SCARES = Arrays.stream(Mood.Act.values()).map(k -> Tones.key(k.label)).collect(Collectors.joining(", "));
    private final SlenderPlugin plugin;
    private final EditorCommand editor;
    private final PackCommand pack;

    public SlenderCommand(SlenderPlugin plugin) {
        this.plugin = plugin;
        this.editor = new EditorCommand(plugin);
        this.pack = new PackCommand(plugin);
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Msg msg = this.plugin.msg();
        if (args.length == 0) {
            if (sender instanceof Player) {
                Player p = (Player)sender;
                if (this.plugin.hub().inside(p.getUniqueId())) {
                    this.plugin.menu().openMaps(p);
                } else {
                    this.plugin.hub().enter(p);
                }

                return true;
            } else {
                msg.send(sender, "usage");
                return true;
            }
        } else {
            String lowerCase = args[0].toLowerCase(Locale.ROOT);
            if (ADMIN_SUBS.contains(lowerCase) && !sender.hasPermission("slender.admin")) {
                msg.send(sender, "no-permission");
                return true;
            } else {
                Player to;
                Optional game;
                String id;
                String mapArg;
                switch (lowerCase) {
                    case "join":
                        to = this.player(sender);
                        if (to == null) {
                            return true;
                        }

                        if (args.length < 2) {
                            msg.send(to, "usage");
                            return true;
                        }

                        mapArg = args[1].toLowerCase(Locale.ROOT);
                        if (!this.known(mapArg) || !InstitutoSections.playedAlone(mapArg)) {
                            msg.send(to, "unknown-map", "map", mapArg, "maps", this.mapList());
                            return true;
                        }

                        this.plugin.hub().join(to, mapArg, args.length >= 3 ? JoinRules.normalizeMode(args[2]) : null);
                        break;
                    case "libro":
                        this.giveBook(sender, args);
                        break;
                    case "leave":
                        to = this.player(sender);
                        if (to == null) {
                            return true;
                        }

                        if (this.plugin.games().gameOf(to.getUniqueId()).isPresent()) {
                            this.plugin.games().leave(to);
                        } else if (this.plugin.hub().inside(to.getUniqueId())) {
                            this.plugin.hub().exit(to);
                        } else {
                            msg.send(to, "not-in-game");
                        }
                        break;
                    case "list":
                        msg.send(sender, "list-header");
                        for (String known : this.plugin.catalog()) {
                            sender.sendMessage(this.plugin.menu().statusLine(known));
                        }

                        return true;
                    case "stats":
                        this.stats(sender, args);
                        break;
                    case "build":
                        this.build(sender, args);
                        break;
                    case "start":
                        id = this.mapArg(sender, args);
                        if (id == null) {
                            return true;
                        }

                        game = this.plugin.games().game(id);
                        if (game.isPresent() && ((Game)game.get()).forceStartByAdmin()) {
                            msg.send(sender, "start-forced", "map", id);
                        } else {
                            msg.send(sender, "not-enough-players", "min", "1");
                        }
                        break;
                    case "stop":
                        id = this.mapArg(sender, args);
                        if (id == null) {
                            return true;
                        }

                        this.plugin.games().stop(id);
                        msg.send(sender, "stop-done", "map", id);
                        break;
                    case "tp":
                        to = this.player(sender);
                        mapArg = this.mapArg(sender, args);
                        if (to == null || mapArg == null) {
                            return true;
                        }

                        ArenaMap maps = this.plugin.maps().get(mapArg);
                        World world = this.plugin.world();
                        if (maps == null || world == null) {
                            msg.send(to, "map-not-built", "map", mapArg);
                            return true;
                        }

                        Loc lobby = maps.spawns().isEmpty() ? maps.lobby() : maps.spawns().get(0);
                        to.teleport(new Location(world, lobby.x(), lobby.y(), lobby.z(), lobby.yaw(), 0.0F));
                        msg.send(to, "tp-done", "map", maps.displayName());
                        break;
                    case "reload":
                        this.plugin.reloadAll();
                        msg.send(sender, "reload-done");
                        break;
                    case "skin":
                        if (args.length >= 2) {
                            this.fetchSkin(sender, args[1]);
                            return true;
                        }

                        to = this.player(sender);
                        if (to == null) {
                            return true;
                        }

                        game = SkinCapture.signedTextures(to.getPlayerProfile().getProperties());
                        if (game.isEmpty()) {
                            msg.send(to, "skin-missing");
                            return true;
                        }

                        this.applySkin(sender, (ProfileProperty)game.get());
                        break;
                    case "map":
                        this.editor.map(sender, args);
                        break;
                    case "hub":
                        this.editor.hub(sender, args);
                        break;
                    case "noche":
                        this.night(sender, args);
                        break;
                    case "paquete":
                        this.pack.pack(sender, args);
                        break;
                    case "susto":
                        this.scare(sender, args);
                        break;
                    case "oir":
                        this.pack.hear(sender, args);
                        break;
                    case "ver":
                        this.pack.see(sender, args);
                        break;
                    case "movil":
                        this.pack.greet(sender, args);
                        break;
                    default:
                        msg.send(sender, "usage");
                }

                return true;
            }
        }
    }

    /** /slender stats [jugador]: lo que el diario sabe de ti (o de otro, si eres admin y está conectado). */
    private void stats(CommandSender s, String[] a) {
        Msg m = this.plugin.msg();
        Player target = a.length >= 2 && s.hasPermission("slender.admin") ? Bukkit.getPlayerExact(a[1]) : this.player(s);
        if (target == null) {
            return;
        }
        java.util.Map<String, Long> st = this.plugin.progressSnapshot(target.getUniqueId()).getNow(null);
        if (st == null) {
            m.send(s, "stats-no-disponible");
            return;
        }
        long best = st.get("best_escape_millis");
        m.send(s, "stats-cabecera", "player", target.getName());
        m.send(s, "stats-partidas", "played", String.valueOf(st.get("matches_played")), "escapes",
                String.valueOf(st.get("escapes")), "deaths", String.valueOf(st.get("deaths")), "pages",
                String.valueOf(st.get("pages_collected")));
        m.send(s, "stats-extra", "best", best <= 0 ? "—" : String.format("%d:%02d", best / 60000, best / 1000 % 60),
                "slender", String.valueOf(st.get("slender_wins")), "maps", String.valueOf(st.get("maps_escaped")),
                "nights", String.valueOf(st.get("nights_completed")));
    }

    /** /slender susto cuál [jugador]: uno de los sustos propios de los mapas, ahora mismo, a quien está jugando. */
    private void scare(CommandSender s, String[] a) {
        Mood.Act which = a.length < 2 ? null : Arrays.stream(Mood.Act.values()).filter(k -> Tones.key(k.label).equals(a[1].toLowerCase(Locale.ROOT)))
                .findFirst().orElse(null);
        Player target = a.length >= 3 ? Bukkit.getPlayerExact(a[2]) : this.player(s);
        if (which == null || target == null) {
            this.plugin.msg().send(s, "susto-uso", "list", SCARES);
            return;
        }
        boolean done = this.plugin.games().gameOf(target.getUniqueId()).filter(g -> g.scare(target, which)).isPresent();
        this.plugin.msg().send(s, done ? "susto-dado" : "susto-no-cabe", "name", which.label, "player", target.getName());
    }

    /** /slender noche estado | terminar | fase N */
    private void night(CommandSender s, String[] a) {
        dev.two.slender.night.NightManager n = this.plugin.night();
        String sub = a.length >= 2 ? a[1].toLowerCase(Locale.ROOT) : "";
        switch (sub) {
            case "estado" -> {
                String st = n.status();
                if (st == null) {
                    this.plugin.msg().send(s, "noche-ninguna");
                } else {
                    s.sendMessage(this.plugin.msg().parse(st));
                }
            }
            case "terminar" -> {
                if (n.active().isEmpty()) {
                    this.plugin.msg().send(s, "noche-ninguna");
                } else {
                    n.terminate();
                    this.plugin.msg().send(s, "noche-terminada");
                }
            }
            case "dar" -> {
                Player target = a.length >= 3 ? Bukkit.getPlayerExact(a[2]) : null;
                var item = dev.two.slender.night.items.GiveArgs.parse(a.length >= 4 ? a[3] : null, a.length >= 5 ? a[4] : null);
                if (target == null || item.isEmpty()) {
                    this.plugin.msg().send(s, "noche-uso");
                } else {
                    this.plugin.msg().send(s, n.give(target, item.get()).orElse("objeto-dado"), "player", target.getName(),
                            "item", this.plugin.msg().raw("objeto-" + item.get().type().key()), "level", String.valueOf(item.get().level()));
                }
            }
            case "fase" -> {
                int phase;
                try {
                    phase = a.length >= 3 ? Integer.parseInt(a[2]) : -1;
                } catch (NumberFormatException e) {
                    phase = -1;
                }
                if (n.setPhase(phase)) {
                    this.plugin.msg().send(s, "noche-fase-puesta", "phase", String.valueOf(phase));
                } else if (n.active().isEmpty()) {
                    this.plugin.msg().send(s, "noche-ninguna");
                } else {
                    this.plugin.msg().send(s, "noche-uso");
                }
            }
            default -> this.plugin.msg().send(s, "noche-uso");
        }
    }

    private void fetchSkin(CommandSender to, String text) {
        this.plugin.msg().send(to, "skin-fetching", "name", text);
        PlayerProfile profile = Bukkit.createProfile(text);
        Bukkit.getScheduler().runTaskAsynchronously(this.plugin, (Runnable)(() -> {
            boolean complete;
            try {
                complete = profile.complete(true, true);
            } catch (RuntimeException e) {
                complete = false;
            }

            Optional empty = complete ? SkinCapture.signedTextures(profile.getProperties()) : Optional.empty();
            Bukkit.getScheduler().runTask(this.plugin, (Runnable)(() -> {
                if (empty.isEmpty()) {
                    this.plugin.msg().send(to, "skin-not-found", "name", text);
                } else {
                    this.applySkin(to, (ProfileProperty)empty.get());
                }

            }));
        }));
    }

    private void applySkin(CommandSender to, ProfileProperty profileProperty) {
        this.plugin.getConfig().set("slender.body", "mannequin");
        this.plugin.getConfig().set("slender.skin.player", "");
        this.plugin.getConfig().set("slender.skin.value", profileProperty.getValue());
        this.plugin.getConfig().set("slender.skin.signature", profileProperty.getSignature());
        this.plugin.saveConfig();
        this.plugin.reloadAll();
        this.plugin.msg().send(to, "skin-saved");
    }

    private void build(CommandSender to, String[] texts) {
        Msg msg = this.plugin.msg();
        if (texts.length < 2) {
            msg.send(to, "usage");
        } else if (this.plugin.builds().isBuilding()) {
            msg.send(to, "build-busy");
        } else {
            String lowerCase = texts[1].toLowerCase(Locale.ROOT);
            List<String> expandBuildTargets = expandBuildTargets(lowerCase, this.plugin.builds().builders().stream().map(MapBuilder::id).toList());

            for (String id : expandBuildTargets) {
                if (id.equals("vestibulo")) {
                    if (this.plugin.hub().size() > 0) {
                        msg.send(to, "hub-busy");
                        return;
                    }
                } else if (id.equals(Garita.ID)) {
                    if (this.plugin.night().active().filter(n -> n.story == NightStory.INSTITUTO).isPresent()) {
                        msg.send(to, "garita-ocupada");
                        return;
                    }
                } else {
                    if (this.plugin.builds().builder(id).isEmpty()) {
                        msg.send(to, "unknown-map", "map", id, "maps", this.mapList());
                        return;
                    }

                    Optional<Game> game = this.plugin.games().game(id);
                    if (game.isPresent() && game.get().size() > 0) {
                        msg.send(to, "build-game-running", "map", id);
                        return;
                    }
                }
            }

            World world = this.plugin.world();
            if (world == null) {
                world = WorldSetup.ensure(this.plugin, this.plugin.cfg().world);
            }

            this.chain(to, world, expandBuildTargets, 0);
        }
    }

    private void chain(CommandSender sender, World world, List<String> lines, int n) {
        if (n < lines.size()) {
            String id = lines.get(n);
            Runnable after = () -> {
                this.chain(sender, world, lines, n + 1);
            };
            if (id.equals("vestibulo")) {
                this.plugin.builds().buildHub(world, sender, (hub) -> {
                    this.plugin.hub().setHub(hub.withDoorsFrom(this.plugin.hub().hub().orElse(null)));
                }, after);
            } else if (id.equals(Garita.ID)) {
                this.plugin.builds().buildGarita(world, sender, after);
            } else {
                this.plugin.games().drop(id);
                this.plugin.builds().build(id, world, sender, () -> {
                    this.plugin.hub().open(id);
                    after.run();
                });
            }
        }
    }

    private boolean known(String id) {
        return this.plugin.maps().containsKey(id) || this.plugin.builds().builder(id).isPresent();
    }

    private String mapArg(CommandSender to, String[] texts) {
        if (texts.length < 2) {
            this.plugin.msg().send(to, "usage");
            return null;
        } else {
            String lowerCase = texts[1].toLowerCase(Locale.ROOT);
            if (!this.known(lowerCase)) {
                this.plugin.msg().send(to, "unknown-map", "map", lowerCase, "maps", this.mapList());
                return null;
            } else {
                return lowerCase;
            }
        }
    }

    private Player player(CommandSender to) {
        if (to instanceof Player p) {
            return p;
        } else {
            this.plugin.msg().send(to, "players-only");
            return null;
        }
    }

    /** /slender libro <guia|noche|instituto> [jugador]: el libro para ti; para otro (o desde consola / un kit), admin. */
    private void giveBook(CommandSender s, String[] a) {
        Msg m = this.plugin.msg();
        if (a.length < 2 || !dev.two.slender.book.BookText.IDS.contains(a[1].toLowerCase(Locale.ROOT))) {
            m.send(s, "libro-uso");
            return;
        }
        Player to;
        if (a.length >= 3) {
            if (!s.hasPermission("slender.admin")) {
                m.send(s, "no-permission");
                return;
            }
            to = Bukkit.getPlayerExact(a[2]);
            if (to == null) {
                m.send(s, "libro-sin-jugador", "player", a[2]);
                return;
            }
        } else {
            to = this.player(s);
            if (to == null) {
                return;
            }
        }
        String id = a[1].toLowerCase(Locale.ROOT);
        String text;
        try (java.io.InputStream in = this.plugin.getResource("libros/" + id + ".txt")) {
            text = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException | NullPointerException e) {
            this.plugin.getLogger().warning("No se pudo leer el libro " + id + ": " + e);
            return;
        }
        dev.two.slender.book.BookText b = dev.two.slender.book.BookText.parse(text);
        org.bukkit.inventory.ItemStack item = new org.bukkit.inventory.ItemStack(org.bukkit.Material.WRITTEN_BOOK);
        org.bukkit.inventory.meta.BookMeta meta = (org.bukkit.inventory.meta.BookMeta) item.getItemMeta();
        meta.setTitle(b.title());
        meta.setAuthor(b.author());
        meta.pages(b.pages().stream().map(p -> (net.kyori.adventure.text.Component) net.kyori.adventure.text.Component.text(p)).toList());
        item.setItemMeta(meta);
        to.getInventory().addItem(item).values().forEach(left -> to.getWorld().dropItem(to.getLocation(), left));
        m.send(to, "libro-dado", "book", b.title());
    }

    private String mapList() {
        return String.join(", ", this.plugin.catalog());
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        ArrayList<String> out = new ArrayList<>();
        String lowerCase = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 1) {
            out.addAll(PLAYER_SUBS);
            if (sender.hasPermission("slender.admin")) {
                out.addAll(ADMIN_SUBS);
            }
        } else if (!sender.hasPermission("slender.admin") || !lowerCase.equals("map") && !lowerCase.equals("hub")) {
            if (args.length == 2 && lowerCase.equals("build")) {
                this.plugin.builds().builders().forEach((mapBuilder) -> {
                    out.add(mapBuilder.id());
                });
                out.add(Garita.ID);
                out.add("vestibulo");
                out.add("all");
                out.add("hogwarts");
                out.add("noche-instituto");
            } else if (args.length == 2 && List.of("join", "start", "stop", "tp").contains(lowerCase)) {
                out.addAll(this.plugin.catalog());
            } else if (args.length == 2 && lowerCase.equals("libro")) {
                out.addAll(dev.two.slender.book.BookText.IDS);
            } else if (args.length == 3 && lowerCase.equals("libro") && sender.hasPermission("slender.admin")) {
                Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
            } else if (List.of("paquete", "oir", "ver").contains(lowerCase)) {
                out.addAll(this.pack.complete(sender, args));
            } else if (args.length == 2 && lowerCase.equals("susto") && sender.hasPermission("slender.admin")) {
                out.addAll(List.of(SCARES.split(", ")));
            } else if (args.length == 3 && lowerCase.equals("susto") && sender.hasPermission("slender.admin")) {
                Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
            } else if (args.length == 3 && lowerCase.equals("join")) {
                out.addAll(List.of("coop", "asim"));
            } else if (args.length == 2 && lowerCase.equals("noche") && sender.hasPermission("slender.admin")) {
                out.addAll(List.of("estado", "terminar", "fase", "dar"));
            } else if (args.length == 3 && lowerCase.equals("noche") && args[1].equalsIgnoreCase("fase")) {
                int phases = this.plugin.night().active().map(n -> n.story.phases()).orElse(dev.two.slender.night.NightStory.TOP_LEVEL);
                for (int i = 1; i <= phases; i++) {
                    out.add(String.valueOf(i));
                }
            } else if (args.length == 3 && lowerCase.equals("noche") && args[1].equalsIgnoreCase("dar")) {
                Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
            } else if (args.length == 4 && lowerCase.equals("noche") && args[1].equalsIgnoreCase("dar")) {
                for (dev.two.slender.night.items.ItemType t : dev.two.slender.night.items.ItemType.values()) {
                    out.add(t.key());
                }
            } else if (args.length == 5 && lowerCase.equals("noche") && args[1].equalsIgnoreCase("dar")) {
                out.addAll(List.of("1", "2", "3"));
            }
        } else {
            out.addAll(this.editor.complete(args));
        }

        String text = args[args.length - 1].toLowerCase(Locale.ROOT);
        return out.stream().filter((text2) -> {
            return text2.startsWith(text);
        }).toList();
    }

    /**
     * Qué mapas construye `/slender build <arg>`: "all" = todos, la garita y la estación; "hogwarts" = sus 7 secciones;
     * "noche-instituto" = las 5 fases de su noche y la garita.
     */
    public static List<String> expandBuildTargets(String arg, List<String> allIds) {
        List<String> out = new ArrayList<>();
        if (arg.equals("all")) {
            out.addAll(allIds);
            out.add(Garita.ID);
            out.add("vestibulo");
        } else if (arg.equals("hogwarts")) {
            out.addAll(dev.two.slender.map.builders.hogwarts.HogwartsMaps.IDS);
        } else if (arg.equals("noche-instituto")) {
            out.addAll(InstitutoSections.IDS);
            out.add(Garita.ID);
        } else {
            out.add(arg);
        }
        return out;
    }
}
