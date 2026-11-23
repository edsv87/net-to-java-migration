package com.example.aitoolkit.config;

import java.time.Instant;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.module.SimpleModule;

/**
 * The JSON contract of the .NET service. Names, case-insensitive input, nulls and unknown
 * properties are set with {@code spring.jackson.*} in {@code application.yml}; the timestamp format
 * needs code.
 */
@Configuration(proxyBeanMethods = false)
public class JsonConfiguration {

  @Bean
  JacksonModule dotNetTimestampModule() {
    return new SimpleModule("dotNetTimestamp")
        .addSerializer(Instant.class, new DotNetInstantSerializer());
  }
}
