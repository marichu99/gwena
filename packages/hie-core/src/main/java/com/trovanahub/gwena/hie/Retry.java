package com.trovanahub.gwena.hie;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;
import java.util.function.IntFunction;

/**
 * Retries only errors that are safe to retry ({@link HieException#retryable()}). Anything else is
 * rethrown at once. Callers must only wrap operations that are idempotent or carry an idempotency
 * key.
 */
public final class Retry {

  /** Blocking sleep, injectable for tests. */
  @FunctionalInterface
  public interface Sleeper {
    void sleep(Duration d) throws InterruptedException;
  }

  /** Called before each retry; use it for logging and metrics. */
  @FunctionalInterface
  public interface RetryListener {
    void onRetry(int attempt, HieException error, Duration delay);
  }

  private final RetryPolicy policy;
  private final Sleeper sleeper;
  private final DoubleSupplier random;
  private final RetryListener listener;

  public Retry(RetryPolicy policy, Sleeper sleeper, DoubleSupplier random, RetryListener listener) {
    this.policy = policy;
    this.sleeper = sleeper;
    this.random = random;
    this.listener = listener;
  }

  public static Retry withDefaults(RetryListener listener) {
    return new Retry(
        RetryPolicy.DEFAULT, d -> Thread.sleep(d.toMillis()), () -> ThreadLocalRandom.current().nextDouble(), listener);
  }

  /** @param op receives the 1-based attempt number */
  public <T> T call(IntFunction<T> op) {
    for (int attempt = 1; ; attempt++) {
      try {
        return op.apply(attempt);
      } catch (HieException e) {
        if (!e.retryable() || attempt >= policy.maxAttempts()) {
          throw e;
        }
        Duration backoff = policy.backoff(attempt, random);
        Duration delay = e.retryAfter().filter(ra -> ra.compareTo(backoff) > 0).orElse(backoff);
        listener.onRetry(attempt, e, delay);
        try {
          sleeper.sleep(delay);
        } catch (InterruptedException ie) {
          Thread.currentThread().interrupt();
          throw e;
        }
      }
    }
  }
}
