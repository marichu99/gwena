package com.trovanahub.gwena.hie;

/**
 * Error taxonomy for HIE calls. Callers branch on the kind, never on raw HTTP codes.
 *
 * <p>TODO(DHA-SPEC): map AfyaLink's own error codes / OperationOutcome issue codes into these kinds
 * once the error catalogue is provided (OQ-GEN-04). Until then the mapping is by HTTP status only.
 */
public enum HieErrorKind {
  /** Network down, DNS, TLS, timeout, facility firewall blocking AfyaLink. */
  TRANSPORT(true),
  /** 502/503/504 from AfyaLink. */
  UNAVAILABLE(true),
  /** 429. */
  RATE_LIMITED(true),
  /** 401/403: bad or expired token, or missing scope. */
  AUTH(false),
  /** Patient, practitioner or facility not in the registry. */
  NOT_FOUND(false),
  /** 400/422: payload rejected. */
  VALIDATION(false),
  /** 409: duplicate submission, version conflict on update. */
  CONFLICT(false),
  UNKNOWN(false);

  private final boolean retryable;

  HieErrorKind(boolean retryable) {
    this.retryable = retryable;
  }

  public boolean retryable() {
    return retryable;
  }

  /** Returns the kind for a non-2xx status, or null for 2xx. */
  public static HieErrorKind fromHttpStatus(int status) {
    if (status >= 200 && status < 300) return null;
    return switch (status) {
      case 401, 403 -> AUTH;
      case 404 -> NOT_FOUND;
      case 409 -> CONFLICT;
      case 429 -> RATE_LIMITED;
      case 400, 422 -> VALIDATION;
      case 502, 503, 504 -> UNAVAILABLE;
      default -> UNKNOWN;
    };
  }
}
