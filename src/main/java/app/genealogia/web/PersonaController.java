package app.genealogia.web;

import app.genealogia.client.FuenteGenealogica;
import app.genealogia.client.FuenteGenealogica.CriteriosBusqueda;
import app.genealogia.client.FuenteNoDisponibleException;
import app.genealogia.model.Persona;
import app.genealogia.model.ResultadoBusqueda;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/personas")
public class PersonaController {

    /** Identificador de WikiTree: letras, cifras, . _ - y termina en -numero (p. ej. Clemens-1). */
    private static final Pattern CLAVE_WIKITREE = Pattern.compile("^[A-Za-z0-9_.-]{1,80}-[0-9]{1,9}$");
    private static final int MAX_TEXTO = 100;

    private final FuenteGenealogica fuente;

    public PersonaController(FuenteGenealogica fuente) {
        this.fuente = fuente;
    }

    /** Ejemplo: /api/personas?nombre=Samuel&apellido=Clemens */
    @GetMapping
    public ResultadoBusqueda buscar(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String apellido,
            @RequestParam(required = false) String lugar,
            @RequestParam(required = false) String nacimiento,
            @RequestParam(defaultValue = "20") int limite,
            @RequestParam(defaultValue = "0") int inicio) {

        if (!StringUtils.hasText(nombre) && !StringUtils.hasText(apellido)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica al menos nombre o apellido");
        }
        for (String texto : new String[] {nombre, apellido, lugar}) {
            if (texto != null && texto.length() > MAX_TEXTO) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Texto demasiado largo");
            }
        }
        if (nacimiento != null && nacimiento.length() > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "nacimiento demasiado largo");
        }
        if (limite < 1 || limite > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limite debe estar entre 1 y 100");
        }
        if (inicio < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "inicio no puede ser negativo");
        }
        return fuente.buscar(new CriteriosBusqueda(nombre, apellido, lugar, nacimiento, limite, inicio));
    }

    /** Ejemplo: /api/personas/Clemens-1/antepasados?generaciones=4 */
    @GetMapping("/{clave}/antepasados")
    public List<Persona> antepasados(
            @PathVariable String clave,
            @RequestParam(defaultValue = "3") int generaciones) {

        if (!CLAVE_WIKITREE.matcher(clave).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "clave no valida");
        }
        if (generaciones < 1 || generaciones > 10) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "generaciones debe estar entre 1 y 10");
        }
        return fuente.antepasados(clave, generaciones);
    }

    @ExceptionHandler(FuenteNoDisponibleException.class)
    public ProblemDetail fuenteNoDisponible(FuenteNoDisponibleException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, e.getMessage());
    }
}
