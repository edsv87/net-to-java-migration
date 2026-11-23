package com.example.aitoolkit.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Behaviour that must be the same on the in-memory store and on PostgreSQL. The two integration
 * test classes below run it against each store.
 */
abstract class PackageRepositoryContract {

  static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");

  private final PackageRepository repository;

  protected PackageRepositoryContract(PackageRepository repository) {
    this.repository = repository;
  }

  static PackageEntity aPackage(String trackingNumber, Instant createdAt) {
    return new PackageEntity(
        trackingNumber, "SHIP-1", "Hamburg Hub", "Berlin Hub", "Created", createdAt, "alice");
  }

  @BeforeEach
  void emptyTheTable() {
    repository.deleteAll();
  }

  /** Saves five packages in an order that differs from their creation order. */
  private void saveFivePackages() {
    repository.saveAll(
        List.of(
            aPackage("PKG-00003", T0.plusSeconds(3)),
            aPackage("PKG-00001", T0.plusSeconds(1)),
            aPackage("PKG-00005", T0.plusSeconds(5)),
            aPackage("PKG-00002", T0.plusSeconds(2)),
            aPackage("PKG-00004", T0.plusSeconds(4))));
  }

  private List<String> trackingNumbers(List<PackageEntity> packages) {
    return packages.stream().map(PackageEntity::getTrackingNumber).toList();
  }

  @Test
  void savesAPackageAndReadsItBackWithAGeneratedId() {
    PackageEntity saved = repository.save(aPackage("PKG-12345", T0));

    PackageEntity read = repository.findById(saved.getId()).orElseThrow();

    assertThat(saved.getId()).isPositive();
    assertThat(read.getTrackingNumber()).isEqualTo("PKG-12345");
    assertThat(read.getShipmentReference()).isEqualTo("SHIP-1");
    assertThat(read.getOriginWarehouse()).isEqualTo("Hamburg Hub");
    assertThat(read.getFinalDestination()).isEqualTo("Berlin Hub");
    assertThat(read.getCurrentStatus()).isEqualTo("Created");
    assertThat(read.getCreatedAt()).isEqualTo(T0);
    assertThat(read.getCreatedBy()).isEqualTo("alice");
  }

  @Test
  void storesAMissingShipmentReferenceAsNull() {
    PackageEntity saved =
        repository.save(
            new PackageEntity("PKG-00001", null, "Hub A", "Hub B", "Created", T0, "System"));

    assertThat(repository.findById(saved.getId()).orElseThrow().getShipmentReference()).isNull();
  }

  @Test
  void findsAPackageByItsTrackingNumber() {
    repository.save(aPackage("PKG-12345", T0));

    assertThat(repository.findFirstByTrackingNumber("PKG-12345"))
        .hasValueSatisfying(p -> assertThat(p.getOriginWarehouse()).isEqualTo("Hamburg Hub"));
  }

  @Test
  void findsNothingForAnUnknownOrDifferentlyCasedTrackingNumber() {
    repository.save(aPackage("PKG-12345", T0));

    assertThat(repository.findFirstByTrackingNumber("PKG-00000")).isEmpty();
    assertThat(repository.findFirstByTrackingNumber("pkg-12345")).isEmpty();
  }

  @Test
  void tellsWhetherATrackingNumberExists() {
    repository.save(aPackage("PKG-12345", T0));

    assertThat(repository.existsByTrackingNumber("PKG-12345")).isTrue();
    assertThat(repository.existsByTrackingNumber("PKG-00000")).isFalse();
  }

  @Test
  void listsTheNewestPackageFirst() {
    saveFivePackages();

    assertThat(trackingNumbers(repository.findAllByOrderByCreatedAtDesc(new OffsetPageable(0, 50))))
        .containsExactly("PKG-00005", "PKG-00004", "PKG-00003", "PKG-00002", "PKG-00001");
  }

  @Test
  void appliesTheOffsetAndTheLimit() {
    saveFivePackages();

    assertThat(trackingNumbers(repository.findAllByOrderByCreatedAtDesc(new OffsetPageable(1, 2))))
        .containsExactly("PKG-00004", "PKG-00003");
    assertThat(trackingNumbers(repository.findAllByOrderByCreatedAtDesc(new OffsetPageable(3, 10))))
        .containsExactly("PKG-00002", "PKG-00001");
  }

  @Test
  void returnsAnEmptyListWhenTheOffsetIsBeyondTheData() {
    saveFivePackages();

    assertThat(repository.findAllByOrderByCreatedAtDesc(new OffsetPageable(99_999, 50))).isEmpty();
  }

  @Test
  void returnsAnEmptyListForALimitOfZero() {
    saveFivePackages();

    assertThat(repository.findAllByOrderByCreatedAtDesc(new OffsetPageable(0, 0))).isEmpty();
  }

  @Test
  void rejectsADuplicateTrackingNumber() {
    repository.saveAndFlush(aPackage("PKG-12345", T0));

    assertThatThrownBy(() -> repository.saveAndFlush(aPackage("PKG-12345", T0.plusSeconds(1))))
        .isInstanceOf(DataIntegrityViolationException.class);
    assertThat(repository.count()).isEqualTo(1);
  }
}
