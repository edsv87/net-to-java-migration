package com.example.aitoolkit.web;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;

import com.example.aitoolkit.config.JsonConfiguration;
import com.example.aitoolkit.config.WebConfiguration;
import com.example.aitoolkit.service.PackageService;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.HttpRequestMethodNotSupportedException;

/**
 * F-010 and F-015 (RR-01, RR-02, RR-13, A-04, A-08): failures that come from the framework are
 * rendered as ASP.NET Core renders them. The cases are the probes of the reference run (A.006 to
 * A.025, A.046, A.047, A.054 to A.057).
 */
@WebMvcTest({PackagesController.class, StatusController.class})
@Import({JsonConfiguration.class, WebConfiguration.class})
class ApiErrorAdviceTest {

  private static final String VALIDATION_TYPE =
      "https://tools.ietf.org/html/rfc9110#section-15.5.1";
  private static final String FORMAT = "Tracking number must follow format: PKG-XXXXX";
  private static final String ORIGIN_REQUIRED = "Origin warehouse is required";
  private static final String DESTINATION_REQUIRED = "Final destination is required";
  private static final String BODY_REQUIRED = "The createDto field is required.";

  @TestConfiguration
  static class Sources {
    @Bean
    RandomGenerator randomGenerator() {
      return new Random(7);
    }

    @Bean
    Clock clock() {
      return Clock.systemUTC();
    }
  }

  private final MockMvcTester mvc;

  @MockitoBean private PackageService service;

  @Autowired
  ApiErrorAdviceTest(MockMvcTester mvc) {
    this.mvc = mvc;
  }

  private static String create(String tracking, String origin, String destination) {
    return "{\"trackingNumber\":"
        + tracking
        + ",\"originWarehouse\":"
        + origin
        + ",\"finalDestination\":"
        + destination
        + "}";
  }

  private MvcTestResult register(String json) {
    return mvc.post()
        .uri("/api/packages")
        .contentType(MediaType.APPLICATION_JSON)
        .content(json)
        .exchange();
  }

  private MvcTestResult get(String uri) {
    return mvc.get().uri(uri).exchange();
  }

  private void assertValidationProblem(MvcTestResult result, Map<String, List<String>> errors) {
    assertThat(result)
        .hasStatus(400)
        .headers()
        .hasValue(HttpHeaders.CONTENT_TYPE, "application/problem+json");
    assertThat(result).bodyJson().extractingPath("$.type").isEqualTo(VALIDATION_TYPE);
    assertThat(result)
        .bodyJson()
        .extractingPath("$.title")
        .isEqualTo("One or more validation errors occurred.");
    assertThat(result).bodyJson().extractingPath("$.status").isEqualTo(400);
    assertThat(result).bodyJson().extractingPath("$.errors").isEqualTo(errors);
  }

  // ---- validation of the create request (RR-01) ----------------------------------------------

  @ParameterizedTest(name = "tracking number {0} is refused")
  @ValueSource(strings = {"\"INVALID123\"", "\"  \"", "\"pkg-12347\"", "\"PKG-12348\\n\""})
  void refusesABadTrackingNumberUnderItsPascalCaseName(String tracking) {
    assertValidationProblem(
        register(create(tracking, "\"Hamburg Hub\"", "\"Berlin Hub\"")),
        Map.of("TrackingNumber", List.of(FORMAT)));
  }

  @ParameterizedTest(name = "origin warehouse {0} is refused")
  @ValueSource(strings = {"\"\"", "\"   \"", "null"})
  void refusesAMissingOriginWarehouse(String origin) {
    assertValidationProblem(
        register(create("null", origin, "\"Berlin Hub\"")),
        Map.of("OriginWarehouse", List.of(ORIGIN_REQUIRED)));
  }

  @Test
  void refusesAnOriginWarehouseThatIsNotInTheBody() {
    assertValidationProblem(
        register("{\"finalDestination\":\"Berlin Hub\"}"),
        Map.of("OriginWarehouse", List.of(ORIGIN_REQUIRED)));
  }

  @ParameterizedTest(name = "final destination {0} is refused")
  @ValueSource(strings = {"\"\"", "\"   \"", "null"})
  void refusesAMissingFinalDestination(String destination) {
    assertValidationProblem(
        register(create("null", "\"Hamburg Hub\"", destination)),
        Map.of("FinalDestination", List.of(DESTINATION_REQUIRED)));
  }

  @Test
  void refusesAnOriginWarehouseOf201Characters() {
    assertValidationProblem(
        register(create("null", "\"" + "x".repeat(201) + "\"", "\"Berlin Hub\"")),
        Map.of(
            "OriginWarehouse",
            List.of(
                "The field OriginWarehouse must be a string or array type with a maximum length"
                    + " of '200'.")));
  }

  @Test
  void refusesAShipmentReferenceOf101Characters() {
    String json =
        "{\"originWarehouse\":\"Hamburg Hub\",\"finalDestination\":\"Berlin Hub\","
            + "\"shipmentReference\":\""
            + "x".repeat(101)
            + "\"}";

    assertValidationProblem(
        register(json),
        Map.of(
            "ShipmentReference",
            List.of(
                "The field ShipmentReference must be a string or array type with a maximum"
                    + " length of '100'.")));
  }

  @Test
  void reportsEveryBrokenFieldAtOnce() {
    assertValidationProblem(
        register(create("\"nope\"", "\"\"", "\" \"")),
        Map.of(
            "TrackingNumber", List.of(FORMAT),
            "OriginWarehouse", List.of(ORIGIN_REQUIRED),
            "FinalDestination", List.of(DESTINATION_REQUIRED)));
  }

  @Test
  void reportsTheRequiredRuleBeforeTheLengthRuleOfOneField() {
    assertValidationProblem(
        register(create("null", "\"" + " ".repeat(201) + "\"", "\"Berlin Hub\"")),
        Map.of(
            "OriginWarehouse",
            List.of(
                ORIGIN_REQUIRED,
                "The field OriginWarehouse must be a string or array type with a maximum length"
                    + " of '200'.")));
  }

  @Test
  void doesNotCallTheServiceForARefusedRequest() {
    register(create("\"nope\"", "\"A\"", "\"B\""));

    verifyNoInteractions(service);
  }

  // ---- a body that cannot be read (RR-02) ----------------------------------------------------

  @Test
  void reportsMalformedJsonUnderDollarAndAsAMissingBody() {
    MvcTestResult result = register("{");

    assertThat(result).hasStatus(400);
    assertThat(result)
        .bodyJson()
        .extractingPath("$.errors")
        .asMap()
        .containsOnlyKeys("$", "createDto");
    assertThat(result)
        .bodyJson()
        .extractingPath("$.errors.createDto")
        .isEqualTo(List.of(BODY_REQUIRED));
    assertThat(result).bodyJson().extractingPath("$.errors['$'][0]").asString().isNotBlank();
  }

  @Test
  void reportsAnEmptyBodyUnderTheEmptyKey() {
    MvcTestResult result = register("");

    assertThat(result).hasStatus(400);
    assertThat(result)
        .bodyJson()
        .extractingPath("$.errors")
        .isEqualTo(
            Map.of(
                "", List.of("A non-empty request body is required."),
                "createDto", List.of(BODY_REQUIRED)));
  }

  @ParameterizedTest(name = "body {0} has a value of the wrong type")
  @CsvSource(
      value = {
        "'{\"originWarehouse\":5,\"finalDestination\":\"b\"}', $.originWarehouse",
        "'{\"originWarehouse\":true,\"finalDestination\":\"b\"}', $.originWarehouse",
        "'{\"originWarehouse\":{\"a\":1},\"finalDestination\":\"b\"}', $.originWarehouse",
        "'{\"originWarehouse\":\"a\",\"finalDestination\":7}', $.finalDestination",
        "'{\"OriginWarehouse\":5,\"finalDestination\":\"b\"}', $.originWarehouse"
      },
      quoteCharacter = '\'')
  void reportsAWrongTypeUnderThePathOfTheProperty(String json, String path) {
    MvcTestResult result = register(json);

    assertThat(result).hasStatus(400);
    assertThat(result)
        .bodyJson()
        .extractingPath("$.errors")
        .asMap()
        .containsOnlyKeys(path, "createDto");
  }

  @Test
  void reportsABodyOfTheWrongKindUnderDollar() {
    MvcTestResult result = register("[]");

    assertThat(result).hasStatus(400);
    assertThat(result)
        .bodyJson()
        .extractingPath("$.errors")
        .asMap()
        .containsOnlyKeys("$", "createDto");
  }

  @Test
  void answers415WithAProblemBodyAndNoErrorsForAnotherContentType() {
    MvcTestResult result =
        mvc.post()
            .uri("/api/packages")
            .contentType(MediaType.TEXT_PLAIN)
            .content("{\"originWarehouse\":\"a\",\"finalDestination\":\"b\"}")
            .exchange();

    assertThat(result)
        .hasStatus(415)
        .headers()
        .hasValue(HttpHeaders.CONTENT_TYPE, "application/problem+json");
    assertThat(result)
        .bodyJson()
        .extractingPath("$.type")
        .isEqualTo("https://tools.ietf.org/html/rfc9110#section-15.5.16");
    assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Unsupported Media Type");
    assertThat(result).bodyJson().extractingPath("$.status").isEqualTo(415);
    assertThat(result).bodyJson().doesNotHavePath("$.errors");
  }

  // ---- query parameters ----------------------------------------------------------------------

  @ParameterizedTest(name = "{0}={1} is refused")
  @CsvSource({"skip, abc", "take, abc", "skip, 1.5", "take, 99999999999", "skip, 1e3"})
  void refusesANonIntegerQueryParameterUnderItsName(String name, String value) {
    assertValidationProblem(
        get("/api/packages?" + name + "=" + value),
        Map.of(name, List.of("The value '" + value + "' is not valid.")));
  }

  // ---- trace id ------------------------------------------------------------------------------

  @Test
  void putsARandomTraceIdInTheW3cFormInEveryProblemBody() {
    assertThat(register("{"))
        .bodyJson()
        .extractingPath("$.traceId")
        .asString()
        .matches("00-(?!0{32})[0-9a-f]{32}-(?!0{16})[0-9a-f]{16}-00");
  }

  @Test
  void generatesANewTraceIdForEveryResponse() {
    String first = new String(register("{").getResponse().getContentAsByteArray(), UTF_8);
    String second = new String(register("{").getResponse().getContentAsByteArray(), UTF_8);

    assertThat(first).isNotEqualTo(second);
  }

  // ---- routing failures (RR-13) --------------------------------------------------------------

  @ParameterizedTest(name = "GET {0} is not found")
  @ValueSource(strings = {"/nope", "/api/nothing", "/api/packages/1/2/3", "/api/status/ping/x"})
  void answers404WithAnEmptyBodyForAnUnknownPath(String path) {
    MvcTestResult result = get(path);

    assertThat(result).hasStatus(404);
    assertThat(result).body().isEmpty();
    assertThat(result).headers().doesNotContainHeader(HttpHeaders.CONTENT_TYPE);
  }

  @ParameterizedTest(name = "{0} {1} allows {2}")
  @CsvSource({
    "DELETE, /api/packages, 'GET, POST'",
    "PUT, /api/packages, 'GET, POST'",
    "POST, /api/status, GET",
    "POST, /api/status/ping, GET"
  })
  void answers405WithAnEmptyBodyAndTheAllowedMethods(String method, String path, String allow) {
    MvcTestResult result = mvc.method(HttpMethod.valueOf(method)).uri(path).exchange();

    assertThat(result).hasStatus(405).headers().hasValue(HttpHeaders.ALLOW, allow);
    assertThat(result).body().isEmpty();
  }

  @Test
  void answers405WithAnEmptyAllowHeaderWhenTheFrameworkNamesNoMethods() {
    ResponseEntity<Void> answer =
        new ApiErrorAdvice(new Random(1))
            .methodNotAllowed(new HttpRequestMethodNotSupportedException("PATCH"));

    assertThat(answer.getStatusCode().value()).isEqualTo(405);
    assertThat(answer.getHeaders().getFirst(HttpHeaders.ALLOW)).isEmpty();
  }

  @Test
  void keepsTheSpringAnswerForHeadOnAnExistingRoute() {
    assertThat(mvc.method(HttpMethod.HEAD).uri("/api/status")).hasStatusOk();
  }

  @Test
  void keepsTheSpringAnswerForOptionsOnAnExistingRoute() {
    assertThat(mvc.options().uri("/api/packages")).hasStatusOk();
  }
}
