package com.example.aitoolkit.web;

import com.example.aitoolkit.security.CreatorName;
import com.example.aitoolkit.service.PackageService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * The package endpoints. Each action maps the failures of the service itself, as the .NET
 * controller does (ADR-008); only framework errors reach the advice.
 */
@RestController
@RequestMapping("/api/Packages")
class PackagesController {

  private static final Logger LOG = LoggerFactory.getLogger(PackagesController.class);
  private static final int MAX_TAKE = 100;
  private static final Pattern INTEGER_SEGMENT =
      Pattern.compile("[\\t-\\r ]*[+-]?[0-9]+[\\t-\\r ]*");

  private final PackageService packages;

  PackagesController(PackageService packages) {
    this.packages = packages;
  }

  @PostMapping
  ResponseEntity<?> register(
      @Valid @RequestBody CreatePackageDto createDto,
      Authentication authentication,
      UriComponentsBuilder uri) {
    String user = CreatorName.of(authentication);
    try {
      PackageResponseDto created = packages.register(createDto, user);
      LOG.info("Package {} registered successfully by {}", created.trackingNumber(), user);
      URI location =
          uri.path("/api/Packages/track/{trackingNumber}")
              .buildAndExpand(created.trackingNumber())
              .encode()
              .toUri();
      return ResponseEntity.created(location).body(created);
    } catch (IllegalArgumentException e) {
      LOG.warn("Invalid package registration request", e);
      return error(HttpStatus.BAD_REQUEST, "Invalid tracking number format", e.getMessage());
    } catch (IllegalStateException e) {
      if (isDuplicate(e)) {
        LOG.warn("Duplicate tracking number attempt", e);
        return error(HttpStatus.CONFLICT, "Tracking number must be unique", e.getMessage());
      }
      return registrationFailed(e);
    } catch (Exception e) {
      return registrationFailed(e);
    }
  }

  @GetMapping("/track/{trackingNumber}")
  ResponseEntity<?> getByTrackingNumber(@PathVariable String trackingNumber) {
    try {
      Optional<PackageResponseDto> found = packages.findByTrackingNumber(trackingNumber);
      if (found.isEmpty()) {
        return notFound("No package found with tracking number: " + trackingNumber);
      }
      return ResponseEntity.ok(found.get());
    } catch (Exception e) {
      LOG.error("Error retrieving package {}", trackingNumber, e);
      return error(
          HttpStatus.INTERNAL_SERVER_ERROR, "An error occurred while retrieving the package");
    }
  }

  @GetMapping("/{id}")
  ResponseEntity<?> getById(@PathVariable String id) {
    OptionalInt parsed = parseId(id);
    if (parsed.isEmpty()) {
      return ResponseEntity.notFound().build();
    }
    int packageId = parsed.getAsInt();
    try {
      Optional<PackageResponseDto> found = packages.findById(packageId);
      if (found.isEmpty()) {
        return notFound("No package found with ID: " + packageId);
      }
      return ResponseEntity.ok(found.get());
    } catch (Exception e) {
      LOG.error("Error retrieving package {}", packageId, e);
      return error(
          HttpStatus.INTERNAL_SERVER_ERROR, "An error occurred while retrieving the package");
    }
  }

  @GetMapping
  ResponseEntity<?> getAll(
      @RequestParam(defaultValue = "0") int skip, @RequestParam(defaultValue = "50") int take) {
    try {
      return ResponseEntity.ok(packages.list(skip, Math.min(take, MAX_TAKE)));
    } catch (Exception e) {
      LOG.error("Error retrieving packages", e);
      return error(HttpStatus.INTERNAL_SERVER_ERROR, "An error occurred while retrieving packages");
    }
  }

  /**
   * The route of the .NET action is {@code {id:int}}: a segment that does not parse as a 32-bit
   * integer (as {@code int.TryParse} with {@code NumberStyles.Integer} reads it) does not reach the
   * action, and the framework answers 404 with an empty body (A-04).
   */
  private static OptionalInt parseId(String segment) {
    if (!INTEGER_SEGMENT.matcher(segment).matches()) {
      return OptionalInt.empty();
    }
    try {
      return OptionalInt.of(Integer.parseInt(segment.strip()));
    } catch (NumberFormatException e) {
      return OptionalInt.empty();
    }
  }

  /** The .NET controller tests the message text, so the generator's exhaustion also matches. */
  private static boolean isDuplicate(IllegalStateException e) {
    return e.getMessage() != null && e.getMessage().contains("unique");
  }

  private static ResponseEntity<ErrorResponseDto> registrationFailed(Exception e) {
    LOG.error("Error registering package", e);
    return error(
        HttpStatus.INTERNAL_SERVER_ERROR, "An error occurred while registering the package");
  }

  private static ResponseEntity<ErrorResponseDto> notFound(String details) {
    return error(HttpStatus.NOT_FOUND, "Package not found", details);
  }

  private static ResponseEntity<ErrorResponseDto> error(HttpStatus status, String error) {
    return error(status, error, null);
  }

  private static ResponseEntity<ErrorResponseDto> error(
      HttpStatus status, String error, String details) {
    return ResponseEntity.status(status).body(new ErrorResponseDto(error, details));
  }
}
