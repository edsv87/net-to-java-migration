package com.example.aitoolkit.config;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

class PropertiesBindingTest {

  /**
   * Replaces the real process environment first, before the settings files are loaded, so no test
   * depends on the machine it runs on.
   */
  private static ApplicationContextRunner withEnvironment(Map<String, Object> environment) {
    return new ApplicationContextRunner()
        .withInitializer(context ->
            context
                .getEnvironment()
                .getPropertySources()
                .replace(
                    StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                    new SystemEnvironmentPropertySource(
                        StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, environment)))
        .withInitializer(new ConfigDataApplicationContextInitializer())
        .withUserConfiguration(PlatformConfiguration.class);
  }

  @Test
  void usesTheDotNetDefaultsWhenNothingIsConfigured() {
    withEnvironment(Map.of())
        .run(context -> {
          assertThat(context).hasNotFailed();
          assertThat(context.getBean(DatabaseProperties.class))
              .isEqualTo(
                  new DatabaseProperties(
                      "jdbc:postgresql://localhost:5432/aitoolkitdb", "postgres", "postgres"));
          assertThat(context.getBean(AuthProperties.class))
              .isEqualTo(
                  new AuthProperties(
                      "https://your-identity-provider.com",
                      "ai-toolkit-api",
                      "https://your-identity-provider.com",
                      "your-secret-key-here-minimum-32-characters-long",
                      true,
                      false));
          assertThat(context.getBean(SecurityProperties.class).httpsPort()).isNull();
          assertThat(context.getBean(OpenApiProperties.class).enabled()).isTrue();
        });
  }

  @Test
  void readsEveryKeyFromItsPropertyName() {
    withEnvironment(Map.of())
        .withPropertyValues(
            "database.url=InMemory",
            "database.username=user-from-property",
            "database.password=password-from-property",
            "auth.authority=https://idp.invalid",
            "auth.audience=audience-from-property",
            "auth.issuer=issuer-from-property",
            "auth.secret=secret-from-property",
            "auth.require-https-metadata=false",
            "auth.local-anonymous-access=true",
            "security.https-port=8443",
            "openapi.enabled=false")
        .run(context -> {
          assertThat(context.getBean(DatabaseProperties.class))
              .isEqualTo(
                  new DatabaseProperties(
                      "InMemory", "user-from-property", "password-from-property"));
          assertThat(context.getBean(AuthProperties.class))
              .isEqualTo(
                  new AuthProperties(
                      "https://idp.invalid",
                      "audience-from-property",
                      "issuer-from-property",
                      "secret-from-property",
                      false,
                      true));
          assertThat(context.getBean(SecurityProperties.class).httpsPort()).isEqualTo(8443);
          assertThat(context.getBean(OpenApiProperties.class).enabled()).isFalse();
        });
  }

  @Test
  void readsEveryKeyFromItsEnvironmentVariable() {
    Map<String, Object> environment =
        Map.ofEntries(
            entry("DATABASE_URL", "jdbc:postgresql://db.invalid:5432/other"),
            entry("DATABASE_USERNAME", "user-from-env"),
            entry("DATABASE_PASSWORD", "password-from-env"),
            entry("AUTH_AUTHORITY", "https://idp-env.invalid"),
            entry("AUTH_AUDIENCE", "audience-from-env"),
            entry("AUTH_ISSUER", "issuer-from-env"),
            entry("AUTH_SECRET", "secret-from-env"),
            entry("AUTH_REQUIRE_HTTPS_METADATA", "false"),
            entry("AUTH_LOCAL_ANONYMOUS_ACCESS", "true"),
            entry("SECURITY_HTTPS_PORT", "443"),
            entry("OPENAPI_ENABLED", "false"));

    withEnvironment(environment)
        .run(context -> {
          assertThat(context.getBean(DatabaseProperties.class))
              .isEqualTo(
                  new DatabaseProperties(
                      "jdbc:postgresql://db.invalid:5432/other",
                      "user-from-env",
                      "password-from-env"));
          assertThat(context.getBean(AuthProperties.class))
              .isEqualTo(
                  new AuthProperties(
                      "https://idp-env.invalid",
                      "audience-from-env",
                      "issuer-from-env",
                      "secret-from-env",
                      false,
                      true));
          assertThat(context.getBean(SecurityProperties.class).httpsPort()).isEqualTo(443);
          assertThat(context.getBean(OpenApiProperties.class).enabled()).isFalse();
        });
  }

  @Test
  void keepsTheBaseLogLevelsWithoutTheLocalProfile() {
    withEnvironment(Map.of())
        .run(context -> {
          var environment = context.getEnvironment();
          assertThat(environment.getProperty("logging.level.root")).isEqualTo("INFO");
          assertThat(environment.getProperty("logging.level.org.springframework.web"))
              .isEqualTo("WARN");
          assertThat(environment.getProperty("logging.level.com.example.aitoolkit")).isNull();
          assertThat(context.getBean(AuthProperties.class).requireHttpsMetadata()).isTrue();
        });
  }

  @Test
  void localProfileRelaxesMetadataHttpsAndRaisesTheApplicationLogLevel() {
    withEnvironment(Map.of("SPRING_PROFILES_ACTIVE", "local"))
        .run(context -> {
          var environment = context.getEnvironment();
          assertThat(context.getBean(AuthProperties.class).requireHttpsMetadata()).isFalse();
          assertThat(environment.getProperty("logging.level.com.example.aitoolkit"))
              .isEqualTo("DEBUG");
          assertThat(environment.getProperty("logging.level.org.springframework.web"))
              .isEqualTo("INFO");
          assertThat(context.getBean(AuthProperties.class).localAnonymousAccess()).isFalse();
        });
  }
}
