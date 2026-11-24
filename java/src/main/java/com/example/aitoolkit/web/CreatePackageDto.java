package com.example.aitoolkit.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * The body of a package registration. The rules and messages are those of the .NET data annotations
 * (F-010). An empty tracking number is valid and means "generate one".
 *
 * <p>{@code \p{Nd}} is the .NET {@code \d}: any Unicode decimal digit, not only 0 to 9 (A-07).
 */
public record CreatePackageDto(
    @Pattern(
            regexp = "(" + CreatePackageDto.TRACKING_NUMBER_FORMAT + ")?",
            message = "Tracking number must follow format: PKG-XXXXX")
        String trackingNumber,
    @Size(
            max = 100,
            message =
                "The field ShipmentReference must be a string or array type with a maximum length of"
                    + " '100'.")
        String shipmentReference,
    @NotBlank(message = "Origin warehouse is required")
        @Size(
            max = 200,
            message =
                "The field OriginWarehouse must be a string or array type with a maximum length of"
                    + " '200'.")
        String originWarehouse,
    @NotBlank(message = "Final destination is required")
        @Size(
            max = 200,
            message =
                "The field FinalDestination must be a string or array type with a maximum length of"
                    + " '200'.")
        String finalDestination) {

  public static final String TRACKING_NUMBER_FORMAT = "PKG-\\p{Nd}{5}";
}
