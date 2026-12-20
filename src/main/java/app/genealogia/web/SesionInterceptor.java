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
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Deja pasar solo a usuarios con sesion iniciada: pregunta a Supabase si el token
 * que manda el navegador (Authorization: Bearer ...) pertenece a una cuenta.
 *
 * Falla cerrado: sin SUPABASE_URL y SUPABASE_ANON_KEY responde 503 (salvo AUTH_DISABLED=true).
 * Solo consulta a Supabase tokens con forma de JWT, guarda 60 s las sesiones validas, limita
 * a 60 por minuto las consultas de tokens nuevos y a 30 por minuto las peticiones de cada sesion
 * (cada una gasta cuota de WikiTree).
 */
@Component
public class SesionInterceptor implements HandlerInterceptor {

    private static final String PREFIJO = "Bearer ";
    private static final int MAX_LONGITUD_TOKEN = 4096;
    private static final Pattern FORMA_JWT = Pattern.compile("^[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]*$");
    private static final long VIGENCIA_SESION_MS = 60_000;
    private static final int MAX_SESIONES_EN_MEMORIA = 1_000;
    private static final int MAX_COMPROBACIONES_POR_MINUTO = 60;
    private static final int MAX_PETICIONES_POR_SESION_Y_MINUTO = 30;

    private final SupabaseProperties supabase;
    private final RestClient restClient;
    private final LimitadorPeticiones limitador;
    private final ConcurrentHashMap<String, Long> sesionesValidas = new ConcurrentHashMap<>();

    public SesionInterceptor(SupabaseProperties supabase, RestClient.Builder builder, LimitadorPeticiones limitador) {
        this.supabase = supabase;
        this.restClient = builder.build();
        this.limitador = limitador;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        // Las peticiones previas de CORS (OPTIONS) llegan sin token
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        if (!supabase.configurado()) {
            if (supabase.authDisabled()) {
                return true;
            }
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Autenticacion no configurada");
            return false;
        }

        String autorizacion = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (autorizacion == null || !autorizacion.startsWith(PREFIJO)) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Hace falta iniciar sesion");
            return false;
        }
        String token = autorizacion.substring(PREFIJO.length()).trim();
        if (token.length() > MAX_LONGITUD_TOKEN || !FORMA_JWT.matcher(token).matches()) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Sesion no valida");
            return false;
        }

        String huella = huella(token);
        long ahora = System.currentTimeMillis();
        Long caduca = sesionesValidas.get(huella);
        if (caduca == null || caduca < ahora) {
            if (!limitador.permitir("comprobaciones", MAX_COMPROBACIONES_POR_MINUTO)) {
                response.sendError(429, "Demasiadas peticiones");
                return false;
            }
            try {
                restClient.get()
                        .uri(supabase.url().replaceAll("/+$", "") + "/auth/v1/user")
                        .header("apikey", supabase.anonKey())
                        .header(HttpHeaders.AUTHORIZATION, PREFIJO + token)
                        .retrieve()
                        .toBodilessEntity();
            } catch (HttpClientErrorException e) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Sesion no valida");
                return false;
            } catch (RestClientException e) {
                response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "No se pudo comprobar la sesion");
                return false;
            }
            if (sesionesValidas.size() >= MAX_SESIONES_EN_MEMORIA) {
                sesionesValidas.clear();
            }
            sesionesValidas.put(huella, ahora + VIGENCIA_SESION_MS);
        }

        if (!limitador.permitir("sesion:" + huella, MAX_PETICIONES_POR_SESION_Y_MINUTO)) {
            response.sendError(429, "Demasiadas peticiones");
            return false;
        }
        return true;
    }

    private static String huella(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
