package com.example.aitoolkit.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * The limits that the database itself enforces on the table created by the Flyway script: column
 * lengths, not-null columns, the unique tracking number and the identity key. Rows are inserted
 * with plain SQL on purpose, so the application's own validation cannot hide a missing limit.
 */
@SpringBootTest
@Testcontainers
class FlywaySchemaConstraintsIT {

  @Container
  static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16.16-alpine");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("database.url", POSTGRES::getJdbcUrl);
    registry.add("database.username", POSTGRES::getUsername);
    registry.add("database.password", POSTGRES::getPassword);
  }

  private static final List<String> COLUMNS =
      List.of(
          "TrackingNumber",
          "ShipmentReference",
          "OriginWarehouse",
          "FinalDestination",
          "CurrentStatus",
          "CreatedAt",
          "CreatedBy");
  private static final String INSERT =
      "insert into \"Packages\" (\"TrackingNumber\", \"ShipmentReference\", \"OriginWarehouse\","
          + " \"FinalDestination\", \"CurrentStatus\", \"CreatedAt\", \"CreatedBy\")"
          + " values (?, ?, ?, ?, ?, ?, ?)";
  private static final AtomicInteger SEQUENCE = new AtomicInteger();

  private final JdbcTemplate jdbc;

  @Autowired
  FlywaySchemaConstraintsIT(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @BeforeEach
  void emptyTheTable() {
    jdbc.update("delete from \"Packages\"");
  }

  /** Inserts a valid row in which one column has the given value. */
  private void insertWith(String column, Object value) {
    Map<String, Object> row = new LinkedHashMap<>();
    row.put("TrackingNumber", "PKG-" + SEQUENCE.incrementAndGet());
    row.put("ShipmentReference", "SHIP-1");
    row.put("OriginWarehouse", "Hamburg Hub");
    row.put("FinalDestination", "Berlin Hub");
    row.put("CurrentStatus", "Created");
    row.put("CreatedAt", OffsetDateTime.parse("2026-01-01T10:00:00Z"));
    row.put("CreatedBy", "alice");
    row.put(column, value);
    jdbc.update(INSERT, COLUMNS.stream().map(row::get).toArray());
  }

  private int rowCount() {
    return jdbc.queryForObject("select count(*) from \"Packages\"", Integer.class);
  }

  @ParameterizedTest(name = "{0} accepts {1} characters")
  @CsvSource({
    "TrackingNumber, 50",
    "ShipmentReference, 100",
    "OriginWarehouse, 200",
    "FinalDestination, 200",
    "CurrentStatus, 50",
    "CreatedBy, 200"
  })
  void acceptsAValueOfTheMaximumLength(String column, int maximum) {
    insertWith(column, "x".repeat(maximum));

    assertThat(rowCount()).isEqualTo(1);
  }

  @ParameterizedTest(name = "{0} rejects {1} characters plus one")
  @CsvSource({
    "TrackingNumber, 50",
    "ShipmentReference, 100",
    "OriginWarehouse, 200",
    "FinalDestination, 200",
    "CurrentStatus, 50",
    "CreatedBy, 200"
  })
  void rejectsAValueOneCharacterLongerThanTheMaximum(String column, int maximum) {
    assertThatThrownBy(() -> insertWith(column, "x".repeat(maximum + 1)))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("value too long");
    assertThat(rowCount()).isZero();
  }

  @ParameterizedTest(name = "{0} is not nullable")
  @ValueSource(
      strings = {
        "TrackingNumber",
        "OriginWarehouse",
        "FinalDestination",
        "CurrentStatus",
        "CreatedAt",
        "CreatedBy"
      })
  void rejectsANullInAColumnThatIsNotNullable(String column) {
    assertThatThrownBy(() -> insertWith(column, null))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("null value");
  }

  @Test
  void acceptsANullShipmentReference() {
    insertWith("ShipmentReference", null);

    assertThat(rowCount()).isEqualTo(1);
  }

  @Test
  void rejectsADuplicateTrackingNumber() {
    insertWith("TrackingNumber", "PKG-12345");

    assertThatThrownBy(() -> insertWith("TrackingNumber", "PKG-12345"))
        .isInstanceOf(DuplicateKeyException.class);
    assertThat(rowCount()).isEqualTo(1);
  }

  @Test
  void generatesTheIdAndAlsoAcceptsAnExplicitOneLikeEfCoreDoes() {
    insertWith("ShipmentReference", "generated id");
    jdbc.update(
        "insert into \"Packages\" (\"Id\", \"TrackingNumber\", \"OriginWarehouse\","
            + " \"FinalDestination\", \"CurrentStatus\", \"CreatedAt\", \"CreatedBy\")"
            + " values (?, ?, ?, ?, ?, ?, ?)",
        900_000,
        "PKG-EXPLICIT",
        "Hub A",
        "Hub B",
        "Created",
        OffsetDateTime.parse("2026-01-01T10:00:00Z"),
        "System");

    assertThat(jdbc.queryForList("select \"Id\" from \"Packages\" order by \"Id\"", Integer.class))
        .hasSize(2)
        .last()
        .isEqualTo(900_000);
    assertThat(
            jdbc.queryForObject(
                "select \"Id\" from \"Packages\" where \"ShipmentReference\" = 'generated id'",
                Integer.class))
        .isPositive();
  }

  @Test
  void storesCreatedAtWithATimeZone() {
    assertThat(PostgresSchema.columns(jdbc, "Packages"))
        .filteredOn(column -> "CreatedAt".equals(column.get("column_name")))
        .singleElement()
        .satisfies(
            column -> assertThat(column).containsEntry("data_type", "timestamp with time zone"));
  }

  @Test
  void flywayCreatedThisSchemaWithItsFirstScript() {
    assertThat(
            jdbc.queryForObject(
                "select count(*) from flyway_schema_history where version = '1' and success",
                Integer.class))
        .isEqualTo(1);
  }
}
