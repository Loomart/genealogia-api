package app.genealogia.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/**
 * Proyecto de Supabase que gestiona las cuentas. Sin configurar, el API se niega a responder
 * (503), salvo que se pida expresamente con AUTH_DISABLED=true (solo para desarrollo local).
 */
@ConfigurationProperties(prefix = "supabase")
public record SupabaseProperties(String url, String anonKey, boolean authDisabled) {

    public boolean configurado() {
        return StringUtils.hasText(url) && StringUtils.hasText(anonKey);
    }
}
