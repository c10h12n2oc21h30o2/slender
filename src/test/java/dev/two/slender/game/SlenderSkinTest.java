package dev.two.slender.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** 1.17: sin configurar nada, Slender es El Hueco y no un Enderman. */
class SlenderSkinTest {
    /** La que publica api.minecraftservices.com/publickeys (profilePropertyKeys) el 30-12-2026. */
    private static final String MOJANG_KEY = "MIICIjANBgkqhkiG9w0BAQEFAAOCAg8AMIICCgKCAgEAylB4B6m5lz7jwrcFz6Fd/fnfUhcvlxsTSn5kIK/2aGG1C3kMy4Vj"
            + "hwlxF6BFUSnfxhNswPjh3ZitkBxEAFY25uzkJFRwHwVA9mdwjashXILtR6OqdLXXFVyUPIURLOSWqGNBtb08EN5fMnG8iFLg"
            + "EJIBMxs9BvF3s3/FhuHyPKiVTZmXY0WY4ZyYqvoKR+XjaTRPPvBsDa4WI2u1zxXMeHlodT3lnCzVvyOYBLXL6CJgByuOxccJ"
            + "8hnXfF9yY4F0aeL080Jz/3+EBNG8RO4ByhtBf4Ny8NQ6stWsjfeUIvH7bU/4zCYcYOq4WrInXHqS8qruDmIl7P5XXGcabuzQ"
            + "stPf/h2CRAUpP/PlHXcMlvewjmGU6MfDK+lifScNYwjPxRo4nKTGFZf/0aqHCh/EAsQyLKrOIYRE0lDG3bzBh8ogIMLAugsA"
            + "fBb6M3mqCqKaTMAf/VAjh5FFJnjS+7bE+bZEV0qwax1CEoPPJL1fIQjOS8zj086gjpGRCtSy9+bTPTfTR/SJ+VUB5G2IeCIt"
            + "kNHpJX2ygojFZ9n5Fnj7R9ZnOM+L8nyIjPu3aePvtcrXlyLhH/hvOfIOjPxOlqW+O5QwSFP4OEcyLAUgDdUgyW36Z5mB285u"
            + "KW/ighzZsOTevVUG2QwDItObIV6i8RCxFbN2oDHyPaO5j1tTaBNyVt8CAwEAAQ==";

    @Test
    void withoutSettingAnythingItIsElHueco() {
        assertEquals(Optional.of(SlenderSkin.EL_HUECO), SlenderSkin.of("mannequin", "", "", ""));
        assertEquals(Optional.of(SlenderSkin.EL_HUECO), SlenderSkin.of("mannequin", " ", null, null));
    }

    @Test
    void whatTheAdminSetsStillWins() {
        assertEquals(new SlenderSkin("Notch", "", ""), SlenderSkin.of("mannequin", "Notch", "", "").orElseThrow());
        assertEquals(new SlenderSkin("", "dGV4", "Zmlybw=="),
                SlenderSkin.of("mannequin", "Notch", "dGV4", "Zmlybw==").orElseThrow(), "la textura, antes que la cuenta");
    }

    @Test
    void endermanOnRequest() {
        assertEquals(Optional.empty(), SlenderSkin.of("ENDERMAN", "", "", ""));
        assertEquals(Optional.empty(), SlenderSkin.of("enderman", "Notch", "dGV4", ""));
    }

    @Test
    void theTextureIsOnMojangServers() {
        String json = new String(Base64.getDecoder().decode(SlenderSkin.EL_HUECO.value()), StandardCharsets.UTF_8);
        assertTrue(json.contains("http://textures.minecraft.net/texture/"
                + "4625dc52c3e86f06bf8257ba6c0091d7a3b7c61119a7ec329ebc71d78b0cff99"), json);
    }

    /** El cliente solo pinta texturas de jugador firmadas por Mojang. */
    @Test
    void theSignatureIsMojangs() throws Exception {
        Signature check = Signature.getInstance("SHA1withRSA");
        check.initVerify(KeyFactory.getInstance("RSA")
                .generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(MOJANG_KEY))));
        check.update(SlenderSkin.EL_HUECO.value().getBytes(StandardCharsets.UTF_8));
        assertTrue(check.verify(Base64.getDecoder().decode(SlenderSkin.EL_HUECO.signature())));
    }
}
