package com.example.aitoolkit.persistence;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * A row offset and a row limit: the {@code Skip}/{@code Take} paging of the .NET application, which
 * a page number and size cannot express for an arbitrary offset. A negative offset or limit is
 * rejected, so a request with such a value ends in an error (ADR-009, deviation DEV-11).
 */
public final class OffsetPageable implements Pageable {

  private final long offset;
  private final int limit;

  public OffsetPageable(long offset, int limit) {
    if (offset < 0) {
      throw new IllegalArgumentException("Offset must not be negative: " + offset);
    }
    if (limit < 0) {
      throw new IllegalArgumentException("Limit must not be negative: " + limit);
    }
    this.offset = offset;
    this.limit = limit;
  }

  @Override
  public int getPageNumber() {
    return limit == 0 ? 0 : (int) (offset / limit);
  }

  @Override
  public int getPageSize() {
    return limit;
  }

  @Override
  public long getOffset() {
    return offset;
  }

  @Override
  public Sort getSort() {
    return Sort.unsorted();
  }

  @Override
  public Pageable next() {
    return new OffsetPageable(offset + limit, limit);
  }

  @Override
  public Pageable previousOrFirst() {
    return hasPrevious() ? new OffsetPageable(Math.max(0, offset - limit), limit) : first();
  }

  @Override
  public Pageable first() {
    return new OffsetPageable(0, limit);
  }

  @Override
  public Pageable withPage(int pageNumber) {
    return new OffsetPageable((long) pageNumber * limit, limit);
  }

  @Override
  public boolean hasPrevious() {
    return offset > 0;
  }
}
