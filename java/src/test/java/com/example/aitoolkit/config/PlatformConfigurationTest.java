package com.example.aitoolkit.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.IntSummaryStatistics;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class PlatformConfigurationTest {

  private static final int ORIGIN = 10_000;
  private static final int BOUND = 99_999;

  private final PlatformConfiguration configuration = new PlatformConfiguration();

  @Test
  void clockIsUtcAndShowsTheCurrentTime() {
    Clock clock = configuration.clock();

    assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
    assertThat(Duration.between(clock.instant(), Instant.now()).abs())
        .isLessThan(Duration.ofSeconds(5));
  }

  @Test
  void randomValuesStayInsideTheRequestedRangeAndVary() {
    RandomGenerator random = configuration.randomGenerator();

    IntSummaryStatistics statistics =
        IntStream.range(0, 100_000).map(i -> random.nextInt(ORIGIN, BOUND)).summaryStatistics();

    assertThat(statistics.getMin()).isGreaterThanOrEqualTo(ORIGIN);
    assertThat(statistics.getMax()).isLessThan(BOUND);
    assertThat(statistics.getMax()).isGreaterThan(statistics.getMin());
  }

  @Test
  void oneInstanceCanBeSharedBetweenThreads() {
    RandomGenerator shared = configuration.randomGenerator();

    IntSummaryStatistics statistics =
        IntStream.range(0, 400_000)
            .parallel()
            .map(i -> shared.nextInt(ORIGIN, BOUND))
            .summaryStatistics();

    assertThat(statistics.getCount()).isEqualTo(400_000);
    assertThat(statistics.getMin()).isGreaterThanOrEqualTo(ORIGIN);
    assertThat(statistics.getMax()).isLessThan(BOUND);
  }
}
