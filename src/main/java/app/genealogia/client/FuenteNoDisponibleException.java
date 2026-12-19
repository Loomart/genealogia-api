package app.genealogia.client;

public class FuenteNoDisponibleException extends RuntimeException {

    public FuenteNoDisponibleException(String mensaje) {
        super(mensaje);
    }

    public FuenteNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
