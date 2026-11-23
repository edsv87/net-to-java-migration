package com.example.aitoolkit.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OffsetPageableTest {

  @Test
  void carriesTheOffsetAndTheLimitWithoutSorting() {
    OffsetPageable page = new OffsetPageable(20, 10);

    assertThat(page.getOffset()).isEqualTo(20);
    assertThat(page.getPageSize()).isEqualTo(10);
    assertThat(page.getSort().isUnsorted()).isTrue();
    assertThat(page.isPaged()).isTrue();
  }

  @Test
  void derivesThePageNumberFromTheOffset() {
    assertThat(new OffsetPageable(25, 10).getPageNumber()).isEqualTo(2);
  }

  @Test
  void aLimitOfZeroIsAllowedAndHasPageNumberZero() {
    OffsetPageable none = new OffsetPageable(7, 0);

    assertThat(none.getPageSize()).isZero();
    assertThat(none.getPageNumber()).isZero();
  }

  @ParameterizedTest(name = "[{index}] offset {0}, limit {1}")
  @CsvSource({"-1, 10", "0, -1", "-5, -5"})
  void rejectsANegativeOffsetOrLimit(long offset, int limit) {
    assertThatIllegalArgumentException().isThrownBy(() -> new OffsetPageable(offset, limit));
  }

  @Test
  void saysWhichValueWasRejected() {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new OffsetPageable(-3, 10))
        .withMessage("Offset must not be negative: -3");
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new OffsetPageable(0, -2))
        .withMessage("Limit must not be negative: -2");
  }

  @Test
  void movesForwardByOneLimit() {
    OffsetPageable next = (OffsetPageable) new OffsetPageable(10, 5).next();

    assertThat(next.getOffset()).isEqualTo(15);
    assertThat(next.getPageSize()).isEqualTo(5);
  }

  @Test
  void movesBackByOneLimitButNotBelowZero() {
    assertThat(new OffsetPageable(10, 5).previousOrFirst().getOffset()).isEqualTo(5);
    assertThat(new OffsetPageable(3, 5).previousOrFirst().getOffset()).isZero();
    assertThat(new OffsetPageable(0, 5).previousOrFirst().getOffset()).isZero();
  }

  @Test
  void hasAPreviousPageOnlyWhenTheOffsetIsAboveZero() {
    assertThat(new OffsetPageable(1, 5).hasPrevious()).isTrue();
    assertThat(new OffsetPageable(0, 5).hasPrevious()).isFalse();
  }

  @Test
  void firstAndWithPageUseTheSameLimit() {
    OffsetPageable page = new OffsetPageable(40, 8);

    assertThat(page.first().getOffset()).isZero();
    assertThat(page.withPage(3).getOffset()).isEqualTo(24);
    assertThat(page.withPage(3).getPageSize()).isEqualTo(8);
  }
}
