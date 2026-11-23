package com.example.aitoolkit.config;

import java.time.Clock;
import java.util.random.RandomGenerator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Typed settings and the injected time and randomness sources (ADR-014). */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({
  DatabaseProperties.class,
  AuthProperties.class,
  SecurityProperties.class,
  OpenApiProperties.class
})
public class PlatformConfiguration {

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  RandomGenerator randomGenerator() {
    return new ThreadSafeRandom();
  }
}
