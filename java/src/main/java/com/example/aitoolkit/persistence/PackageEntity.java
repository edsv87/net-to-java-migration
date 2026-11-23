package com.example.aitoolkit.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * A package in the logistics tracking system. Maps the existing table {@code Packages} exactly as
 * the .NET service created it (ADR-003). It is class and not a record because JPA needs a
 * no-argument constructor and field access; there are no setters because nothing updates a package.
 * It is not called {@code Package}, which clashes with {@code java.lang.Package}.
 */
@Entity
@Table(
    name = "Packages",
    indexes =
        @Index(name = "IX_Packages_TrackingNumber", columnList = "TrackingNumber", unique = true))
public class PackageEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "Id")
  private Integer id;

  @Column(name = "TrackingNumber", nullable = false, length = 50)
  private String trackingNumber;

  @Column(name = "ShipmentReference", length = 100)
  private String shipmentReference;

  @Column(name = "OriginWarehouse", nullable = false, length = 200)
  private String originWarehouse;

  @Column(name = "FinalDestination", nullable = false, length = 200)
  private String finalDestination;

  @Column(name = "CurrentStatus", nullable = false, length = 50)
  private String currentStatus;

  @Column(name = "CreatedAt", nullable = false)
  private Instant createdAt;

  @Column(name = "CreatedBy", nullable = false, length = 200)
  private String createdBy;

  /** For JPA only. */
  protected PackageEntity() {}

  public PackageEntity(
      String trackingNumber,
      String shipmentReference,
      String originWarehouse,
      String finalDestination,
      String currentStatus,
      Instant createdAt,
      String createdBy) {
    this.trackingNumber = trackingNumber;
    this.shipmentReference = shipmentReference;
    this.originWarehouse = originWarehouse;
    this.finalDestination = finalDestination;
    this.currentStatus = currentStatus;
    this.createdAt = createdAt;
    this.createdBy = createdBy;
  }

  public Integer getId() {
    return id;
  }

  public String getTrackingNumber() {
    return trackingNumber;
  }

  public String getShipmentReference() {
    return shipmentReference;
  }

  public String getOriginWarehouse() {
    return originWarehouse;
  }

  public String getFinalDestination() {
    return finalDestination;
  }

  public String getCurrentStatus() {
    return currentStatus;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public String getCreatedBy() {
    return createdBy;
  }
}
