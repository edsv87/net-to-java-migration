package com.example.aitoolkit.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;

/**
 * The ten tests of the .NET {@code PackageRegistrationTests} (US-1), against the whole application
 * on the in-memory store. The .NET names are kept in {@code @DisplayName}. The stricter checks
 * (bodies, headers, errors) are in {@link PackagesControllerTest} and the parity tests.
 */
@SpringBootTest(properties = "database.url=InMemory")
@AutoConfigureMockMvc
class PackagesControllerIT {

  private final MockMvcTester mvc;

  @Autowired
  PackagesControllerIT(MockMvcTester mvc) {
    this.mvc = mvc;
  }

  private MockMvcRequestBuilder post(String json) {
    return mvc.post().uri("/api/packages").contentType(MediaType.APPLICATION_JSON).content(json);
  }

  private static String body(String trackingNumber, String origin, String destination) {
    String tracking =
        trackingNumber == null ? "" : "\"trackingNumber\":\"" + trackingNumber + "\",";
    return "{"
        + tracking
        + "\"originWarehouse\":\""
        + origin
        + "\",\"finalDestination\":\""
        + destination
        + "\"}";
  }

  @Test
  @DisplayName("RegisterPackage_WithValidData_ReturnsCreated")
  void registersAPackageWithAGeneratedTrackingNumber() {
    String json =
        "{\"originWarehouse\":\"Hamburg Distribution Hub\","
            + "\"finalDestination\":\"Berlin Logistics Center\","
            + "\"shipmentReference\":\"SHIP-TEST-001\"}";

    assertThat(post(json))
        .hasStatus(201)
        .bodyJson()
        .convertTo(PackageResponseDto.class)
        .satisfies(p -> {
          assertThat(p.trackingNumber()).matches("PKG-\\d{5}");
          assertThat(p.originWarehouse()).isEqualTo("Hamburg Distribution Hub");
          assertThat(p.finalDestination()).isEqualTo("Berlin Logistics Center");
          assertThat(p.currentStatus()).isEqualTo("Created");
          assertThat(p.shipmentReference()).isEqualTo("SHIP-TEST-001");
        });
  }

  @Test
  @DisplayName("RegisterPackage_WithCustomTrackingNumber_UsesProvidedNumber")
  void usesTheProvidedTrackingNumber() {
    assertThat(post(body("PKG-99999", "Munich Hub", "Frankfurt Hub")))
        .hasStatus(201)
        .bodyJson()
        .extractingPath("$.trackingNumber")
        .isEqualTo("PKG-99999");
  }

  @Test
  @DisplayName("RegisterPackage_WithInvalidTrackingNumberFormat_ReturnsBadRequest")
  void refusesAnInvalidTrackingNumberFormat() {
    // The .NET test also asserts a non-empty body. The validation problem body is built in T-015,
    // which adds that assertion here.
    assertThat(post(body("INVALID123", "Hamburg Hub", "Berlin Hub"))).hasStatus(400);
  }

  @Test
  @DisplayName("RegisterPackage_WithDuplicateTrackingNumber_ReturnsConflict")
  void refusesADuplicateTrackingNumber() {
    String json = body("PKG-88888", "Hamburg Hub", "Berlin Hub");
    assertThat(post(json)).hasStatus(201);

    assertThat(post(json))
        .hasStatus(409)
        .bodyJson()
        .extractingPath("$.error")
        .asString()
        .containsIgnoringCase("unique");
  }

  @Test
  @DisplayName("RegisterPackage_WithoutOriginWarehouse_ReturnsBadRequest")
  void refusesAMissingOriginWarehouse() {
    assertThat(post(body(null, "", "Berlin Hub"))).hasStatus(400);
  }

  @Test
  @DisplayName("RegisterPackage_WithoutFinalDestination_ReturnsBadRequest")
  void refusesAMissingFinalDestination() {
    assertThat(post(body(null, "Hamburg Hub", ""))).hasStatus(400);
  }

  @Test
  @DisplayName("TrackPackage_WithExistingTrackingNumber_ReturnsPackage")
  void tracksAnExistingPackage() {
    assertThat(post(body("PKG-77777", "Hamburg Hub", "Berlin Hub"))).hasStatus(201);

    assertThat(mvc.get().uri("/api/packages/track/PKG-77777"))
        .hasStatusOk()
        .bodyJson()
        .extractingPath("$.trackingNumber")
        .isEqualTo("PKG-77777");
  }

  @Test
  @DisplayName("TrackPackage_WithNonExistingTrackingNumber_ReturnsNotFound")
  void answersNotFoundForAnUnknownTrackingNumber() {
    assertThat(mvc.get().uri("/api/packages/track/PKG-00000"))
        .hasStatus(404)
        .bodyJson()
        .extractingPath("$.error")
        .asString()
        .contains("Package not found");
  }

  @Test
  @DisplayName("GetAllPackages_ReturnsPackageList")
  void listsThePackages() {
    assertThat(post(body(null, "Hamburg Hub", "Berlin Hub"))).hasStatus(201);
    assertThat(post(body(null, "Munich Hub", "Frankfurt Hub"))).hasStatus(201);

    assertThat(mvc.get().uri("/api/packages"))
        .hasStatusOk()
        .bodyJson()
        .extractingPath("$")
        .asArray()
        .hasSizeGreaterThanOrEqualTo(2);
  }

  @Test
  @DisplayName("GetAllPackages_WithPagination_ReturnsLimitedResults")
  void listsAtMostTakePackages() {
    assertThat(post(body(null, "Hub 0", "Destination 0"))).hasStatus(201);
    assertThat(post(body(null, "Hub 1", "Destination 1"))).hasStatus(201);
    assertThat(post(body(null, "Hub 2", "Destination 2"))).hasStatus(201);
    assertThat(post(body(null, "Hub 3", "Destination 3"))).hasStatus(201);
    assertThat(post(body(null, "Hub 4", "Destination 4"))).hasStatus(201);

    assertThat(mvc.get().uri("/api/packages?skip=0&take=3"))
        .hasStatusOk()
        .bodyJson()
        .extractingPath("$")
        .asArray()
        .hasSizeLessThanOrEqualTo(3);
  }
}
