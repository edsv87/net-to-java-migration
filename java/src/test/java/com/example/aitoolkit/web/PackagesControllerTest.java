package com.example.aitoolkit.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.example.aitoolkit.config.JsonConfiguration;
import com.example.aitoolkit.config.WebConfiguration;
import com.example.aitoolkit.service.PackageService;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;

/**
 * F-001 to F-004 and F-011: statuses, bodies, headers and log levels of the package endpoints, with
 * the service mocked. Rows of the contract table in the architecture, section 6.
 */
@WebMvcTest(PackagesController.class)
@Import({JsonConfiguration.class, WebConfiguration.class})
class PackagesControllerTest {

  private static final String FORMAT_MESSAGE =
      "Invalid tracking number format. Expected format: PKG-XXXXX";
  private static final String EXHAUSTED_MESSAGE =
      "Unable to generate unique tracking number after maximum attempts";

  private static final PackageResponseDto STORED =
      new PackageResponseDto(
          1,
          "PKG-12345",
          "SHIP-001",
          "Hamburg Hub",
          "Berlin",
          "Created",
          Instant.parse("2026-11-23T08:19:28.4887408Z"));

  private static final String STORED_JSON =
      """
      {"id":1,"trackingNumber":"PKG-12345","shipmentReference":"SHIP-001",\
      "originWarehouse":"Hamburg Hub","finalDestination":"Berlin","currentStatus":"Created",\
      "createdAt":"2026-11-23T08:19:28.4887408Z"}\
      """;

  private static final String VALID_BODY =
      "{\"originWarehouse\":\"Hamburg Hub\",\"finalDestination\":\"Berlin\"}";

  private final MockMvcTester mvc;

  // The advice that renders framework errors needs a random source for the trace id.
  @MockitoBean private RandomGenerator random;

  @MockitoBean private PackageService service;

  private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
  private final Logger controllerLogger =
      (Logger) LoggerFactory.getLogger(PackagesController.class);

  @Autowired
  PackagesControllerTest(MockMvcTester mvc) {
    this.mvc = mvc;
  }

  @BeforeEach
  void captureLogs() {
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

  private MockMvcRequestBuilder register(String body) {
    return mvc.post().uri("/api/Packages").contentType(MediaType.APPLICATION_JSON).content(body);
  }

  private static Authentication callerWith(String claim, String value) {
    Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").claim(claim, value).build();
    return new JwtAuthenticationToken(jwt);
  }

  private static String errorJson(String error, String details) {
    String quoted = details == null ? "null" : "\"" + details + "\"";
    return "{\"error\":\"" + error + "\",\"details\":" + quoted + "}";
  }

  // ---- POST /api/packages --------------------------------------------------------------------

  @Test
  void registersAPackageAndAnswersCreatedWithTheStoredPackage() {
    when(service.register(any(), any())).thenReturn(STORED);

    assertThat(register(VALID_BODY)).hasStatus(201).bodyText().isEqualTo(STORED_JSON);
  }

  @Test
  void pointsTheLocationHeaderAtTheTrackEndpointOfTheNewPackage() {
    when(service.register(any(), any())).thenReturn(STORED);

    assertThat(register(VALID_BODY))
        .headers()
        .hasValue(HttpHeaders.LOCATION, "http://localhost/api/Packages/track/PKG-12345");
  }

  @ParameterizedTest(name = "tracking number {0} gives {1}")
  @CsvSource({
    "PKG-１２３４５, PKG-%EF%BC%91%EF%BC%92%EF%BC%93%EF%BC%94%EF%BC%95",
    "PKG-٠١٢٣٤, PKG-%D9%A0%D9%A1%D9%A2%D9%A3%D9%A4"
  })
  void percentEncodesNonAsciiCharactersInTheLocationHeader(String trackingNumber, String encoded) {
    when(service.register(any(), any()))
        .thenReturn(
            new PackageResponseDto(1, trackingNumber, null, "A", "B", "Created", Instant.EPOCH));

    assertThat(register(VALID_BODY))
        .headers()
        .hasValue(HttpHeaders.LOCATION, "http://localhost/api/Packages/track/" + encoded);
  }

  @Test
  void handsTheRequestFieldsToTheService() {
    when(service.register(any(), any())).thenReturn(STORED);
    String body =
        "{\"trackingNumber\":\"PKG-12345\",\"shipmentReference\":\"SHIP-001\","
            + "\"originWarehouse\":\"Hamburg Hub\",\"finalDestination\":\"Berlin\"}";

    assertThat(register(body)).hasStatus(201);

    ArgumentCaptor<CreatePackageDto> dto = ArgumentCaptor.forClass(CreatePackageDto.class);
    verify(service).register(dto.capture(), any());
    assertThat(dto.getValue())
        .isEqualTo(new CreatePackageDto("PKG-12345", "SHIP-001", "Hamburg Hub", "Berlin"));
  }

  @Test
  void usesTheUniqueNameOfTheCallerAsCreator() {
    when(service.register(any(), any())).thenReturn(STORED);

    assertThat(register(VALID_BODY).principal(callerWith("unique_name", "alice"))).hasStatus(201);

    verify(service).register(any(), eq("alice"));
  }

  @Test
  void usesSystemAsCreatorWithoutACaller() {
    when(service.register(any(), any())).thenReturn(STORED);

    assertThat(register(VALID_BODY)).hasStatus(201);

    verify(service).register(any(), eq("System"));
  }

  @Test
  void keepsAnEmptyUniqueNameAsCreator() {
    when(service.register(any(), any())).thenReturn(STORED);

    assertThat(register(VALID_BODY).principal(callerWith("unique_name", ""))).hasStatus(201);

    verify(service).register(any(), eq(""));
  }

  @Test
  void usesSystemWhenTheCallerHasOnlyOtherNameClaims() {
    when(service.register(any(), any())).thenReturn(STORED);

    assertThat(register(VALID_BODY).principal(callerWith("name", "Alice A."))).hasStatus(201);

    verify(service).register(any(), eq("System"));
  }

  @Test
  void logsASuccessfulRegistrationAtInfoLevel() {
    when(service.register(any(), any())).thenReturn(STORED);

    assertThat(register(VALID_BODY)).hasStatus(201);

    assertThat(levels()).containsExactly(Level.INFO);
  }

  static Stream<Arguments> registrationFailures() {
    String unique = errorJson("Tracking number must be unique", "Tracking number must be unique");
    String exhausted = errorJson("Tracking number must be unique", EXHAUSTED_MESSAGE);
    String failed = errorJson("An error occurred while registering the package", null);
    return Stream.of(
        Arguments.of(
            new IllegalArgumentException(FORMAT_MESSAGE),
            400,
            errorJson("Invalid tracking number format", FORMAT_MESSAGE),
            Level.WARN),
        Arguments.of(
            new IllegalArgumentException("any other argument problem"),
            400,
            errorJson("Invalid tracking number format", "any other argument problem"),
            Level.WARN),
        Arguments.of(
            new IllegalStateException("Tracking number must be unique"), 409, unique, Level.WARN),
        Arguments.of(new IllegalStateException(EXHAUSTED_MESSAGE), 409, exhausted, Level.WARN),
        Arguments.of(
            new IllegalStateException("The store is not available"), 500, failed, Level.ERROR),
        Arguments.of(new IllegalStateException(), 500, failed, Level.ERROR),
        Arguments.of(new RuntimeException("boom"), 500, failed, Level.ERROR));
  }

  @ParameterizedTest(name = "{0} gives {1}")
  @MethodSource("registrationFailures")
  void mapsAFailureOfTheServiceToItsStatusAndBody(
      RuntimeException failure, int status, String body, Level level) {
    when(service.register(any(), any())).thenThrow(failure);

    assertThat(register(VALID_BODY)).hasStatus(status).bodyText().isEqualTo(body);
  }

  @ParameterizedTest(name = "{0} is logged at {3}")
  @MethodSource("registrationFailures")
  void logsAFailureOfTheServiceAtTheLevelOfItsKind(
      RuntimeException failure, int status, String body, Level level) {
    when(service.register(any(), any())).thenThrow(failure);

    assertThat(register(VALID_BODY)).hasStatus(status);

    assertThat(levels()).containsExactly(level);
  }

  @ParameterizedTest(name = "body {0} is refused before the service")
  @CsvSource(
      value = {
        "'{\"originWarehouse\":\"\",\"finalDestination\":\"Berlin\"}'",
        "'{\"originWarehouse\":\"Hamburg Hub\",\"finalDestination\":\"\"}'",
        "'{\"trackingNumber\":\"INVALID123\",\"originWarehouse\":\"A\",\"finalDestination\":\"B\"}'",
        "'{}'"
      },
      quoteCharacter = '\'')
  void refusesABodyThatBreaksARuleWithoutCallingTheService(String body) {
    assertThat(register(body)).hasStatus(400);

    verifyNoInteractions(service);
  }

  // ---- GET /api/packages/track/{trackingNumber} ----------------------------------------------

  @Test
  void answersATrackedPackage() {
    when(service.findByTrackingNumber("PKG-12345")).thenReturn(Optional.of(STORED));

    assertThat(mvc.get().uri("/api/Packages/track/{n}", "PKG-12345"))
        .hasStatusOk()
        .bodyText()
        .isEqualTo(STORED_JSON);
  }

  @Test
  void answersNotFoundWithTheTrackingNumberInTheDetails() {
    when(service.findByTrackingNumber("PKG-00000")).thenReturn(Optional.empty());

    assertThat(mvc.get().uri("/api/Packages/track/{n}", "PKG-00000"))
        .hasStatus(404)
        .bodyText()
        .isEqualTo(
            errorJson("Package not found", "No package found with tracking number: PKG-00000"));
  }

  @Test
  void answersAServerErrorWhenTheLookupByTrackingNumberFails() {
    when(service.findByTrackingNumber("PKG-12345")).thenThrow(new RuntimeException("boom"));

    assertThat(mvc.get().uri("/api/Packages/track/{n}", "PKG-12345"))
        .hasStatus(500)
        .bodyText()
        .isEqualTo(errorJson("An error occurred while retrieving the package", null));
    assertThat(levels()).containsExactly(Level.ERROR);
  }

  @Test
  void doesNotLogAFoundOrAnUnknownTrackingNumber() {
    when(service.findByTrackingNumber("PKG-12345")).thenReturn(Optional.of(STORED));
    when(service.findByTrackingNumber("PKG-00000")).thenReturn(Optional.empty());

    assertThat(mvc.get().uri("/api/Packages/track/PKG-12345")).hasStatusOk();
    assertThat(mvc.get().uri("/api/Packages/track/PKG-00000")).hasStatus(404);

    assertThat(logs.list).isEmpty();
  }

  // ---- GET /api/packages/{id} ----------------------------------------------------------------

  @Test
  void answersAPackageById() {
    when(service.findById(1)).thenReturn(Optional.of(STORED));

    assertThat(mvc.get().uri("/api/Packages/1")).hasStatusOk().bodyText().isEqualTo(STORED_JSON);
  }

  @ParameterizedTest(name = "id {0} is unknown")
  @CsvSource({"7", "0", "-5", "2147483647", "-2147483648"})
  void answersNotFoundWithTheIdInTheDetails(int id) {
    when(service.findById(id)).thenReturn(Optional.empty());

    assertThat(mvc.get().uri("/api/Packages/{id}", id))
        .hasStatus(404)
        .bodyText()
        .isEqualTo(errorJson("Package not found", "No package found with ID: " + id));
  }

  @ParameterizedTest(name = "id segment \"{0}\" is not an integer")
  @ValueSource(
      strings = {
        "abc",
        "1.5",
        "99999999999",
        "2147483648",
        "-2147483649",
        "1e3",
        "0x10",
        "track",
        "-",
        "+",
        "%EF%BC%91",
        "%D9%A1"
      })
  void answers404WithAnEmptyBodyForAnIdThatIsNotAnInteger(String segment) {
    assertThat(mvc.get().uri(URI.create("/api/Packages/" + segment)))
        .hasStatus(404)
        .body()
        .isEmpty();

    verifyNoInteractions(service);
  }

  @ParameterizedTest(name = "id segment \"{0}\" reads as {1}")
  @CsvSource({
    "2147483647, 2147483647",
    "-2147483648, -2147483648",
    "-1, -1",
    "0, 0",
    "007, 7",
    "+5, 5",
    "%207%20, 7"
  })
  void readsTheIdTheWayDotNetParsesAnInteger(String segment, int id) {
    when(service.findById(id)).thenReturn(Optional.of(STORED));

    assertThat(mvc.get().uri(URI.create("/api/Packages/" + segment))).hasStatusOk();

    verify(service).findById(id);
  }

  @Test
  void answersAServerErrorWhenTheLookupByIdFails() {
    when(service.findById(1)).thenThrow(new RuntimeException("boom"));

    assertThat(mvc.get().uri("/api/Packages/1"))
        .hasStatus(500)
        .bodyText()
        .isEqualTo(errorJson("An error occurred while retrieving the package", null));
    assertThat(levels()).containsExactly(Level.ERROR);
  }

  @Test
  void doesNotLogAFoundOrAnUnknownId() {
    when(service.findById(1)).thenReturn(Optional.of(STORED));
    when(service.findById(2)).thenReturn(Optional.empty());

    assertThat(mvc.get().uri("/api/Packages/1")).hasStatusOk();
    assertThat(mvc.get().uri("/api/Packages/2")).hasStatus(404);

    assertThat(logs.list).isEmpty();
  }

  // ---- GET /api/packages ---------------------------------------------------------------------

  @Test
  void listsThePackagesInTheOrderOfTheService() {
    when(service.list(0, 50)).thenReturn(List.of(STORED, STORED));

    assertThat(mvc.get().uri("/api/Packages"))
        .hasStatusOk()
        .bodyText()
        .isEqualTo("[" + STORED_JSON + "," + STORED_JSON + "]");
  }

  @Test
  void answersAnEmptyArrayWhenThereAreNoPackages() {
    when(service.list(0, 50)).thenReturn(List.of());

    assertThat(mvc.get().uri("/api/Packages")).hasStatusOk().bodyText().isEqualTo("[]");
  }

  @Test
  void skipsNothingAndTakes50ByDefault() {
    when(service.list(0, 50)).thenReturn(List.of());

    assertThat(mvc.get().uri("/api/Packages")).hasStatusOk();

    verify(service).list(0, 50);
  }

  @Test
  void passesSkipAndTakeToTheService() {
    when(service.list(5, 10)).thenReturn(List.of());

    assertThat(mvc.get().uri("/api/Packages?skip=5&take=10")).hasStatusOk();

    verify(service).list(5, 10);
  }

  @ParameterizedTest(name = "take {0} asks the service for {1}")
  @CsvSource({
    "100, 100",
    "101, 100",
    "500, 100",
    "2147483647, 100",
    "99, 99",
    "1, 1",
    "0, 0",
    "-1, -1"
  })
  void capsTakeAt100(int asked, int used) {
    when(service.list(0, used)).thenReturn(List.of());

    assertThat(mvc.get().uri("/api/Packages?take={take}", asked)).hasStatusOk();

    verify(service).list(0, used);
  }

  @Test
  void passesANegativeSkipOnToTheService() {
    when(service.list(-1, 50)).thenReturn(List.of());

    assertThat(mvc.get().uri("/api/Packages?skip=-1")).hasStatusOk();

    verify(service).list(-1, 50);
  }

  @Test
  void answersAServerErrorWhenTheListFails() {
    when(service.list(0, 50))
        .thenThrow(new IllegalArgumentException("Offset must not be negative"));

    assertThat(mvc.get().uri("/api/Packages"))
        .hasStatus(500)
        .bodyText()
        .isEqualTo(errorJson("An error occurred while retrieving packages", null));
    assertThat(levels()).containsExactly(Level.ERROR);
  }
}
