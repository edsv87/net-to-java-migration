package com.example.aitoolkit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "openapi")
public record OpenApiProperties(@DefaultValue("true") boolean enabled) {}
