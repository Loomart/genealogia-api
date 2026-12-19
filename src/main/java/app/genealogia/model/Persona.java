package app.genealogia.model;

/**
 * Una persona tal como la devuelve una fuente genealogica.
 * padreId y madreId son null cuando la fuente no los conoce.
 */
public record Persona(
        long id,
        String clave,
        String nombre,
        String apellidoNacimiento,
        String apellidoActual,
        String sexo,
        String fechaNacimiento,
        String lugarNacimiento,
        String fechaDefuncion,
        String lugarDefuncion,
        Long padreId,
        Long madreId,
        String url) {
}
