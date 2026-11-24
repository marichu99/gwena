package com.trovanahub.gwena.hie.port;

/**
 * The AfyaLink client credentials issued through the AfyaConnect portal. The host reads them from its
 * vault or encrypted environment, never from code (SEC-02).
 */
public interface ClientCredentialsSource {

  /** Never printed: {@link #toString()} hides both values. */
  record ClientCredentials(String clientId, String clientSecret) {

    public ClientCredentials {
      if (clientId == null || clientId.isBlank() || clientSecret == null || clientSecret.isBlank()) {
        throw new IllegalArgumentException("clientId and clientSecret are required");
      }
    }

    @Override
    public String toString() {
      return "ClientCredentials[hidden]";
    }
  }

  /**
   * @throws com.trovanahub.gwena.hie.HieException of kind AUTH when no credentials are configured
   */
  ClientCredentials credentials();
}
