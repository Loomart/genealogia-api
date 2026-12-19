package app.genealogia.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Raiz del servicio: la usa Render para comprobar que el API esta en pie. */
@RestController
public class EstadoController {

    @GetMapping("/")
    public Map<String, String> estado() {
        return Map.of("servicio", "genealogia-api", "estado", "ok");
    }
}
