package com.example.aitoolkit.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.aitoolkit.config.JsonConfiguration;
import com.example.aitoolkit.config.WebConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * The routing and JSON behaviour of the .NET service through the real MVC stack (RR-03, RR-05,
 * RR-07). The controller is a test-only stand-in for the packages controller.
 */
@WebMvcTest(JsonRoutingTestController.class)
@Import({JsonConfiguration.class, WebConfiguration.class})
class JsonAndRoutingTest {

  private static final String CREATED_BODY =
      """
      {"originWarehouse":"Hub A","finalDestination":"Hub B","shipmentReference":null,\
      "createdAt":"2026-11-23T08:19:28.4887408Z"}\
      """;

  private final MockMvcTester mvc;

  @Autowired
  JsonAndRoutingTest(MockMvcTester mvc) {
    this.mvc = mvc;
  }

  @ParameterizedTest(name = "GET {0} reaches the action")
  @ValueSource(
      strings = {
        "/api/Packages/1",
        "/api/packages/1",
        "/API/PACKAGES/1",
        "/Api/PaCkAgEs/1",
      })
  void matchesRoutesWithoutRegardToCase(String path) {
    assertThat(mvc.get().uri(path))
        .hasStatusOk()
        .bodyText()
        .contains("\"originWarehouse\":\"Hub 1\"");
  }

  @ParameterizedTest(name = "GET {0} reaches the action")
  @ValueSource(strings = {"/api/Packages/1/", "/API/PACKAGES/1/"})
  void acceptsATrailingSlash(String path) {
    assertThat(mvc.get().uri(path))
        .hasStatusOk()
        .bodyText()
        .contains("\"originWarehouse\":\"Hub 1\"");
  }

  @Test
  void acceptsATrailingSlashOnThePostRoute() {
    assertThat(
            mvc.post()
                .uri("/api/Packages/")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"originWarehouse\":\"Hub A\",\"finalDestination\":\"Hub B\"}"))
        .hasStatusOk();
  }

  @ParameterizedTest(name = "input {0}")
  @ValueSource(
      strings = {
        "{\"OriginWarehouse\":\"Hub A\",\"FinalDestination\":\"Hub B\"}",
        "{\"originWarehouse\":\"Hub A\",\"finalDestination\":\"Hub B\"}",
        "{\"ORIGINWAREHOUSE\":\"Hub A\",\"finaldestination\":\"Hub B\"}",
      })
  void readsPropertyNamesInAnyCasingAndWritesCamelCase(String json) {
    assertThat(
            mvc.post().uri("/api/Packages").contentType(MediaType.APPLICATION_JSON).content(json))
        .hasStatusOk()
        .bodyText()
        .isEqualTo(CREATED_BODY);
  }

  @Test
  void ignoresPropertiesThatTheInputTypeDoesNotHave() {
    String json =
        "{\"OriginWarehouse\":\"Hub A\",\"FinalDestination\":\"Hub B\","
            + "\"CurrentStatus\":\"Delivered\",\"unknown\":{\"a\":[1,2]}}";

    assertThat(
            mvc.post().uri("/api/Packages").contentType(MediaType.APPLICATION_JSON).content(json))
        .hasStatusOk()
        .bodyText()
        .isEqualTo(CREATED_BODY);
  }

  @Test
  void writesNullPropertiesAndTheTimestampWithSevenDigits() {
    assertThat(mvc.get().uri("/api/Packages/2"))
        .hasStatusOk()
        .bodyText()
        .contains("\"shipmentReference\":null")
        .contains("\"createdAt\":\"2026-11-23T08:19:28.4887408Z\"");
  }

  @Test
  void answersWithJsonWithoutACharsetSuffix() {
    assertThat(mvc.get().uri("/api/Packages/1"))
        .headers()
        .hasValue(HttpHeaders.CONTENT_TYPE, "application/json");
  }

  @Test
  void aPathThatIsNoRouteStaysNotFound() {
    assertThat(mvc.get().uri("/api/Parcels/1")).hasStatus(404);
  }
}
