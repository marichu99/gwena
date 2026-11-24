package com.trovanahub.gwena.hie.afyalink;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;

/**
 * Connection settings for the AfyaLink API.
 *
 * @param baseUrl the API base, e.g. DHA's UAT {@code https://ilm-dev.dha.go.ke/uat-middleware/api/v1}
 *     (docs/dha/afyalink-public-api.md). Paths such as {@code /patients} are appended to it.
 * @param timeout per request
 * @param tokenEncoding how the token request body is sent; the docs show both (OQ-AUTH-05)
 * @param fallbackTokenLifetime used when the token response has no positive {@code expires_in}. The
 *     docs' example shows {@code 0} (OQ-AUTH-03).
 * @param tokenRefreshSkew a token is replaced this long before it expires
 */
public record AfyaLinkConfig(
    URI baseUrl,
    Duration timeout,
    TokenEncoding tokenEncoding,
    Duration fallbackTokenLifetime,
    Duration tokenRefreshSkew) {

  /** TODO(DHA-SPEC): confirm the token request encoding in the sandbox (OQ-AUTH-05). */
  public enum TokenEncoding {
    /** As in the docs' cURL example. */
    FORM,
    /** As in the docs' example request body. */
    JSON
  }

  public AfyaLinkConfig {
    Objects.requireNonNull(baseUrl, "baseUrl");
    Objects.requireNonNull(timeout, "timeout");
    Objects.requireNonNull(tokenEncoding, "tokenEncoding");
    Objects.requireNonNull(fallbackTokenLifetime, "fallbackTokenLifetime");
    Objects.requireNonNull(tokenRefreshSkew, "tokenRefreshSkew");
    if (baseUrl.getScheme() == null || baseUrl.getHost() == null) {
      throw new IllegalArgumentException("baseUrl must be absolute");
    }
    if (baseUrl.getQuery() != null || baseUrl.getFragment() != null) {
      throw new IllegalArgumentException("baseUrl must not have a query or fragment");
    }
    if (fallbackTokenLifetime.isNegative() || fallbackTokenLifetime.isZero()) {
      throw new IllegalArgumentException("fallbackTokenLifetime must be positive");
    }
  }

  public static AfyaLinkConfig defaults(URI baseUrl) {
    return new AfyaLinkConfig(
        baseUrl, Duration.ofSeconds(20), TokenEncoding.FORM, Duration.ofMinutes(5), Duration.ofSeconds(30));
  }

  /** The full URL for an API path such as {@code /patients}, without a query. */
  String url(String path) {
    if (!path.startsWith("/")) throw new IllegalArgumentException("path must start with /");
    String base = baseUrl.toString();
    return (base.endsWith("/") ? base.substring(0, base.length() - 1) : base) + path;
  }
}
