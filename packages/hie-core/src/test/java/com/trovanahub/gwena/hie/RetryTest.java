package com.trovanahub.gwena.hie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RetryTest {

  private static final RetryPolicy POLICY = new RetryPolicy(4, Duration.ofMillis(100), Duration.ofMillis(1000));

  private final List<Duration> sleeps = new ArrayList<>();

  private Retry retry(double random) {
    return new Retry(POLICY, sleeps::add, () -> random, (a, e, d) -> {});
  }

  @Test
  void backoffGrowsExponentiallyAndIsCapped() {
    assertThat(POLICY.backoff(1, () -> 0.999999)).isEqualTo(Duration.ofMillis(99));
    assertThat(POLICY.backoff(3, () -> 0.999999)).isEqualTo(Duration.ofMillis(399));
    assertThat(POLICY.backoff(10, () -> 0.999999)).isEqualTo(Duration.ofMillis(999));
  }

  @Test
  void retriesRetryableErrorsThenSucceeds() {
    AtomicInteger calls = new AtomicInteger();
    String result =
        retry(1).call(
            attempt -> {
              calls.incrementAndGet();
              if (attempt == 1) throw new HieException(HieErrorKind.UNAVAILABLE, "down");
              if (attempt == 2) throw new HieException(HieErrorKind.TRANSPORT, "timeout");
              return "ok";
            });
    assertThat(result).isEqualTo("ok");
    assertThat(calls).hasValue(3);
  }

  @Test
  void doesNotRetryValidationErrors() {
    AtomicInteger calls = new AtomicInteger();
    assertThatThrownBy(
            () ->
                retry(1).call(
                    a -> {
                      calls.incrementAndGet();
                      throw new HieException(HieErrorKind.VALIDATION, "bad bundle");
                    }))
        .hasMessage("bad bundle");
    assertThat(calls).hasValue(1);
  }

  @Test
  void givesUpAfterMaxAttempts() {
    AtomicInteger calls = new AtomicInteger();
    assertThatThrownBy(
            () ->
                retry(1).call(
                    a -> {
                      calls.incrementAndGet();
                      throw new HieException(HieErrorKind.UNAVAILABLE, "down");
                    }))
        .hasMessage("down");
    assertThat(calls).hasValue(4);
  }

  @Test
  void honoursRetryAfterWhenLargerThanBackoff() {
    retry(0.5)
        .call(
            attempt -> {
              if (attempt == 1) {
                throw new HieException(
                    HieErrorKind.RATE_LIMITED, "slow down", 429, null, Duration.ofSeconds(5), null);
              }
              return "ok";
            });
    assertThat(sleeps).containsExactly(Duration.ofSeconds(5));
  }

  @ParameterizedTest
  @CsvSource({"401,AUTH", "403,AUTH", "404,NOT_FOUND", "409,CONFLICT", "422,VALIDATION", "429,RATE_LIMITED", "503,UNAVAILABLE", "500,UNKNOWN"})
  void classifiesHttpStatus(int status, HieErrorKind kind) {
    assertThat(HieErrorKind.fromHttpStatus(status)).isEqualTo(kind);
  }

  @Test
  void successStatusHasNoErrorKind() {
    assertThat(HieErrorKind.fromHttpStatus(200)).isNull();
  }
}
