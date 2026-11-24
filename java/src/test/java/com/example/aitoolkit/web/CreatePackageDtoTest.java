package com.example.aitoolkit.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** F-010 (DTO part): the create-package rules and the exact messages of the .NET annotations. */
class CreatePackageDtoTest {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private static final String FORMAT_MESSAGE =
      "trackingNumber: Tracking number must follow format: PKG-XXXXX";

  private static CreatePackageDto dto(
      String trackingNumber, String reference, String origin, String destination) {
    return new CreatePackageDto(trackingNumber, reference, origin, destination);
  }

  private static CreatePackageDto withTrackingNumber(String trackingNumber) {
    return dto(trackingNumber, null, "Hamburg Hub", "Berlin Distribution Center");
  }

  private static List<String> violations(CreatePackageDto dto) {
    return VALIDATOR.validate(dto).stream()
        .map(v -> v.getPropertyPath() + ": " + v.getMessage())
        .sorted()
        .toList();
  }

  // ---- the whole request ---------------------------------------------------------------------

  @Test
  void acceptsARequestWithAllFields() {
    assertThat(violations(dto("PKG-12345", "SHIP-001", "Hamburg Hub", "Berlin"))).isEmpty();
  }

  @Test
  void acceptsARequestWithOnlyTheRequiredFields() {
    assertThat(violations(dto(null, null, "Hamburg Hub", "Berlin"))).isEmpty();
  }

  @Test
  void reportsEveryBrokenRuleAtOnce() {
    assertThat(violations(dto("nope", "r".repeat(101), "", " ")))
        .containsExactly(
            "finalDestination: Final destination is required",
            "originWarehouse: Origin warehouse is required",
            "shipmentReference: The field ShipmentReference must be a string or array type with a"
                + " maximum length of '100'.",
            FORMAT_MESSAGE);
  }

  @Test
  void keepsSurroundingWhitespaceOfRequiredTextAndCountsItInTheLength() {
    assertThat(violations(dto(null, null, "  Hamburg Hub  ", "\tBerlin\t"))).isEmpty();
  }

  // ---- tracking number -----------------------------------------------------------------------

  @ParameterizedTest(name = "tracking number \"{0}\" is valid")
  @NullAndEmptySource
  @ValueSource(
      strings = {
        "PKG-12345",
        "PKG-00000",
        "PKG-99999",
        "PKG-１２３４５", // fullwidth digits, RR-04 (A.010)
        "PKG-١٢٣٤٥" // Arabic-Indic digits, RR-04 (A.011)
      })
  void acceptsAnEmptyTrackingNumberAndEveryFiveDigitNumber(String trackingNumber) {
    assertThat(violations(withTrackingNumber(trackingNumber))).isEmpty();
  }

  @ParameterizedTest(name = "tracking number \"{0}\" is invalid")
  @ValueSource(
      strings = {
        "INVALID123",
        "pkg-12345", // lowercase prefix, RR-04 (A.009)
        "Pkg-12345",
        "PKG-1234",
        "PKG-123456",
        "PKG-12A45",
        "PKG12345",
        "PKG-12345\n", // trailing newline, RR-04 (A.012)
        "PKG-12345\r\n",
        "\nPKG-12345",
        " PKG-12345",
        "PKG-12345 ",
        "PKG- 2345",
        " ", // whitespace, RR-04 (A.008)
        "   "
      })
  void rejectsAnythingElseWithTheFormatMessage(String trackingNumber) {
    assertThat(violations(withTrackingNumber(trackingNumber))).containsExactly(FORMAT_MESSAGE);
  }

  // ---- required text -------------------------------------------------------------------------

  @ParameterizedTest(name = "origin warehouse \"{0}\" is missing")
  @NullAndEmptySource
  @ValueSource(strings = {" ", "   ", "\t", "\n", " \t\r\n "})
  void requiresTheOriginWarehouse(String origin) {
    assertThat(violations(dto(null, null, origin, "Berlin")))
        .containsExactly("originWarehouse: Origin warehouse is required");
  }

  @ParameterizedTest(name = "final destination \"{0}\" is missing")
  @NullAndEmptySource
  @ValueSource(strings = {" ", "   ", "\t", "\n", " \t\r\n "})
  void requiresTheFinalDestination(String destination) {
    assertThat(violations(dto(null, null, "Hamburg Hub", destination)))
        .containsExactly("finalDestination: Final destination is required");
  }

  // ---- maximum lengths -----------------------------------------------------------------------

  static Stream<Arguments> limitedFields() {
    Function<String, CreatePackageDto> reference = v -> dto(null, v, "Hamburg Hub", "Berlin");
    Function<String, CreatePackageDto> origin = v -> dto(null, null, v, "Berlin");
    Function<String, CreatePackageDto> destination = v -> dto(null, null, "Hamburg Hub", v);
    return Stream.of(
        Arguments.of("shipmentReference", "ShipmentReference", reference, 100),
        Arguments.of("originWarehouse", "OriginWarehouse", origin, 200),
        Arguments.of("finalDestination", "FinalDestination", destination, 200));
  }

  @ParameterizedTest(name = "{0} accepts exactly {3} characters")
  @MethodSource("limitedFields")
  void acceptsTextOfTheMaximumLength(
      String property, String name, Function<String, CreatePackageDto> build, int max) {
    assertThat(violations(build.apply("x".repeat(max)))).isEmpty();
  }

  @ParameterizedTest(name = "{0} rejects {3} + 1 characters")
  @MethodSource("limitedFields")
  void rejectsTextOneCharacterOverTheMaximum(
      String property, String name, Function<String, CreatePackageDto> build, int max) {
    assertThat(violations(build.apply("x".repeat(max + 1))))
        .containsExactly(
            property
                + ": The field "
                + name
                + " must be a string or array type with a maximum length of '"
                + max
                + "'.");
  }

  @Test
  void acceptsAnEmptyShipmentReference() {
    assertThat(violations(dto(null, "", "Hamburg Hub", "Berlin"))).isEmpty();
  }
}
