package com.example.aitoolkit.web;

import java.sql.Connection;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The health probe of the platform (F-007, ADR-010): plain text {@code Healthy} with {@code 200}
 * when the data store answers, {@code Unhealthy} with {@code 503} otherwise. Never cached.
 */
@RestController
class HealthController {

  private static final Logger LOG = LoggerFactory.getLogger(HealthController.class);
  private static final int VALIDATION_TIMEOUT_SECONDS = 5;

  private final DataSource dataSource;

  HealthController(DataSource dataSource) {
    this.dataSource = dataSource;
  }

  @GetMapping("/health")
  ResponseEntity<String> health() {
    boolean healthy = isHealthy();
    return ResponseEntity.status(healthy ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE)
        .contentType(MediaType.TEXT_PLAIN)
        .header(HttpHeaders.CACHE_CONTROL, "no-store, no-cache")
        .header(HttpHeaders.PRAGMA, "no-cache")
        .header(HttpHeaders.EXPIRES, "Thu, 01 Jan 1970 00:00:00 GMT")
        .body(healthy ? "Healthy" : "Unhealthy");
  }

  private boolean isHealthy() {
    try (Connection connection = dataSource.getConnection()) {
      boolean valid = connection.isValid(VALIDATION_TIMEOUT_SECONDS);
      if (!valid) {
        LOG.warn("The data store did not confirm the connection");
      }
      return valid;
    } catch (Exception e) {
      LOG.warn("The health check failed", e);
      return false;
    }
  }
}
