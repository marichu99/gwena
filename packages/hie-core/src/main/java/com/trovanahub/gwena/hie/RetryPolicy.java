package com.trovanahub.gwena.hie;

import java.time.Duration;
import java.util.function.DoubleSupplier;

/** Exponential backoff with full jitter. */
public record RetryPolicy(int maxAttempts, Duration baseDelay, Duration maxDelay) {

  public static final RetryPolicy DEFAULT = new RetryPolicy(5, Duration.ofMillis(500), Duration.ofSeconds(30));

  public RetryPolicy {
    if (maxAttempts < 1) throw new IllegalArgumentException("maxAttempts must be >= 1");
  }

  /** Delay before retry number {@code attempt} (1-based). {@code random} returns [0,1). */
  public Duration backoff(int attempt, DoubleSupplier random) {
    long base = baseDelay.toMillis();
    int shift = Math.min(Math.max(0, attempt - 1), 30);
    long ceiling = Math.min(maxDelay.toMillis(), base << shift);
    return Duration.ofMillis((long) Math.floor(random.getAsDouble() * ceiling));
  }
}
