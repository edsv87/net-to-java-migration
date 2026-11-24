package com.example.aitoolkit.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * RR-01, RR-02, RR-08, RR-13: what a client of the running application receives for framework
 * failures, on the wire. A real server matters here: without the advice its own error page would
 * answer unknown paths and wrong methods with a JSON body.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "database.url=InMemory")
class FrameworkErrorsIT {

  private static final String PROBLEM_JSON = "application/problem+json";

  private final HttpClient client = HttpClient.newHttpClient();
  private final int port;

  @Autowired
  FrameworkErrorsIT(@LocalServerPort int port) {
    this.port = port;
  }

  private HttpResponse<String> send(String method, String path, String contentType, String body)
      throws IOException, InterruptedException {
    HttpRequest.Builder request =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .method(method, body == null ? BodyPublishers.noBody() : BodyPublishers.ofString(body));
    if (contentType != null) {
      request.header("Content-Type", contentType);
    }
    return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
  }

  private HttpResponse<String> post(String json) throws IOException, InterruptedException {
    return send("POST", "/api/packages", "application/json", json);
  }

  @ParameterizedTest(name = "GET {0} is an empty 404")
  @ValueSource(strings = {"/nope", "/api/nothing", "/api/packages/abc", "/api/packages/1.5"})
  void answers404WithoutABodyOrAContentType(String path) throws Exception {
    HttpResponse<String> response = send("GET", path, null, null);

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.body()).isEmpty();
    assertThat(response.headers().firstValue("content-type")).isEmpty();
  }

  @Test
  void answers404WithAnEmptyBodyForAnIdBeyondTheIntegerRange() throws Exception {
    HttpResponse<String> response = send("GET", "/api/packages/99999999999", null, null);

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.body()).isEmpty();
  }

  @Test
  void answers405WithTheAllowedMethodsAndNoBody() throws Exception {
    HttpResponse<String> response = send("DELETE", "/api/packages", null, null);

    assertThat(response.statusCode()).isEqualTo(405);
    assertThat(response.headers().allValues("allow")).containsExactly("GET, POST");
    assertThat(response.body()).isEmpty();
  }

  @Test
  void answers415AsAProblemWithoutErrors() throws Exception {
    HttpResponse<String> response =
        send("POST", "/api/packages", "text/plain", "{\"originWarehouse\":\"a\"}");

    assertThat(response.statusCode()).isEqualTo(415);
    assertThat(response.headers().allValues("content-type")).containsExactly(PROBLEM_JSON);
    assertThat(response.body())
        .contains("\"title\":\"Unsupported Media Type\"", "#section-15.5.16")
        .doesNotContain("\"errors\"");
  }

  @Test
  void answersAValidationFailureAsAProblemWithTheErrorsOfTheFields() throws Exception {
    HttpResponse<String> response =
        post(
            "{\"trackingNumber\":\"INVALID123\",\"originWarehouse\":\"A\",\"finalDestination\":\"B\"}");

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.headers().allValues("content-type")).containsExactly(PROBLEM_JSON);
    assertThat(response.body())
        .contains(
            "\"title\":\"One or more validation errors occurred.\"",
            "\"errors\":{\"TrackingNumber\":[\"Tracking number must follow format: PKG-XXXXX\"]}")
        .containsPattern("\"traceId\":\"00-[0-9a-f]{32}-[0-9a-f]{16}-00\"");
  }

  @Test
  void answersMalformedJsonAsAProblemAndDoesNotEchoTheBody() throws Exception {
    HttpResponse<String> response = post("{\"originWarehouse\":\"secret-value\",");

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.body())
        .contains("\"$\":[", "\"createDto\":[\"The createDto field is required.\"]");
    assertThat(response.body()).doesNotContain("secret-value");
  }

  @Test
  void refusesANumberWhereTheModelHasText() throws Exception {
    HttpResponse<String> response = post("{\"originWarehouse\":5,\"finalDestination\":\"B\"}");

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.body()).contains("\"$.originWarehouse\":[");
  }

  @Test
  void answersANonNumericQueryParameterAsAProblem() throws Exception {
    HttpResponse<String> response = send("GET", "/api/packages?skip=abc", null, null);

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.headers().allValues("content-type")).containsExactly(PROBLEM_JSON);
    assertThat(response.body())
        .contains("\"errors\":{\"skip\":[\"The value 'abc' is not valid.\"]}");
  }
}
