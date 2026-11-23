package com.example.aitoolkit.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;

// A blank URL (not "InMemory") gives this class its own Spring context. The startup log line
// is then written while this class captures output, not in a context cached by another test.
@SpringBootTest(properties = "database.url=")
@ExtendWith(OutputCaptureExtension.class)
class DataStoreInMemoryIT {

  private final DataSource dataSource;
  private final JdbcTemplate jdbc;

  @Autowired
  DataStoreInMemoryIT(DataSource dataSource, JdbcTemplate jdbc) {
    this.dataSource = dataSource;
    this.jdbc = jdbc;
  }

  @Test
  void startsOnAnH2MemoryDatabase() throws SQLException {
    try (Connection connection = dataSource.getConnection()) {
      assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("H2");
      assertThat(connection.getMetaData().getURL()).contains("DefaultDb");
    }
  }

  @Test
  void doesNotRunFlywayOnTheFallbackStore() {
    Integer historyTables =
        jdbc.queryForObject(
            "select count(*) from information_schema.tables where lower(table_name) = 'flyway_schema_history'",
            Integer.class);

    assertThat(historyTables).isZero();
  }

  @Test
  void logsTheStoreInUseWithoutItsAddress(CapturedOutput output) {
    assertThat(output.getAll()).contains("Using in-memory data store");
    assertThat(output.getAll().lines().filter(line -> line.contains("DataStoreConfiguration")))
        .isNotEmpty()
        .allSatisfy(line -> assertThat(line).doesNotContain("jdbc:"));
  }
}
