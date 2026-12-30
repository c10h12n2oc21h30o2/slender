package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** 1.20: la dirección del paquete lleva su huella, así que nunca se baja uno que no es el de esta versión. */
class PackLinkTest {
    private static final String SHA = "0123456789abcdef0123456789abcdef01234567";

    @Test
    void theAddressCarriesTheHash() {
        assertEquals(Optional.of(URI.create("https://ejemplo.test/p/Slender-" + SHA + ".zip")),
                new PackLink("https://ejemplo.test/p/Slender-{sha1}.zip", SHA).uri());
        assertEquals(Optional.of(URI.create("http://127.0.0.1:8099/x.zip")), new PackLink(" http://127.0.0.1:8099/x.zip ", SHA).uri());
    }

    @Test
    void withoutHashOrWithABadAddressThereIsNothingToSend() {
        for (PackLink l : new PackLink[]{new PackLink("https://ejemplo.test/{sha1}", ""), new PackLink("https://ejemplo.test/{sha1}", "corto"),
            new PackLink("", SHA), new PackLink("no es una dirección", SHA), new PackLink("file:///c:/x.zip", SHA), new PackLink(null, SHA)}) {
            assertEquals(Optional.empty(), l.uri(), l + "");
        }
    }
}
