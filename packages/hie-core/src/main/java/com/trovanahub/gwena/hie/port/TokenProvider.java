package com.trovanahub.gwena.hie.port;

/**
 * OAuth 2.0 access tokens for AfyaLink.
 *
 * <p>TODO(DHA-SPEC): grant type, token endpoint, scopes and expiry semantics (OQ-AUTH-01..04).
 */
public interface TokenProvider {

  String accessToken();

  /** Drops the cached token, e.g. after a 401, so the next call fetches a fresh one. */
  void invalidate();
}
