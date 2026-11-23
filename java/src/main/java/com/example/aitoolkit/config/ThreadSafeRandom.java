package com.example.aitoolkit.config;

import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

/**
 * A random source that can be shared between threads. The shared {@code Random} of the .NET
 * application is not thread-safe; here every call uses the generator of the calling thread.
 */
final class ThreadSafeRandom implements RandomGenerator {

  @Override
  public long nextLong() {
    return ThreadLocalRandom.current().nextLong();
  }
}
