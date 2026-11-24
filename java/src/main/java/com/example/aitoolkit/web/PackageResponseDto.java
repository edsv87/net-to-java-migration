package com.example.aitoolkit.web;

import java.time.Instant;

/** A package as the API returns it. The creator is stored but never returned. */
public record PackageResponseDto(
    int id,
    String trackingNumber,
    String shipmentReference,
    String originWarehouse,
    String finalDestination,
    String currentStatus,
    Instant createdAt) {}
