package dev.two.slender.logic;

import java.net.URI;
import java.util.Optional;

/** De dónde se baja el paquete propio (1.20): la dirección del config, con la huella del que trae esta versión. Puro. */
public record PackLink(String template, String sha1) {
    /** Vacío si no hay paquete o la dirección no vale. */
    public Optional<URI> uri() {
        if (this.template == null || this.sha1 == null || !this.sha1.matches("[0-9a-f]{40}")) {
            return Optional.empty();
        }
        try {
            URI at = URI.create(this.template.trim().replace("{sha1}", this.sha1));
            return Optional.of(at).filter(u -> ("https".equals(u.getScheme()) || "http".equals(u.getScheme())) && u.getHost() != null);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
