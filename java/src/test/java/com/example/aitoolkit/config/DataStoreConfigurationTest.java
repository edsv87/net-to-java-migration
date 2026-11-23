package com.example.aitoolkit.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.zaxxer.hikari.HikariDataSource;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.LoggerFactory;

class DataStoreConfigurationTest {

  private static final String POSTGRES_URL = "jdbc:postgresql://db.invalid:5432/otherdb";
  private static final DatabaseProperties IN_MEMORY = new DatabaseProperties("InMemory", "u", "p");
  private static final DatabaseProperties POSTGRES =
      new DatabaseProperties(POSTGRES_URL, "user-xyz", "pw-xyz");

  private final DataStoreConfiguration configuration = new DataStoreConfiguration();
  private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
  private final Logger logger = (Logger) LoggerFactory.getLogger(DataStoreConfiguration.class);

  @BeforeEach
  void captureLogs() {
    logs.start();
    logger.addAppender(logs);
  }

  @AfterEach
  void stopCapturingLogs() {
    logger.detachAppender(logs);
    logs.stop();
  }

  static Stream<Arguments> selectionCases() {
    return Stream.of(
        Arguments.of(null, true),
        Arguments.of("", true),
        Arguments.of("InMemory", true),
        Arguments.of("Host=localhost;Database=InMemory", true),
        Arguments.of("jdbc:postgresql://host:5432/InMemoryDb", true),
        // as in .NET: IsNullOrEmpty is false for spaces, and Contains is case-sensitive
        Arguments.of("   ", false),
        Arguments.of("inmemory", false),
        Arguments.of("jdbc:postgresql://localhost:5432/aitoolkitdb", false));
  }

  @ParameterizedTest(name = "[{index}] \"{0}\" selects the in-memory store: {1}")
  @MethodSource("selectionCases")
  void selectsTheStoreLikeTheDotNetApplication(String url, boolean inMemory) {
    assertThat(DataStoreConfiguration.usesInMemoryStore(url)).isEqualTo(inMemory);
  }

  @Test
  void fallbackUsesAnH2MemoryDatabaseAndLogsTheChoice() {
    try (HikariDataSource pool = (HikariDataSource) configuration.dataSource(IN_MEMORY)) {
      assertThat(pool.getJdbcUrl()).startsWith("jdbc:h2:mem:DefaultDb").contains("MODE=PostgreSQL");
      assertThat(pool.getUsername()).isEqualTo("sa");
    }

    assertThat(logs.list)
        .extracting(ILoggingEvent::getLevel, ILoggingEvent::getFormattedMessage)
        .containsExactly(tuple(Level.INFO, "Using in-memory data store"));
  }

  @Test
  void postgresUsesTheConfiguredConnectionAndLogsTheChoice() {
    try (HikariDataSource pool = (HikariDataSource) configuration.dataSource(POSTGRES)) {
      assertThat(pool.getJdbcUrl()).isEqualTo(POSTGRES_URL);
      assertThat(pool.getUsername()).isEqualTo("user-xyz");
      assertThat(pool.getPassword()).isEqualTo("pw-xyz");
    }

    assertThat(logs.list)
        .extracting(ILoggingEvent::getLevel, ILoggingEvent::getFormattedMessage)
        .containsExactly(tuple(Level.INFO, "Using PostgreSQL data store"));
  }

  @Test
  void neverLogsTheAddressOrTheCredentials() {
    configuration.dataSource(POSTGRES);
    configuration.dataSource(IN_MEMORY);

    assertThat(logs.list)
        .extracting(ILoggingEvent::getFormattedMessage)
        .hasSize(2)
        .allSatisfy(message ->
            assertThat(message)
                .doesNotContain("jdbc:", "db.invalid", "user-xyz", "pw-xyz", "DefaultDb"));
  }

  @Test
  void hibernateCreatesTheSchemaOnlyInTheFallbackStore() {
    Map<String, Object> properties = new HashMap<>();

    configuration.hibernateProperties(IN_MEMORY).customize(properties);

    assertThat(properties).containsEntry("hibernate.hbm2ddl.auto", "create-drop");
  }

  @Test
  void hibernateOnlyValidatesTheSchemaOnPostgres() {
    Map<String, Object> properties = new HashMap<>();

    configuration.hibernateProperties(POSTGRES).customize(properties);

    assertThat(properties).containsEntry("hibernate.hbm2ddl.auto", "validate");
  }

  @Test
  void hibernateUsesTheExistingQuotedNamesAsWritten() {
    Map<String, Object> properties = new HashMap<>();

    configuration.hibernateProperties(POSTGRES).customize(properties);

    assertThat(properties)
        .containsEntry("hibernate.globally_quoted_identifiers", "true")
        .containsEntry(
            "hibernate.physical_naming_strategy",
            "org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl");
  }

  @Test
  void flywayDoesNotMigrateTheFallbackStore() {
    Flyway flyway = mock(Flyway.class);

    configuration.flywayMigrationStrategy(IN_MEMORY).migrate(flyway);

    verifyNoInteractions(flyway);
  }

  @Test
  void flywayMigratesPostgres() {
    Flyway flyway = mock(Flyway.class);

    configuration.flywayMigrationStrategy(POSTGRES).migrate(flyway);

    verify(flyway).migrate();
  }
}
