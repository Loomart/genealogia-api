package app.genealogia.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "wikitree")
public record WikiTreeProperties(String baseUrl, String appId) {
}
