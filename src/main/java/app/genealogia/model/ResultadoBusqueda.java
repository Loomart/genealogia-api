package app.genealogia.model;

import java.util.List;

public record ResultadoBusqueda(int total, int inicio, int limite, List<Persona> personas) {
}
