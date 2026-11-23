package com.example.aitoolkit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code httpsPort} unset (null) means that plain HTTP requests are not redirected. */
@ConfigurationProperties(prefix = "security")
public record SecurityProperties(Integer httpsPort) {}
