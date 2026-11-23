package com.example.aitoolkit.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PackageRepository extends JpaRepository<PackageEntity, Integer> {

  /** First match, like {@code FirstOrDefault} in .NET. The unique index allows at most one. */
  Optional<PackageEntity> findFirstByTrackingNumber(String trackingNumber);

  boolean existsByTrackingNumber(String trackingNumber);

  /**
   * Newest first, with no tie-breaker, like the .NET query. Returns a list so no count query runs.
   */
  List<PackageEntity> findAllByOrderByCreatedAtDesc(Pageable page);
}
