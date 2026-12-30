package dev.two.slender.geyser;

import dev.two.slender.logic.Mark;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import org.geysermc.event.subscribe.Subscribe;
import org.geysermc.geyser.api.bedrock.camera.CameraData;
import org.geysermc.geyser.api.bedrock.camera.CameraShake;
import org.geysermc.geyser.api.entity.custom.CustomEntityDefinition;
import org.geysermc.geyser.api.event.java.ServerSpawnEntityEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineEntitiesEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineResourcePacksEvent;
import org.geysermc.geyser.api.extension.Extension;
import org.geysermc.geyser.api.pack.PackCodec;
import org.geysermc.geyser.api.pack.ResourcePack;

/**
 * Slender en Bedrock (1.20): le da a cada móvil el paquete propio (voces, figura y bruma) y entiende las marcas que el plugin
 * escribe en el identificador de algunas entidades ({@link Mark}). No abre puertos ni tiene nada que configurar.
 */
public final class SlenderExtension implements Extension {
    private static final String PACK = "Slender.mcpack";
    private static final String FIGURE = "slender:hueco";
    private static final String FOG = "slender:nieve_";
    /** Hay bruma para las fuerzas 2, 3 y 4; desde la 3, además, tiembla la imagen. */
    private static final int FAINT = 2;
    private static final int STRONGEST = 4;
    private static final float[] SHAKES = {0, 0, 0, 0.12F, 0.3F};
    /** Segundos: algo más de lo que tarda el plugin en volver a pedirlo. */
    private static final float SHAKE = 0.7F;

    private final CustomEntityDefinition figure = CustomEntityDefinition.of(FIGURE);

    @Subscribe
    public void onDefineEntities(GeyserDefineEntitiesEvent event) {
        event.register(this.figure);
    }

    @Subscribe
    public void onDefineResourcePacks(GeyserDefineResourcePacksEvent event) {
        try (InputStream in = this.getClass().getResourceAsStream("/" + PACK)) {
            if (in == null) {
                this.logger().error("A esta extensión le falta dentro " + PACK);
                return;
            }
            Path pack = Files.createDirectories(this.dataFolder()).resolve(PACK);
            Files.copy(in, pack, StandardCopyOption.REPLACE_EXISTING);
            ResourcePack made = ResourcePack.create(PackCodec.path(pack));
            event.register(made);
            this.logger().info("Paquete de Bedrock " + made.manifest().header().version() + ", " + Files.size(pack) / 1024 + " KB");
        } catch (IOException | RuntimeException e) {
            this.logger().error("No se ha podido registrar el paquete de Bedrock", e);
        }
    }

    @Subscribe
    public void onSpawn(ServerSpawnEntityEvent event) {
        Mark mark = Mark.of(event.uuid()).orElse(null);
        if (mark == null) {
            return;
        }
        switch (mark.kind()) {
            case FIGURE -> event.definition(this.figure);
            case HELLO -> {
                event.setCancelled(true);
                event.connection().sendCommand("slender movil " + this.description().version());
            }
            case SNOW -> {
                event.setCancelled(true);
                snow(event.connection().camera(), Math.min(mark.value(), STRONGEST));
            }
        }
    }

    /** La bruma de esa fuerza, en vez de la que hubiera (que se quita después, para que no asome lo de detrás), y su temblor. */
    private static void snow(CameraData camera, int strength) {
        String now = strength < FAINT ? "" : FOG + strength;
        if (!now.isEmpty() && !camera.fogEffects().contains(now)) {
            camera.sendFog(now);
        }
        for (String old : Set.copyOf(camera.fogEffects())) {
            if (old.startsWith(FOG) && !old.equals(now)) {
                camera.removeFog(old);
            }
        }
        if (SHAKES[strength] > 0) {
            camera.shakeCamera(SHAKES[strength], SHAKE, CameraShake.ROTATIONAL);
        }
    }
}
