package com.example.aitoolkit.config;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

/**
 * Writes an {@link Instant} the way the .NET service does: ISO 8601 in UTC with the {@code Z}
 * suffix, a fraction of at most 7 digits (100 ns ticks, truncated, not rounded) and no trailing
 * zeros. A whole second has no fraction at all (inferred from the .NET round-trip format).
 */
final class DotNetInstantSerializer extends ValueSerializer<Instant> {

  private static final int NANOS_PER_TICK = 100;
  private static final DateTimeFormatter SECONDS =
      DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss", Locale.ROOT).withZone(ZoneOffset.UTC);

  @Override
  public void serialize(Instant value, JsonGenerator generator, SerializationContext context) {
    generator.writeString(format(value));
  }

  static String format(Instant value) {
    String ticks = String.format(Locale.ROOT, "%07d", value.getNano() / NANOS_PER_TICK);
    String fraction = ticks.replaceFirst("0+$", "");
    String seconds = SECONDS.format(value);
    return fraction.isEmpty() ? seconds + "Z" : seconds + "." + fraction + "Z";
  }
}
