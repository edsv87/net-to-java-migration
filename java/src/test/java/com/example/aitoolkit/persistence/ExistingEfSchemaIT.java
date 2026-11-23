package com.example.aitoolkit.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.Instant;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.CoreMigrationType;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * The application started on a database that the .NET service created and used (EF Core migration,
 * a migration history row, Packages rows, an unrelated SampleEntities table with a row). Flyway has
 * to baseline it without touching anything, and Hibernate has to accept the schema.
 */
@SpringBootTest
@Testcontainers
class ExistingEfSchemaIT {

  @Container
  static final PostgreSQLContainer POSTGRES =
      new PostgreSQLContainer("postgres:16.16-alpine")
          .withInitScript("db/ef-created/ef-created-schema.sql");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("database.url", POSTGRES::getJdbcUrl);
    registry.add("database.username", POSTGRES::getUsername);
    registry.add("database.password", POSTGRES::getPassword);
  }

  private final JdbcTemplate jdbc;
  private final Flyway flyway;
  private final PackageRepository repository;

  @Autowired
  ExistingEfSchemaIT(JdbcTemplate jdbc, Flyway flyway, PackageRepository repository) {
    this.jdbc = jdbc;
    this.flyway = flyway;
    this.repository = repository;
  }

  @Test
  void flywayBaselinesAtVersionOneInsteadOfRunningTheScript() {
    MigrationInfo current = flyway.info().current();

    assertThat(current.getVersion().getVersion()).isEqualTo("1");
    assertThat(current.getType()).isEqualTo(CoreMigrationType.BASELINE);
    assertThat(flyway.info().pending()).isEmpty();
  }

  @Test
  void createsNoTableExceptFlywaysOwnHistory() {
    assertThat(PostgresSchema.tables(jdbc))
        .containsExactly(
            "Packages", "SampleEntities", "__EFMigrationsHistory", "flyway_schema_history");
  }

  @Test
  void leavesTheSampleEntitiesTableAndItsRowUntouched() {
    assertThat(PostgresSchema.columns(jdbc, "SampleEntities"))
        .extracting(
            c -> c.get("column_name"),
            c -> c.get("data_type"),
            c -> c.get("character_maximum_length"),
            c -> c.get("is_nullable"))
        .containsExactly(
            tuple("Id", "integer", null, "NO"),
            tuple("Name", "character varying", 200, "NO"),
            tuple("Description", "character varying", 1000, "YES"),
            tuple("CreatedAt", "timestamp with time zone", null, "NO"));
    assertThat(jdbc.queryForList("select \"Name\", \"Description\" from \"SampleEntities\""))
        .singleElement()
        .satisfies(row -> {
          assertThat(row).containsEntry("Name", "Seeded sample");
          assertThat(row).containsEntry("Description", "kept as it is");
        });
  }

  @Test
  void leavesTheEfMigrationHistoryUntouched() {
    assertThat(
            jdbc.queryForList(
                "select \"MigrationId\", \"ProductVersion\" from \"__EFMigrationsHistory\""))
        .singleElement()
        .satisfies(row -> {
          assertThat(row).containsEntry("MigrationId", "20260130162434_AddPackageEntity");
          assertThat(row).containsEntry("ProductVersion", "10.0.2");
        });
  }

  @Test
  void readsThePackagesTheDotNetServiceWrote() {
    PackageEntity first = repository.findFirstByTrackingNumber("PKG-90001").orElseThrow();
    PackageEntity second = repository.findFirstByTrackingNumber("PKG-90002").orElseThrow();

    assertThat(first.getShipmentReference()).isEqualTo("SHIP-EF-1");
    assertThat(first.getOriginWarehouse()).isEqualTo("Hamburg Hub");
    assertThat(first.getCreatedBy()).isEqualTo("alice");
    assertThat(first.getCreatedAt()).isEqualTo(Instant.parse("2026-01-30T17:00:00.123456Z"));
    assertThat(second.getShipmentReference()).isNull();
    assertThat(second.getCreatedAt()).isEqualTo(Instant.parse("2026-01-31T08:30:00Z"));
  }

  @Test
  void newPackagesGetIdsAfterTheExistingOnes() {
    int highestExisting = repository.findFirstByTrackingNumber("PKG-90002").orElseThrow().getId();

    PackageEntity added =
        repository.save(
            new PackageEntity(
                "PKG-90003",
                null,
                "Hub A",
                "Hub B",
                "Created",
                Instant.parse("2026-02-01T00:00:00Z"),
                "System"));

    assertThat(added.getId()).isGreaterThan(highestExisting);
  }
}
