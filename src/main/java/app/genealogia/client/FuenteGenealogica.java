package app.genealogia.client;

import app.genealogia.model.Persona;
import app.genealogia.model.ResultadoBusqueda;

import java.util.List;

/**
 * Una base de datos genealogica consultable. Hoy solo existe WikiTree;
 * si se consigue una clave de FamilySearch, basta con otra implementacion.
 */
public interface FuenteGenealogica {

    ResultadoBusqueda buscar(CriteriosBusqueda criterios);

    /** La persona indicada y sus antepasados hasta el numero de generaciones pedido. */
    List<Persona> antepasados(String clave, int generaciones);

    record CriteriosBusqueda(
            String nombre,
            String apellido,
            String lugarNacimiento,
            String fechaNacimiento,
            int limite,
            int inicio) {
    }
}
