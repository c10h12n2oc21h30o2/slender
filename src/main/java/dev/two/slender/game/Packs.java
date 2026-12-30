package dev.two.slender.game;

import dev.two.slender.config.Msg;
import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.Mark;
import dev.two.slender.logic.PackLink;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent.Status;
import org.bukkit.plugin.Plugin;

/**
 * El paquete propio (1.20): lo manda al entrar al servidor, junto a los de los demás plugins, y apunta quién lo lleva. Nadie
 * está obligado: a quien no lo tenga, Slender le suena y se le ve como antes. Si no está publicado donde dice el config, no se
 * manda. El de Bedrock lo lleva Geyser, y su extensión saluda por quien lo tiene ({@link #greeted}).
 */
public final class Packs implements Listener {
    /** Siempre el mismo: el de una versión nueva sustituye al de la anterior. */
    private static final UUID ID = UUID.nameUUIDFromBytes("slender:paquete".getBytes(StandardCharsets.UTF_8));
    /** A la vez que los de los otros plugins: así el juego recarga una sola vez (ticks). */
    private static final long JOINED = 2;
    /** Si no estaba publicado, cada cuánto se vuelve a mirar (ticks). */
    private static final long AGAIN = 20 * 60 * 5;
    /** A un móvil que llega al mundo de Slender se le saluda, y si nadie contesta por él, cada vez más de tarde en tarde (ticks y veces). */
    private static final long HAIL = 40;
    private static final int SELDOM = 8;
    /** Y a uno de Java que llega sin haber dicho ni que sí ni que no, a la segunda se le vuelve a ofrecer. */
    private static final int REPEAT = 2;

    private final Plugin plugin;
    private final Supplier<SlenderConfig> cfg;
    private final Supplier<Msg> msg;
    /** La huella del paquete de esta versión; vacía si el jar se hizo sin él. */
    private final String sha1;
    private final Set<UUID> wearing = new HashSet<>();
    /** Lo último que ha contestado cada uno, para la orden. */
    private final Map<UUID, Status> answers = new HashMap<>();
    /** Los de Bedrock que han saludado, y con qué versión de la extensión. */
    private final Map<UUID, String> phones = new HashMap<>();
    /** Las veces que les ha tocado a los que aún no han contestado. */
    private final Map<UUID, Integer> hails = new HashMap<>();
    /** La dirección en la que se ha visto publicado; null si en ninguna. */
    private URI published;
    private boolean warned;

    public Packs(Plugin plugin, Supplier<SlenderConfig> cfg, Supplier<Msg> msg) {
        this.plugin = plugin;
        this.cfg = cfg;
        this.msg = msg;
        this.sha1 = read(plugin);
    }

    private static String read(Plugin plugin) {
        try (InputStream in = plugin.getResource("paquete/sha1.txt")) {
            return in == null ? "" : new String(in.readAllBytes(), StandardCharsets.US_ASCII).trim();
        } catch (IOException e) {
            return "";
        }
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(this.plugin, this::look, 1, AGAIN);
        Bukkit.getScheduler().runTaskTimer(this.plugin, this::hail, HAIL, HAIL);
    }

    /**
     * Solo en el mundo de Slender: fuera no hace falta, y es donde puede que aún no haya puesto su contraseña. A los de Java,
     * si al entrar los cambiaron de mundo, el juego les cerró el aviso sin que lo vieran.
     */
    private void hail() {
        World world = Bukkit.getWorld(this.cfg.get().world);
        if (world == null) {
            return;
        }
        for (Player p : world.getPlayers()) {
            if (this.phones.containsKey(p.getUniqueId()) || this.answers.containsKey(p.getUniqueId())) {
                continue;
            }
            int n = this.hails.merge(p.getUniqueId(), 1, Integer::sum);
            if (!Atmosphere.bedrock(p)) {
                if (n == REPEAT) {
                    this.offer(p);
                }
            } else if (n < SELDOM ? Integer.bitCount(n) == 1 : n % SELDOM == 0) {
                Phones.tell(this.plugin, p, new Mark(Mark.Kind.HELLO, 0));
            }
        }
    }

    /** ¿Le suenan los sonidos propios y ve la estática del paquete? */
    public boolean has(Player p) {
        return this.wearing.contains(p.getUniqueId()) || this.phones.containsKey(p.getUniqueId());
    }

    private Optional<URI> address() {
        return this.cfg.get().packSend ? new PackLink(this.cfg.get().packUrl, this.sha1).uri() : Optional.empty();
    }

    /** Han recargado el config: a lo mejor es otra dirección. */
    public void again() {
        this.published = null;
        this.warned = false;
        this.look();
    }

    /** ¿Está ya donde dice el config? Se pregunta aparte, y hasta que esté. */
    private void look() {
        URI at = this.address().orElse(null);
        if (at == null || at.equals(this.published)) {
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(this.plugin, () -> {
            int code = ask(at);
            if (this.plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(this.plugin, () -> this.looked(at, code));
            }
        });
    }

    private static int ask(URI at) {
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NORMAL).build()) {
            return client.send(HttpRequest.newBuilder(at).timeout(Duration.ofSeconds(10)).method("HEAD", HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (IOException e) {
            return 0;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return 0;
        }
    }

    private void looked(URI at, int code) {
        if (code == 200) {
            this.published = at;
            this.plugin.getLogger().info("Paquete propio (" + this.sha1.substring(0, 8) + ") publicado: se manda a quien entra.");
        } else if (!this.warned) {
            this.warned = true;
            this.plugin.getLogger().warning("El paquete propio no está en " + at + (code == 0 ? " (no contesta)" : " (" + code + ")")
                    + ": no se manda, y todos oyen y ven Slender como antes. Se vuelve a mirar cada 5 minutos.");
        }
    }

    /** Se lo manda; false si no se puede (no está publicado, está quitado o su cliente no puede llevarlo). */
    public boolean offer(Player p) {
        URI at = this.address().orElse(null);
        if (!p.isOnline() || at == null || !at.equals(this.published) || !Clients.of(p).packs()) {
            return false;
        }
        p.sendResourcePacks(ResourcePackRequest.resourcePackRequest().packs(ResourcePackInfo.resourcePackInfo(ID, at, this.sha1))
                .replace(false).required(false).prompt(this.msg.get().get("paquete-aviso")).build());
        return true;
    }

    /** ¿Ha dicho que no? Su juego lo recuerda y ya no se le puede preguntar: tiene que cambiarlo en su lista de servidores. */
    public boolean refused(Player p) {
        return this.answers.get(p.getUniqueId()) == Status.DECLINED;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> this.offer(e.getPlayer()), JOINED);
    }

    @EventHandler
    public void onAnswer(PlayerResourcePackStatusEvent e) {
        if (!ID.equals(e.getID()) || Atmosphere.bedrock(e.getPlayer())) {
            return;
        }
        UUID id = e.getPlayer().getUniqueId();
        this.answers.put(id, e.getStatus());
        if (e.getStatus() == Status.SUCCESSFULLY_LOADED) {
            this.wearing.add(id);
        } else if (e.getStatus() != Status.ACCEPTED && e.getStatus() != Status.DOWNLOADED) {
            this.wearing.remove(id);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        this.wearing.remove(e.getPlayer().getUniqueId());
        this.answers.remove(e.getPlayer().getUniqueId());
        this.phones.remove(e.getPlayer().getUniqueId());
        this.hails.remove(e.getPlayer().getUniqueId());
    }

    /** La extensión de Geyser ha contestado por él: tiene el paquete de Bedrock. */
    public void greeted(Player p, String version) {
        if (Atmosphere.bedrock(p)) {
            this.phones.put(p.getUniqueId(), version);
        }
    }

    public boolean phone(Player p) {
        return this.phones.containsKey(p.getUniqueId());
    }

    /** Para /slender paquete estado. */
    public String where() {
        return this.sha1.isEmpty() ? "este jar no trae paquete" : !this.cfg.get().packSend ? "quitado en el config (paquete.enviar)"
                : this.address().map(at -> this.sha1.substring(0, 8) + (at.equals(this.published) ? ", publicado" : ", sin publicar en " + at))
                        .orElse("la dirección del config no vale: " + this.cfg.get().packUrl);
    }

    public String of(Player p) {
        String phone = this.phones.get(p.getUniqueId());
        return phone != null ? "Bedrock, con la extensión " + phone : Atmosphere.bedrock(p) ? "Bedrock, sin saludo de la extensión"
                : this.has(p) ? "puesto" : Clients.of(p).packs() ? "no (" + answer(this.answers.get(p.getUniqueId())) + ")" : "no: su Java es demasiado viejo";
    }

    private static String answer(Status s) {
        return switch (s) {
            case null -> "no se le ha mandado o no ha contestado";
            case DECLINED -> "lo ha rechazado";
            case FAILED_DOWNLOAD, INVALID_URL -> "no se le ha bajado";
            case FAILED_RELOAD -> "no se le ha cargado";
            case ACCEPTED, DOWNLOADED -> "se le está bajando";
            case DISCARDED -> "otro paquete se lo ha quitado";
            case SUCCESSFULLY_LOADED -> "puesto";
        };
    }
}
