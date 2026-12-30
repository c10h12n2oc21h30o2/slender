package dev.two.slender.logic;

/**
 * Qué sabe pintar un cliente (1.18), según si es Bedrock y su número de protocolo: con ViaVersion entran también los de
 * versiones viejas. Puro.
 */
public record ClientKind(boolean bedrock, int protocol) {
    /** No se sabe: entra con la versión del servidor. */
    public static final int UNKNOWN = -1;
    /** Java 1.19.4, la primera con piezas sueltas (los Display). */
    private static final int PIECES = 762;
    /** Java 1.20.3, la primera que puede llevar varios paquetes del servidor a la vez. */
    private static final int PACKS = 765;
    /** Java 1.21.2, la primera en la que cualquier objeto puesto puede tapar la pantalla. */
    private static final int OVERLAY = 768;
    /** Java 26.1: el rayo del guardián cambió de carpeta. */
    private static final int MOVED = 775;
    private static final String GUARDIAN_BEFORE = "entity/guardian_beam";

    /** Si no, hay que enseñarle el muñeco en vez de la figura. */
    public boolean pieces() {
        return this.since(PIECES);
    }

    /** ¿Puede llevar nuestro paquete sin perder los demás del servidor? */
    public boolean packs() {
        return this.since(PACKS);
    }

    public boolean overlay() {
        return this.since(OVERLAY);
    }

    /** Con qué ruta tiene esa textura: si se le pide una que no tiene, ve un tablero rosa y negro. */
    public String texture(Snow.Layer layer) {
        return layer == Snow.Layer.BLOCKS && !this.since(MOVED) ? GUARDIAN_BEFORE : layer.texture();
    }

    private boolean since(int version) {
        return !this.bedrock && (this.protocol == UNKNOWN || this.protocol >= version);
    }
}
