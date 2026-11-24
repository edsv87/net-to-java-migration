package com.example.aitoolkit.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.example.aitoolkit.config.WebConfiguration;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.random.RandomGenerator;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** F-007 (RR-11, A-06): the health contract, with a mocked data source. */
@WebMvcTest(HealthController.class)
@Import(WebConfiguration.class)
class HealthControllerTest {

  private final MockMvcTester mvc;

  // The advice that renders framework errors needs a random source for the trace id.
  @MockitoBean private RandomGenerator random;

  @MockitoBean private DataSource dataSource;
  @MockitoBean private Connection connection;

  private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
  private final Logger controllerLogger = (Logger) LoggerFactory.getLogger(HealthController.class);

  @Autowired
  HealthControllerTest(MockMvcTester mvc) {
    this.mvc = mvc;
  }

  @BeforeEach
  void captureLogs() throws SQLException {
    when(dataSource.getConnection()).thenReturn(connection);
    logs.start();
    controllerLogger.addAppender(logs);
  }

  @AfterEach
  void releaseLogs() {
    controllerLogger.detachAppender(logs);
  }

  private List<Level> levels() {
    return logs.list.stream().map(ILoggingEvent::getLevel).toList();
  }

  // ---- healthy -------------------------------------------------------------------------------

  @Test
  void answersHealthyWhenTheConnectionIsValid() throws SQLException {
    when(connection.isValid(5)).thenReturn(true);

    assertThat(mvc.get().uri("/health")).hasStatusOk().bodyText().isEqualTo("Healthy");
  }

  @Test
  void answersWithPlainTextWithoutACharsetAndNeverCaches() throws SQLException {
    when(connection.isValid(5)).thenReturn(true);

    assertThat(mvc.get().uri("/health"))
        .headers()
        .hasValue(HttpHeaders.CONTENT_TYPE, "text/plain")
        .hasValue(HttpHeaders.CACHE_CONTROL, "no-store, no-cache")
        .hasValue(HttpHeaders.PRAGMA, "no-cache")
        .hasValue(HttpHeaders.EXPIRES, "Thu, 01 Jan 1970 00:00:00 GMT");
  }

  @Test
  void checksTheConnectionWithAFiveSecondTimeoutAndReturnsIt() throws SQLException {
    when(connection.isValid(5)).thenReturn(true);

    assertThat(mvc.get().uri("/health")).hasStatusOk();

    verify(connection).isValid(5);
    verify(connection).close();
  }

  @Test
  void logsNothingWhenHealthy() throws SQLException {
    when(connection.isValid(5)).thenReturn(true);

    assertThat(mvc.get().uri("/health")).hasStatusOk();

    assertThat(logs.list).isEmpty();
  }

  @ParameterizedTest(name = "GET {0} is found")
  @ValueSource(strings = {"/HEALTH", "/Health", "/health/"})
  void matchesWithoutRegardToCaseAndTrailingSlash(String path) throws SQLException {
    when(connection.isValid(5)).thenReturn(true);

    assertThat(mvc.get().uri(path)).hasStatusOk().bodyText().isEqualTo("Healthy");
  }

  // ---- unhealthy -----------------------------------------------------------------------------

  @Test
  void answersUnhealthyWhenTheConnectionIsNotValid() throws SQLException {
    when(connection.isValid(5)).thenReturn(false);

    assertThat(mvc.get().uri("/health")).hasStatus(503).bodyText().isEqualTo("Unhealthy");
  }

  @Test
  void answersUnhealthyWhenNoConnectionCanBeOpened() throws SQLException {
    when(dataSource.getConnection()).thenThrow(new SQLException("connection refused"));

    assertThat(mvc.get().uri("/health")).hasStatus(503).bodyText().isEqualTo("Unhealthy");
  }

  @Test
  void answersUnhealthyWhenTheValidationFails() throws SQLException {
    when(connection.isValid(5)).thenThrow(new SQLException("broken pipe"));

    assertThat(mvc.get().uri("/health")).hasStatus(503).bodyText().isEqualTo("Unhealthy");
  }

  @Test
  void answersUnhealthyForAnyOtherFailure() throws SQLException {
    when(dataSource.getConnection()).thenThrow(new IllegalStateException("pool closed"));

    assertThat(mvc.get().uri("/health")).hasStatus(503).bodyText().isEqualTo("Unhealthy");
  }

  @Test
  void sendsTheSameHeadersWhenUnhealthy() throws SQLException {
    when(connection.isValid(5)).thenReturn(false);

    assertThat(mvc.get().uri("/health"))
        .headers()
        .hasValue(HttpHeaders.CONTENT_TYPE, "text/plain")
        .hasValue(HttpHeaders.CACHE_CONTROL, "no-store, no-cache")
        .hasValue(HttpHeaders.PRAGMA, "no-cache")
        .hasValue(HttpHeaders.EXPIRES, "Thu, 01 Jan 1970 00:00:00 GMT");
  }

  @Test
  void closesTheConnectionWhenItIsNotValid() throws SQLException {
    when(connection.isValid(5)).thenReturn(false);

    assertThat(mvc.get().uri("/health")).hasStatus(503);

    verify(connection).close();
  }

  @Test
  void logsAWarningWhenTheConnectionIsNotValid() throws SQLException {
    when(connection.isValid(5)).thenReturn(false);

    assertThat(mvc.get().uri("/health")).hasStatus(503);

    assertThat(levels()).containsExactly(Level.WARN);
  }

  @Test
  void logsAWarningWhenTheCheckFails() throws SQLException {
    when(dataSource.getConnection()).thenThrow(new SQLException("connection refused"));

    assertThat(mvc.get().uri("/health")).hasStatus(503);

    assertThat(levels()).containsExactly(Level.WARN);
  }
}
