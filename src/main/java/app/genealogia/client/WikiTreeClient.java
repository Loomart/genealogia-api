package app.genealogia.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import app.genealogia.config.WikiTreeProperties;
import app.genealogia.model.Persona;
import app.genealogia.model.ResultadoBusqueda;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cliente de la API publica de WikiTree (https://github.com/wikitree/wikitree-api).
 * Solo devuelve perfiles publicos: los de personas vivas o privadas llegan vacios.
 */
@Component
public class WikiTreeClient implements FuenteGenealogica {

    private static final String CAMPOS = String.join(",",
            "Id", "Name", "FirstName", "MiddleName", "LastNameAtBirth", "LastNameCurrent",
            "Gender", "BirthDate", "BirthLocation", "DeathDate", "DeathLocation", "Father", "Mother");

    private static final String FECHA_VACIA = "0000-00-00";

    private final RestClient restClient;
    private final ObjectMapper mapper;
    private final WikiTreeProperties propiedades;

    public WikiTreeClient(RestClient.Builder builder, ObjectMapper mapper, WikiTreeProperties propiedades) {
        this.restClient = builder.baseUrl(propiedades.baseUrl()).build();
        this.mapper = mapper;
        this.propiedades = propiedades;
    }

    @Override
    public ResultadoBusqueda buscar(CriteriosBusqueda criterios) {
        MultiValueMap<String, String> parametros = new LinkedMultiValueMap<>();
        parametros.add("action", "searchPerson");
        agregarSiHayTexto(parametros, "FirstName", criterios.nombre());
        agregarSiHayTexto(parametros, "LastName", criterios.apellido());
        agregarSiHayTexto(parametros, "BirthLocation", criterios.lugarNacimiento());
        agregarSiHayTexto(parametros, "BirthDate", criterios.fechaNacimiento());
        parametros.add("limit", String.valueOf(criterios.limite()));
        parametros.add("start", String.valueOf(criterios.inicio()));
        parametros.add("fields", CAMPOS);

        JsonNode respuesta = llamar(parametros);

        List<Persona> personas = new ArrayList<>();
        for (JsonNode coincidencia : respuesta.path("matches")) {
            personas.add(aPersona(coincidencia));
        }
        return new ResultadoBusqueda(
                respuesta.path("total").asInt(personas.size()),
                respuesta.path("start").asInt(criterios.inicio()),
                respuesta.path("limit").asInt(criterios.limite()),
                personas);
    }

    @Override
    public List<Persona> antepasados(String clave, int generaciones) {
        MultiValueMap<String, String> parametros = new LinkedMultiValueMap<>();
        parametros.add("action", "getPeople");
        parametros.add("keys", clave);
        parametros.add("ancestors", String.valueOf(generaciones));
        parametros.add("fields", CAMPOS);

        JsonNode respuesta = llamar(parametros);

        List<Persona> personas = new ArrayList<>();
        // "people" es un objeto indexado por Id; si no hay nadie, llega como lista vacia
        for (JsonNode persona : respuesta.path("people")) {
            personas.add(aPersona(persona));
        }
        return personas;
    }

    private JsonNode llamar(MultiValueMap<String, String> parametros) {
        if (StringUtils.hasText(propiedades.appId())) {
            parametros.add("appId", propiedades.appId());
        }

        String cuerpo;
        try {
            cuerpo = restClient.get()
                    .uri(uri -> {
                        // Cada valor va como variable de plantilla: se codifica entero (& = + # ...)
                        // y no puede colar parametros extra en la peticion a WikiTree.
                        Map<String, Object> variables = new HashMap<>();
                        int n = 0;
                        for (Map.Entry<String, List<String>> par : parametros.entrySet()) {
                            for (String valor : par.getValue()) {
                                String variable = "v" + n++;
                                uri.queryParam(par.getKey(), "{" + variable + "}");
                                variables.put(variable, valor);
                            }
                        }
                        return uri.build(variables);
                    })
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException e) {
            throw new FuenteNoDisponibleException("No se pudo contactar con WikiTree", e);
        }

        JsonNode raiz;
        try {
            raiz = mapper.readTree(cuerpo == null ? "" : cuerpo);
        } catch (JsonProcessingException e) {
            throw new FuenteNoDisponibleException("WikiTree devolvio una respuesta que no es JSON", e);
        }

        // La API envuelve cada respuesta en una lista de un solo elemento
        JsonNode respuesta = raiz.isArray() ? raiz.path(0) : raiz;
        if (respuesta.isMissingNode() || respuesta.isNull()) {
            throw new FuenteNoDisponibleException("WikiTree devolvio una respuesta vacia");
        }

        // Sin error, "status" vale 0 (searchPerson) o cadena vacia (getPeople)
        String estado = respuesta.path("status").asText("");
        if (!estado.isEmpty() && !"0".equals(estado)) {
            throw new FuenteNoDisponibleException("WikiTree respondio con un error: " + estado);
        }
        return respuesta;
    }

    private Persona aPersona(JsonNode nodo) {
        String clave = texto(nodo, "Name");
        String nombre = unir(texto(nodo, "FirstName"), texto(nodo, "MiddleName"));
        return new Persona(
                nodo.path("Id").asLong(),
                clave,
                nombre,
                texto(nodo, "LastNameAtBirth"),
                texto(nodo, "LastNameCurrent"),
                texto(nodo, "Gender"),
                fecha(nodo, "BirthDate"),
                texto(nodo, "BirthLocation"),
                fecha(nodo, "DeathDate"),
                texto(nodo, "DeathLocation"),
                idPariente(nodo, "Father"),
                idPariente(nodo, "Mother"),
                clave == null ? null : "https://www.wikitree.com/wiki/" + clave);
    }

    private static void agregarSiHayTexto(MultiValueMap<String, String> parametros, String nombre, String valor) {
        if (StringUtils.hasText(valor)) {
            parametros.add(nombre, valor.trim());
        }
    }

    private static String texto(JsonNode nodo, String campo) {
        String valor = nodo.path(campo).asText("");
        return valor.isBlank() ? null : valor;
    }

    private static String fecha(JsonNode nodo, String campo) {
        String valor = texto(nodo, campo);
        return FECHA_VACIA.equals(valor) ? null : valor;
    }

    private static Long idPariente(JsonNode nodo, String campo) {
        long id = nodo.path(campo).asLong(0);
        return id > 0 ? id : null;
    }

    private static String unir(String primero, String segundo) {
        if (primero == null) {
            return segundo;
        }
        return segundo == null ? primero : primero + " " + segundo;
    }
}
