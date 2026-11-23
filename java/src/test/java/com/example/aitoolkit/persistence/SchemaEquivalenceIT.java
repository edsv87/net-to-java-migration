package com.example.aitoolkit.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * A database created by the .NET EF Core migration and one created by the Flyway script V1 must
 * have the same {@code Packages} table, so the Java service can use either (ADR-003).
 */
@Testcontainers
class SchemaEquivalenceIT {

  @Container
  static final PostgreSQLContainer EF_CREATED =
      new PostgreSQLContainer("postgres:16.16-alpine")
          .withInitScript("db/ef-created/ef-created-schema.sql");

  @Container
  static final PostgreSQLContainer FLYWAY_CREATED =
      new PostgreSQLContainer("postgres:16.16-alpine");

  @BeforeAll
  static void migrateTheEmptyDatabaseWithFlyway() {
    Flyway.configure()
        .dataSource(
            FLYWAY_CREATED.getJdbcUrl(), FLYWAY_CREATED.getUsername(), FLYWAY_CREATED.getPassword())
        .load()
        .migrate();
  }

  private static JdbcTemplate jdbc(PostgreSQLContainer container) {
    return new JdbcTemplate(
        new DriverManagerDataSource(
            container.getJdbcUrl(), container.getUsername(), container.getPassword()));
  }

  @Test
  void theEfCreatedTableHasTheEightExpectedColumns() {
    assertThat(PostgresSchema.columns(jdbc(EF_CREATED), "Packages"))
        .extracting(column -> column.get("column_name"))
        .containsExactly(
            "Id",
            "TrackingNumber",
            "ShipmentReference",
            "OriginWarehouse",
            "FinalDestination",
            "CurrentStatus",
            "CreatedAt",
            "CreatedBy");
  }

  @Test
  void flywayCreatesTheSameColumnsAsEfCore() {
    assertThat(PostgresSchema.columns(jdbc(FLYWAY_CREATED), "Packages"))
        .isEqualTo(PostgresSchema.columns(jdbc(EF_CREATED), "Packages"));
  }

  @Test
  void flywayCreatesTheSamePrimaryKeyAsEfCore() {
    assertThat(PostgresSchema.keys(jdbc(EF_CREATED), "Packages"))
        .extracting(key -> key.get("constraint_name"))
        .containsExactly("PK_Packages");
    assertThat(PostgresSchema.keys(jdbc(FLYWAY_CREATED), "Packages"))
        .isEqualTo(PostgresSchema.keys(jdbc(EF_CREATED), "Packages"));
  }

  @Test
  void flywayCreatesTheSameIndexesAsEfCore() {
    assertThat(PostgresSchema.indexes(jdbc(EF_CREATED), "Packages"))
        .extracting(index -> index.get("indexname"))
        .containsExactly("IX_Packages_TrackingNumber", "PK_Packages");
    assertThat(PostgresSchema.indexes(jdbc(FLYWAY_CREATED), "Packages"))
        .isEqualTo(PostgresSchema.indexes(jdbc(EF_CREATED), "Packages"));
  }

  @Test
  void theTrackingNumberIndexIsUnique() {
    assertThat(PostgresSchema.indexes(jdbc(FLYWAY_CREATED), "Packages"))
        .filteredOn(index -> "IX_Packages_TrackingNumber".equals(index.get("indexname")))
        .singleElement()
        .satisfies(
            index -> assertThat((String) index.get("indexdef")).startsWith("CREATE UNIQUE INDEX"));
  }
}
