package com.example.aitoolkit.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class DataStorePostgresIT {

  @Container
  static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16.16-alpine");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("database.url", POSTGRES::getJdbcUrl);
    registry.add("database.username", POSTGRES::getUsername);
    registry.add("database.password", POSTGRES::getPassword);
  }

  private final DataSource dataSource;
  private final Flyway flyway;

  @Autowired
  DataStorePostgresIT(DataSource dataSource, Flyway flyway) {
    this.dataSource = dataSource;
    this.flyway = flyway;
  }

  @Test
  void startsOnPostgres() throws SQLException {
    try (Connection connection = dataSource.getConnection()) {
      assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
      assertThat(connection.getMetaData().getDatabaseMajorVersion()).isEqualTo(16);
    }
  }

  @Test
  void runsFlywayAndAppliesTheSchemaScript() {
    assertThat(flyway.info().applied()).hasSize(1);
    assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("1");
  }

  @Test
  void logsTheStoreInUseWithoutItsAddressOrCredentials(CapturedOutput output) {
    assertThat(output.getAll()).contains("Using PostgreSQL data store");
    assertThat(output.getAll().lines().filter(line -> line.contains("DataStoreConfiguration")))
        .isNotEmpty()
        .allSatisfy(line ->
            assertThat(line)
                .doesNotContain(POSTGRES.getJdbcUrl(), POSTGRES.getPassword(), "jdbc:"));
  }
}
