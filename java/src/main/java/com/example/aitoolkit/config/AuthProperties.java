package com.example.aitoolkit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Token validation settings. The defaults are the placeholders of the .NET {@code
 * appsettings.json}; the real values are injected at deployment from the secret store (Key Vault).
 */
@ConfigurationProperties(prefix = "auth")
public record AuthProperties(
    @DefaultValue("https://your-identity-provider.com") String authority,
    @DefaultValue("ai-toolkit-api") String audience,
    @DefaultValue("https://your-identity-provider.com") String issuer,
    @DefaultValue("your-secret-key-here-minimum-32-characters-long") String secret,
    @DefaultValue("true") boolean requireHttpsMetadata,
    @DefaultValue("false") boolean localAnonymousAccess) {}
