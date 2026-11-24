package com.trovanahub.gwena.hie;

import java.time.Duration;
import java.util.Optional;

/** A failed HIE interaction. Messages must not contain PHI. */
public class HieException extends RuntimeException {

  private final HieErrorKind kind;
  private final Integer httpStatus;
  private final String correlationId;
  private final Duration retryAfter;

  public HieException(HieErrorKind kind, String message) {
    this(kind, message, null, null, null, null);
  }

  public HieException(
      HieErrorKind kind, String message, Integer httpStatus, String correlationId, Duration retryAfter, Throwable cause) {
    super(message, cause);
    this.kind = kind;
    this.httpStatus = httpStatus;
    this.correlationId = correlationId;
    this.retryAfter = retryAfter;
  }

  public HieErrorKind kind() {
    return kind;
  }

  public boolean retryable() {
    return kind.retryable();
  }

  public Optional<Integer> httpStatus() {
    return Optional.ofNullable(httpStatus);
  }

  public Optional<String> correlationId() {
    return Optional.ofNullable(correlationId);
  }

  public Optional<Duration> retryAfter() {
    return Optional.ofNullable(retryAfter);
  }
}
