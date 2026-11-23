package com.example.aitoolkit.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;

/** RR-05, A-05: the timestamp format of the .NET service. */
class DotNetInstantSerializerTest {

  private final JsonMapper mapper =
      JsonMapper.builder().addModule(new JsonConfiguration().dotNetTimestampModule()).build();

  @ParameterizedTest(name = "{0} is written as {1}")
  @CsvSource({
    // reference run: a value just created has 7 digits, one read back from PostgreSQL has 6
    "2026-11-23T08:19:28.4887408Z, 2026-11-23T08:19:28.4887408Z",
    "2026-11-23T08:20:11.916548Z,  2026-11-23T08:20:11.916548Z",
    // trailing zeros are removed
    "2026-11-23T08:20:11.900000Z,  2026-11-23T08:20:11.9Z",
    "2026-11-23T08:20:11.120Z,     2026-11-23T08:20:11.12Z",
    // leading zeros of the fraction are kept
    "2026-11-23T08:20:11.000000100Z, 2026-11-23T08:20:11.0000001Z",
    "2026-11-23T08:20:11.005Z,     2026-11-23T08:20:11.005Z",
    // finer than 100 ns is truncated, never rounded
    "2026-11-23T08:20:11.123456789Z, 2026-11-23T08:20:11.1234567Z",
    "2026-11-23T08:20:11.999999999Z, 2026-11-23T08:20:11.9999999Z",
    "2026-11-23T08:20:11.000000099Z, 2026-11-23T08:20:11Z",
    // inferred: no fractional part when the fraction is zero
    "2026-11-23T08:20:11Z,         2026-11-23T08:20:11Z",
    "1970-01-01T00:00:00Z,         1970-01-01T00:00:00Z"
  })
  void writesIso8601UtcWithAtMostSevenFractionDigitsAndNoTrailingZeros(
      Instant value, String expected) {
    assertThat(mapper.writeValueAsString(value)).isEqualTo("\"" + expected + "\"");
  }

  @Test
  void writesTheInstantInsideAnObjectAsAString() {
    assertThat(
            mapper.writeValueAsString(
                java.util.Map.of("at", Instant.parse("2026-01-02T03:04:05Z"))))
        .isEqualTo("{\"at\":\"2026-01-02T03:04:05Z\"}");
  }
}
