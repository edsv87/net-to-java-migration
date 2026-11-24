package com.example.aitoolkit.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.aitoolkit.config.JsonConfiguration;
import com.example.aitoolkit.config.WebConfiguration;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** F-005 and F-006 (RR-10): the bodies of the status and ping endpoints. */
@WebMvcTest(StatusController.class)
@Import({JsonConfiguration.class, WebConfiguration.class})
class StatusControllerTest {

  @TestConfiguration
  static class FixedClock {
    @Bean
    Clock clock() {
      return Clock.fixed(Instant.parse("2026-11-23T08:19:28.4887408Z"), ZoneOffset.UTC);
    }
  }

  private final MockMvcTester mvc;

  // The advice that renders framework errors needs a random source for the trace id.
  @MockitoBean private RandomGenerator random;

  @Autowired
  StatusControllerTest(MockMvcTester mvc) {
    this.mvc = mvc;
  }

  @Test
  void reportsRunningWithTheTimeOfTheClockAndTheVersion() {
    assertThat(mvc.get().uri("/api/status"))
        .hasStatusOk()
        .bodyText()
        .isEqualTo(
            "{\"status\":\"Running\",\"timestamp\":\"2026-11-23T08:19:28.4887408Z\","
                + "\"version\":\"1.0.0\"}");
  }

  @Test
  void answersPongToAPing() {
    assertThat(mvc.get().uri("/api/status/ping"))
        .hasStatusOk()
        .bodyText()
        .isEqualTo("{\"message\":\"pong\"}");
  }

  @ParameterizedTest(name = "GET {0} answers JSON without a charset")
  @ValueSource(strings = {"/api/status", "/api/status/ping"})
  void answersWithJson(String path) {
    assertThat(mvc.get().uri(path))
        .headers()
        .hasValue(HttpHeaders.CONTENT_TYPE, "application/json");
  }

  @ParameterizedTest(name = "GET {0} is found")
  @ValueSource(strings = {"/API/STATUS", "/Api/Status/Ping", "/api/status/", "/api/status/ping/"})
  void matchesWithoutRegardToCaseAndTrailingSlash(String path) {
    assertThat(mvc.get().uri(path)).hasStatusOk();
  }
}
