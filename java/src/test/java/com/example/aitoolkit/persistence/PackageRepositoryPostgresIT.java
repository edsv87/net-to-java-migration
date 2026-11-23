package com.example.aitoolkit.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManagerFactory;
import java.time.Duration;
import java.time.Instant;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * The repository on a real PostgreSQL 16 whose schema comes from the Flyway script V1. The context
 * only starts when Hibernate's {@code validate} accepts that schema.
 */
@SpringBootTest
@Testcontainers
class PackageRepositoryPostgresIT extends PackageRepositoryContract {

  @Container
  static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16.16-alpine");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("database.url", POSTGRES::getJdbcUrl);
    registry.add("database.username", POSTGRES::getUsername);
    registry.add("database.password", POSTGRES::getPassword);
  }

  private final PackageRepository repository;
  private final Flyway flyway;
  private final EntityManagerFactory entityManagerFactory;

  @Autowired
  PackageRepositoryPostgresIT(
      PackageRepository repository, Flyway flyway, EntityManagerFactory entityManagerFactory) {
    super(repository);
    this.repository = repository;
    this.flyway = flyway;
    this.entityManagerFactory = entityManagerFactory;
  }

  @Test
  void hibernateValidatesTheSchemaThatFlywayCreated() {
    assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("1");
    assertThat(entityManagerFactory.getProperties())
        .containsEntry("hibernate.hbm2ddl.auto", "validate");
  }

  @Test
  void createdAtKeepsAtMostMicrosecondPrecision() {
    Instant written = Instant.parse("2026-01-01T10:00:00.123456789Z");
    Integer id = repository.save(aPackage("PKG-00001", written)).getId();

    Instant read = repository.findById(id).orElseThrow().getCreatedAt();

    assertThat(read.getNano() % 1_000).isZero();
    assertThat(Duration.between(read, written).abs()).isLessThan(Duration.ofNanos(1_000));
  }
}
