package cl.partnercars.notificaciones.model;

public enum EstadoNotificacion {
    PENDIENTE,
    ENVIADA,
    FALLIDA;

    public boolean puedeCambiarA(EstadoNotificacion nuevo) {
        return switch (this) {
            case PENDIENTE, FALLIDA -> nuevo == ENVIADA || nuevo == FALLIDA;
            case ENVIADA -> false;
        };
    }
}
