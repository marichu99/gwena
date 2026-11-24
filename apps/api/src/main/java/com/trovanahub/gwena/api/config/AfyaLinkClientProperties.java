package com.trovanahub.gwena.api.config;

import com.trovanahub.gwena.hie.afyalink.AfyaLinkConfig.TokenEncoding;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * AfyaLink client credentials and tuning, kept apart from {@link AfyaLinkProperties} so the secret is
 * only injected where tokens are fetched.
 *
 * <p>Credentials come from the environment ({@code AFYALINK_CLIENT_ID}, {@code AFYALINK_CLIENT_SECRET}):
 * the local, gitignored {@code .env} in development; an encrypted environment or vault injection in
 * deployments (SEC-02). Blank means not configured: GWENA starts, and AfyaLink calls fail with an
 * AUTH error.
 *
 * @param tokenEncoding FORM as in DHA's cURL example; JSON as in its example body (OQ-AUTH-05)
 * @param fallbackTokenLifetime used when the token response has no positive {@code expires_in}
 */
@ConfigurationProperties("gwena.afyalink.client")
public record AfyaLinkClientProperties(
    String id,
    String secret,
    @DefaultValue("20s") Duration timeout,
    @DefaultValue("FORM") TokenEncoding tokenEncoding,
    @DefaultValue("5m") Duration fallbackTokenLifetime) {

  public boolean hasCredentials() {
    return id != null && !id.isBlank() && secret != null && !secret.isBlank();
  }

  /** Never prints the credentials. */
  @Override
  public String toString() {
    return "AfyaLinkClientProperties[credentials=" + (hasCredentials() ? "set" : "unset") + ", timeout=" + timeout
        + ", tokenEncoding=" + tokenEncoding + "]";
  }
}
