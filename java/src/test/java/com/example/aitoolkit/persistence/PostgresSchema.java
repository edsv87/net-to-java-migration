package com.example.aitoolkit.persistence;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;

/** Reads the structure of tables from PostgreSQL's catalog, so schemas can be compared. */
final class PostgresSchema {

  private PostgresSchema() {}

  static List<Map<String, Object>> columns(JdbcTemplate jdbc, String table) {
    return jdbc.queryForList(
        """
        select column_name, ordinal_position, data_type, character_maximum_length,
               is_nullable, is_identity, identity_generation, datetime_precision
        from information_schema.columns
        where table_schema = 'public' and table_name = ?
        order by ordinal_position
        """,
        table);
  }

  /** Primary key and unique constraints. Not-null checks are left out: their names contain ids. */
  static List<Map<String, Object>> keys(JdbcTemplate jdbc, String table) {
    return jdbc.queryForList(
        """
        select constraint_name, constraint_type
        from information_schema.table_constraints
        where table_schema = 'public' and table_name = ?
          and constraint_type in ('PRIMARY KEY', 'UNIQUE')
        order by constraint_name
        """,
        table);
  }

  static List<Map<String, Object>> indexes(JdbcTemplate jdbc, String table) {
    return jdbc.queryForList(
        """
        select indexname, indexdef
        from pg_indexes
        where schemaname = 'public' and tablename = ?
        order by indexname
        """,
        table);
  }

  static List<String> tables(JdbcTemplate jdbc) {
    return jdbc.queryForList(
        """
        select table_name
        from information_schema.tables
        where table_schema = 'public' and table_type = 'BASE TABLE'
        order by table_name
        """,
        String.class);
  }
}
