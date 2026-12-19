package app.genealogia.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/** Proyecto de Supabase que gestiona las cuentas. Sin configurar, el API queda abierto. */
@ConfigurationProperties(prefix = "supabase")
public record SupabaseProperties(String url, String anonKey) {

    public boolean configurado() {
        return StringUtils.hasText(url) && StringUtils.hasText(anonKey);
    }
}
