package com.trovanahub.gwena.hie.afyalink;

import com.trovanahub.gwena.hie.HieErrorKind;
import com.trovanahub.gwena.hie.HieException;
import com.trovanahub.gwena.hie.Retry;
import com.trovanahub.gwena.hie.port.ClientCredentialsSource;
import com.trovanahub.gwena.hie.port.ClientCredentialsSource.ClientCredentials;
import com.trovanahub.gwena.hie.port.HttpTransport;
import com.trovanahub.gwena.hie.port.HttpTransport.Method;
import com.trovanahub.gwena.hie.port.HttpTransport.Request;
import com.trovanahub.gwena.hie.port.HttpTransport.Response;
import com.trovanahub.gwena.hie.port.JsonCodec;
import com.trovanahub.gwena.hie.port.TokenProvider;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Access tokens from {@code POST /tenants/token} with {@code client_id} and {@code client_secret}
 * (docs/dha/afyalink-public-api.md §1). One token is cached per instance until shortly before it
 * expires, or until {@link #invalidate()} after a 401.
 *
 * <p>TODO(DHA-SPEC): grant type, refresh and revocation are not documented (OQ-AUTH-01, OQ-AUTH-03,
 * OQ-AUTH-05).
 */
public final class AfyaLinkTokenProvider implements TokenProvider {

  static final String PATH = "/tenants/token";
  private static final Logger log = LoggerFactory.getLogger(AfyaLinkTokenProvider.class);

  private final AfyaLinkConfig config;
  private final HttpTransport transport;
  private final JsonCodec json;
  private final ClientCredentialsSource credentials;
  private final Retry retry;
  private final Clock clock;

  private String token;
  private Instant renewAt = Instant.MIN;

  public AfyaLinkTokenProvider(
      AfyaLinkConfig config,
      HttpTransport transport,
      JsonCodec json,
      ClientCredentialsSource credentials,
      Retry retry,
      Clock clock) {
    this.config = config;
    this.transport = transport;
    this.json = json;
    this.credentials = credentials;
    this.retry = retry;
    this.clock = clock;
  }

  @Override
  public synchronized String accessToken() {
    if (token != null && clock.instant().isBefore(renewAt)) return token;
    Instant requestedAt = clock.instant();
    Map<String, Object> body = JsonFields.object(json.parse(retry.call(attempt -> fetch())), "token");
    String accessToken = JsonFields.string(body, "access_token");
    if (accessToken == null || accessToken.isBlank()) {
      throw new HieException(HieErrorKind.AUTH, "AfyaLink token response had no access_token");
    }
    Integer expiresIn = JsonFields.integer(body, "expires_in");
    Duration lifetime =
        expiresIn != null && expiresIn > 0 ? Duration.ofSeconds(expiresIn) : config.fallbackTokenLifetime();
    Duration skew = config.tokenRefreshSkew();
    if (skew.compareTo(lifetime.dividedBy(2)) > 0) skew = lifetime.dividedBy(2);
    token = accessToken;
    renewAt = requestedAt.plus(lifetime).minus(skew);
    log.debug("AfyaLink token obtained, valid for {}s", lifetime.toSeconds());
    return token;
  }

  @Override
  public synchronized void invalidate() {
    token = null;
    renewAt = Instant.MIN;
  }

  private byte[] fetch() {
    ClientCredentials c = credentials.credentials();
    Map<String, String> headers = new LinkedHashMap<>();
    headers.put("Accept", "application/json");
    byte[] body;
    if (config.tokenEncoding() == AfyaLinkConfig.TokenEncoding.JSON) {
      headers.put("Content-Type", "application/json");
      body = json.write(Map.of("client_id", c.clientId(), "client_secret", c.clientSecret()));
    } else {
      headers.put("Content-Type", "application/x-www-form-urlencoded");
      body = ("client_id=" + form(c.clientId()) + "&client_secret=" + form(c.clientSecret()))
          .getBytes(StandardCharsets.UTF_8);
    }
    Response r = transport.send(new Request(Method.POST, config.url(PATH), headers, body, config.timeout()));
    HieErrorKind kind = HieErrorKind.fromHttpStatus(r.status());
    if (kind != null) {
      // A 4xx from the token endpoint means the credentials were refused (the docs list 400 for this).
      HieErrorKind reported = r.status() >= 400 && r.status() < 500 && kind != HieErrorKind.RATE_LIMITED
          ? HieErrorKind.AUTH
          : kind;
      throw new HieException(
          reported,
          "AfyaLink token request failed with HTTP " + r.status(),
          r.status(),
          null,
          AfyaLinkHttp.retryAfter(r),
          null);
    }
    return r.body();
  }

  private static String form(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }
}
