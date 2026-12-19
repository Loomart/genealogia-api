package app.genealogia.web;

import app.genealogia.config.SupabaseProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * Deja pasar solo a usuarios con sesion iniciada: pregunta a Supabase si el token
 * que manda el navegador (Authorization: Bearer ...) pertenece a una cuenta.
 */
@Component
public class SesionInterceptor implements HandlerInterceptor {

    private static final String PREFIJO = "Bearer ";

    private final SupabaseProperties supabase;
    private final RestClient restClient;

    public SesionInterceptor(SupabaseProperties supabase, RestClient.Builder builder) {
        this.supabase = supabase;
        this.restClient = builder.build();
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        // Las peticiones previas de CORS (OPTIONS) llegan sin token
        if (!supabase.configurado() || HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        String autorizacion = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (autorizacion == null || !autorizacion.startsWith(PREFIJO)) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Hace falta iniciar sesion");
            return false;
        }

        try {
            restClient.get()
                    .uri(supabase.url().replaceAll("/+$", "") + "/auth/v1/user")
                    .header("apikey", supabase.anonKey())
                    .header(HttpHeaders.AUTHORIZATION, autorizacion)
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (HttpClientErrorException e) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Sesion no valida");
            return false;
        } catch (RestClientException e) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "No se pudo comprobar la sesion");
            return false;
        }
    }
}
