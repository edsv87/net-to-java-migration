package com.example.aitoolkit.config;

import javax.sql.DataSource;
import org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Chooses the data store from {@code database.url} (ADR-004): PostgreSQL, or an in-memory H2
 * database when the value is empty or contains {@code InMemory}. The rule is the one of the .NET
 * application: {@code IsNullOrEmpty || Contains("InMemory")}, case-sensitive, so a value with only
 * spaces is not empty and selects PostgreSQL.
 */
@Configuration(proxyBeanMethods = false)
public class DataStoreConfiguration {

  private static final Logger log = LoggerFactory.getLogger(DataStoreConfiguration.class);

  static final String IN_MEMORY_URL = "jdbc:h2:mem:DefaultDb;DB_CLOSE_DELAY=-1;MODE=PostgreSQL";

  static boolean usesInMemoryStore(String url) {
    return url == null || url.isEmpty() || url.contains("InMemory");
  }

  /** The store in use is logged without its address or credentials. */
  @Bean
  DataSource dataSource(DatabaseProperties database) {
    if (usesInMemoryStore(database.url())) {
      log.info("Using in-memory data store");
      return DataSourceBuilder.create().url(IN_MEMORY_URL).username("sa").password("").build();
    }
    log.info("Using PostgreSQL data store");
    return DataSourceBuilder.create()
        .url(database.url())
        .username(database.username())
        .password(database.password())
        .build();
  }

  /**
   * The existing schema uses PascalCase quoted identifiers (ADR-003), so names are used exactly as
   * written and quoted. The schema is created for the in-memory store and only validated on
   * PostgreSQL, where Flyway owns it.
   */
  @Bean
  HibernatePropertiesCustomizer hibernateProperties(DatabaseProperties database) {
    String schemaMode = usesInMemoryStore(database.url()) ? "create-drop" : "validate";
    return properties -> {
      properties.put("hibernate.hbm2ddl.auto", schemaMode);
      properties.put("hibernate.globally_quoted_identifiers", "true");
      properties.put(
          "hibernate.physical_naming_strategy", PhysicalNamingStrategyStandardImpl.class.getName());
    };
  }

  /** Flyway migrates PostgreSQL only; the in-memory store gets its schema from Hibernate. */
  @Bean
  FlywayMigrationStrategy flywayMigrationStrategy(DatabaseProperties database) {
    boolean inMemory = usesInMemoryStore(database.url());
    return flyway -> {
      if (!inMemory) {
        flyway.migrate();
      }
    };
  }
}
