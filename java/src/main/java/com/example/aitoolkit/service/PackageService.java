package com.example.aitoolkit.service;

import com.example.aitoolkit.persistence.OffsetPageable;
import com.example.aitoolkit.persistence.PackageEntity;
import com.example.aitoolkit.persistence.PackageRepository;
import com.example.aitoolkit.web.CreatePackageDto;
import com.example.aitoolkit.web.PackageResponseDto;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The package rules of the .NET {@code PackageService}: registration, lookups and paging. Failures
 * are plain exceptions that the controller maps (ADR-008).
 */
@Service
@Transactional
public class PackageService {

  private static final int MAX_ATTEMPTS = 100;

  // Like the .NET IsMatch with ^ and $: a final newline is accepted here. The DTO rule rejects it
  // first, so it cannot reach this check through HTTP.
  private static final Pattern TRACKING_NUMBER =
      Pattern.compile("^" + CreatePackageDto.TRACKING_NUMBER_FORMAT + "$", Pattern.UNIX_LINES);

  private final PackageRepository packages;
  private final Clock clock;
  private final RandomGenerator random;

  public PackageService(PackageRepository packages, Clock clock, RandomGenerator random) {
    this.packages = packages;
    this.clock = clock;
    this.random = random;
  }

  public PackageResponseDto register(CreatePackageDto dto, String createdBy) {
    String trackingNumber = trackingNumberFor(dto);
    if (packages.existsByTrackingNumber(trackingNumber)) {
      throw new IllegalStateException("Tracking number must be unique");
    }
    PackageEntity created =
        packages.save(
            new PackageEntity(
                trackingNumber,
                dto.shipmentReference(),
                dto.originWarehouse(),
                dto.finalDestination(),
                "Created",
                clock.instant(),
                Objects.requireNonNullElse(createdBy, "System")));
    return toResponse(created);
  }

  @Transactional(readOnly = true)
  public Optional<PackageResponseDto> findByTrackingNumber(String trackingNumber) {
    return packages.findFirstByTrackingNumber(trackingNumber).map(PackageService::toResponse);
  }

  @Transactional(readOnly = true)
  public Optional<PackageResponseDto> findById(int id) {
    return packages.findById(id).map(PackageService::toResponse);
  }

  @Transactional(readOnly = true)
  public List<PackageResponseDto> list(int skip, int take) {
    return packages.findAllByOrderByCreatedAtDesc(new OffsetPageable(skip, take)).stream()
        .map(PackageService::toResponse)
        .toList();
  }

  private String trackingNumberFor(CreatePackageDto dto) {
    String provided = dto.trackingNumber();
    if (provided == null || provided.isEmpty()) {
      return generateUniqueTrackingNumber();
    }
    if (!TRACKING_NUMBER.matcher(provided).find()) {
      throw new IllegalArgumentException(
          "Invalid tracking number format. Expected format: PKG-XXXXX");
    }
    return provided;
  }

  /** The 100th candidate ends the search without being checked, as in .NET. */
  private String generateUniqueTrackingNumber() {
    int attempts = 0;
    String candidate;
    do {
      candidate = "PKG-" + random.nextInt(10000, 99999);
      attempts++;
      if (attempts >= MAX_ATTEMPTS) {
        throw new IllegalStateException(
            "Unable to generate unique tracking number after maximum attempts");
      }
    } while (packages.existsByTrackingNumber(candidate));
    return candidate;
  }

  private static PackageResponseDto toResponse(PackageEntity entity) {
    return new PackageResponseDto(
        entity.getId(),
        entity.getTrackingNumber(),
        entity.getShipmentReference(),
        entity.getOriginWarehouse(),
        entity.getFinalDestination(),
        entity.getCurrentStatus(),
        entity.getCreatedAt());
  }
}
