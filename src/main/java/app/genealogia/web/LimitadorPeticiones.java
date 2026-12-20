package app.genealogia.web;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/** Limite de peticiones por clave y minuto (ventana fija, en memoria: una sola instancia). */
@Component
public class LimitadorPeticiones {

    private static final long VENTANA_MS = 60_000;
    private static final int MAX_CLAVES = 5_000;

    private record Ventana(long inicio, int cuenta) { }

    private final ConcurrentHashMap<String, Ventana> ventanas = new ConcurrentHashMap<>();

    /** true si la peticion cabe en el limite; false si se ha superado. */
    public boolean permitir(String clave, int maximoPorMinuto) {
        long ahora = System.currentTimeMillis();
        if (ventanas.size() > MAX_CLAVES) {
            ventanas.entrySet().removeIf(e -> ahora - e.getValue().inicio() >= VENTANA_MS);
            if (ventanas.size() > MAX_CLAVES) {
                ventanas.clear();
            }
        }
        Ventana v = ventanas.merge(clave, new Ventana(ahora, 1),
                (actual, nueva) -> ahora - actual.inicio() >= VENTANA_MS
                        ? nueva
                        : new Ventana(actual.inicio(), actual.cuenta() + 1));
        return v.cuenta() <= maximoPorMinuto;
    }
}
