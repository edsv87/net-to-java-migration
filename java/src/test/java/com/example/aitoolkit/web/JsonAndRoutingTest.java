package com.example.aitoolkit.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

import com.example.aitoolkit.config.JsonConfiguration;
import com.example.aitoolkit.config.WebConfiguration;
import com.example.aitoolkit.service.PackageService;
import java.time.Instant;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * The routing and JSON behaviour of the .NET service through the real MVC stack and the real
 * packages controller (RR-03, RR-05, RR-07); the service is a mock.
 */
@WebMvcTest(PackagesController.class)
@Import({JsonConfiguration.class, WebConfiguration.class})
class JsonAndRoutingTest {

  private static final Instant CREATED_AT = Instant.parse("2026-11-23T08:19:28.4887408Z");

  private static final String CREATED_BODY =
      """
      {"id":1,"trackingNumber":"PKG-12345","shipmentReference":null,"originWarehouse":"Hub A",\
      "finalDestination":"Hub B","currentStatus":"Created",\
      "createdAt":"2026-11-23T08:19:28.4887408Z"}\
      """;

  private final MockMvcTester mvc;

  // The advice that renders framework errors needs a random source for the trace id.
  @MockitoBean private RandomGenerator random;

  @MockitoBean private PackageService service;

  @Autowired
  JsonAndRoutingTest(MockMvcTester mvc) {
    this.mvc = mvc;
  }

  @BeforeEach
  void stubTheService() {
    when(service.findById(anyInt()))
        .thenAnswer(call -> {
          int id = call.getArgument(0);
          return Optional.of(
              new PackageResponseDto(
                  id, "PKG-12345", null, "Hub " + id, "Hub B", "Created", CREATED_AT));
        });
    when(service.register(any(), any()))
        .thenAnswer(call -> {
          CreatePackageDto dto = call.getArgument(0);
          return new PackageResponseDto(
              1,
              "PKG-12345",
              dto.shipmentReference(),
              dto.originWarehouse(),
              dto.finalDestination(),
              "Created",
              CREATED_AT);
        });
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
        .hasStatus(201);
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
        .hasStatus(201)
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
        .hasStatus(201)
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
