package com.example.aitoolkit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Database settings. A blank {@code url}, or one that contains {@code InMemory}, selects the
 * in-memory fallback store. The defaults are the placeholders of the .NET {@code appsettings.json};
 * the real values are injected at deployment from the secret store (Key Vault).
 */
@ConfigurationProperties(prefix = "database")
public record DatabaseProperties(
    @DefaultValue("jdbc:postgresql://localhost:5432/aitoolkitdb") String url,
    @DefaultValue("postgres") String username,
    @DefaultValue("postgres") String password) {}
