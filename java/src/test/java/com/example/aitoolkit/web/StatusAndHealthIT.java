package com.example.aitoolkit.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * The tests of the .NET {@code StatusControllerTests} and {@code HealthCheckTests}, against the
 * running application on the in-memory store. A real HTTP client is used so that the headers are
 * those that go over the wire.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "database.url=InMemory")
class StatusAndHealthIT {

  private final HttpClient client = HttpClient.newHttpClient();
  private final int port;

  @Autowired
  StatusAndHealthIT(@LocalServerPort int port) {
    this.port = port;
  }

  private HttpResponse<String> get(String path) throws IOException, InterruptedException {
    HttpRequest request =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build();
    return client.send(request, HttpResponse.BodyHandlers.ofString());
  }

  @Test
  @DisplayName("Get_ReturnsSuccessStatusCode")
  void answersTheStatusEndpoint() throws Exception {
    assertThat(get("/api/status").statusCode()).isEqualTo(200);
  }

  @Test
  @DisplayName("Get_ReturnsStatusObject")
  void reportsRunningWithATimestamp() throws Exception {
    HttpResponse<String> response = get("/api/status");

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).contains("Running").contains("timestamp");
  }

  @Test
  @DisplayName("Ping_ReturnsSuccessStatusCode")
  void answersThePingEndpoint() throws Exception {
    assertThat(get("/api/status/ping").statusCode()).isEqualTo(200);
  }

  @Test
  @DisplayName("Ping_ReturnsPongMessage")
  void answersPong() throws Exception {
    HttpResponse<String> response = get("/api/status/ping");

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).contains("pong");
  }

  @Test
  @DisplayName("HealthCheck_ReturnsHealthy")
  void reportsHealthyWhileTheStoreWorks() throws Exception {
    HttpResponse<String> response = get("/health");

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).contains("Healthy");
  }

  @Test
  void writesTheStatusTimestampAsIsoUtcWithAtMostSevenDigits() throws Exception {
    assertThat(get("/api/status").body())
        .containsPattern(
            "\"timestamp\":\"\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d{1,7})?Z\"")
        .contains("\"version\":\"1.0.0\"");
  }

  @Test
  void answersJsonWithoutACharsetOnTheWire() throws Exception {
    assertThat(get("/api/status").headers().allValues("content-type"))
        .containsExactly("application/json");
  }

  @Test
  void sendsTheHealthHeadersOnTheWireUnchangedBySecurity() throws Exception {
    HttpResponse<String> response = get("/health");

    assertThat(response.headers().allValues("content-type")).containsExactly("text/plain");
    assertThat(response.headers().allValues("cache-control")).containsExactly("no-store, no-cache");
    assertThat(response.headers().allValues("pragma")).containsExactly("no-cache");
    assertThat(response.headers().allValues("expires"))
        .containsExactly("Thu, 01 Jan 1970 00:00:00 GMT");
  }
}
