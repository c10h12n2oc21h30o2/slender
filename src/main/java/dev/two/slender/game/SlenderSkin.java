package dev.two.slender.game;

import java.util.Optional;

/**
 * Con qué aspecto sale Slender (1.17): lo que diga el config y, si no dice nada, El Hueco, cuya textura firmada va aquí
 * dentro. Vacío = Enderman. Puro.
 *
 * @param player    cuenta de Minecraft de la que se toma la skin, si no hay value
 * @param value     textura en base64 (propiedad «textures»)
 * @param signature firma de Mojang de esa textura
 */
public record SlenderSkin(String player, String value, String signature) {
    /** docs/el-hueco.png, firmada por mineskin.org (30-12-2026). */
    public static final SlenderSkin EL_HUECO = new SlenderSkin("",
            "ewogICJ0aW1lc3RhbXAiIDogMTc5ODU4NzQ5NjEyOCwKICAicHJvZmlsZUlkIiA6ICJjNzNkYzMxZGVlMGQ0ZTAwYTMzNjBl"
            + "ZjAzZTYzOTE4YyIsCiAgInByb2ZpbGVOYW1lIiA6ICJkYXNoX2FydGEiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVl"
            + "LAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3Jh"
            + "ZnQubmV0L3RleHR1cmUvNDYyNWRjNTJjM2U4NmYwNmJmODI1N2JhNmMwMDkxZDdhM2I3YzYxMTE5YTdlYzMyOWViYzcxZDc4"
            + "YjBjZmY5OSIKICAgIH0KICB9Cn0=",
            "WiMKxSH5p5VZz8ff1mfk46Ss4m7PI4D9p0s0DO57AQ2khoXkcAkw67TIbaWPqMEYcpsgEfH58LgzMcie5tfhiTml03OgWheh"
            + "vrJCc0m9eo7XsVsAlQ77OPzH/UoKMkPZAMoH3wySM5YqchrGPTERsPuxVbmQ2eQp95znS1scpFNT9MyNmJjtsI0cQTQqbWlu"
            + "/IbP8C3LY0zgTpwRJhEx/eii2RAzIZBnNLzPzf3BNkeGGhcupU0UNnImERvhYhZ++8P8pvCWDbEXLmg1cSPTHKjB2mKzSHa6"
            + "IQ/z4dQ//bew8jMgJ0awhMW1NqAYm88t3CqJDIk/W1Z5tNmWQXHz+0xWTXD5kRo3Z8oUTFgVSc/IdhmWo7205vjr6MtnY7ap"
            + "huyCWPEN1IddBboi5xe88Xpye5m5+9dBFoaFg8BGGm2zFG98fILlm0qFyVyCKK7JzWMSqJ3Q309vs+N7APWcNAaF1jC8LDjq"
            + "zVhEDW9g3C8qM6oXPH1hrJG60gJbu8HDEqYzp2dThcDXms26ZCKRGQtSmK242dGcedRD1Thx0d0MvOh6/rq7QpiHD0nn0qT1"
            + "DEPHjayJ+HK//Bu6Ec2ktw+C3k0u6ZlDiKmc3ojUX6deFx5DcbV31WZomRk1b0hOHs6JWow/Du7ElnSf2KLgj4y1eaov1/Je"
            + "e9KKX6DgraU=");

    public static Optional<SlenderSkin> of(String body, String player, String value, String signature) {
        if ("enderman".equalsIgnoreCase(body)) {
            return Optional.empty();
        }
        if (set(value)) {
            return Optional.of(new SlenderSkin("", value, signature == null ? "" : signature));
        }
        return Optional.of(set(player) ? new SlenderSkin(player, "", "") : EL_HUECO);
    }

    private static boolean set(String s) {
        return s != null && !s.isBlank();
    }
}
