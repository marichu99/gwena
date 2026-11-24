package com.trovanahub.gwena.hie.afyalink;

import com.trovanahub.gwena.hie.HieErrorKind;
import com.trovanahub.gwena.hie.HieException;
import com.trovanahub.gwena.hie.Retry;
import com.trovanahub.gwena.hie.port.AuditSink;
import com.trovanahub.gwena.hie.port.AuditSink.HieAuditEvent;
import com.trovanahub.gwena.hie.port.AuditSink.Outcome;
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
import java.util.Objects;
import java.util.StringJoiner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Makes AfyaLink API calls: bearer token, facility headers, retries for safe errors, one token refresh
 * on a 401, error mapping and an audit record per call. Query strings and bodies may carry PHI, so
 * they are never logged or audited; only the action, path, status and timing are.
 */
public final class AfyaLinkHttp {

  private static final Logger log = LoggerFactory.getLogger(AfyaLinkHttp.class);

  private final AfyaLinkConfig config;
  private final HttpTransport transport;
  private final TokenProvider tokens;
  private final JsonCodec json;
  private final AuditSink audit;
  private final Retry retry;
  private final Clock clock;

  public AfyaLinkHttp(
      AfyaLinkConfig config,
      HttpTransport transport,
      TokenProvider tokens,
      JsonCodec json,
      AuditSink audit,
      Retry retry,
      Clock clock) {
    this.config = config;
    this.transport = transport;
    this.tokens = tokens;
    this.json = json;
    this.audit = audit;
    this.retry = retry;
    this.clock = clock;
  }

  /**
   * A GET, safe to retry. Returns the parsed body, or null for an empty one.
   *
   * @param action audit name such as {@code cr.search}
   * @param path API path such as {@code /patients}
   * @param query parameters, sent in the given order
   */
  public Object get(String action, String path, Map<String, String> query, Facility facility, CallContext ctx) {
    Objects.requireNonNull(facility, "facility");
    Objects.requireNonNull(ctx, "ctx");
    String url = config.url(path) + queryString(query);
    Instant started = clock.instant();
    Integer status = null;
    Outcome outcome = Outcome.FAILURE;
    try {
      Response r = retry.call(attempt -> send(Method.GET, url, facility, ctx, action));
      status = r.status();
      Object body = r.body() == null || r.body().length == 0 ? null : json.parse(r.body());
      outcome = Outcome.SUCCESS;
      return body;
    } catch (HieException e) {
      status = e.httpStatus().orElse(null);
      throw e;
    } finally {
      Duration took = Duration.between(started, clock.instant());
      audit.record(new HieAuditEvent(
          started, ctx.tenantId(), ctx.actorUserId(), action, outcome, ctx.correlationId(), null, status, took,
          Map.of("path", path)));
      log.debug("AfyaLink {} {} -> {} in {}ms", action, path, status, took.toMillis());
    }
  }

  private Response send(Method method, String url, Facility facility, CallContext ctx, String action) {
    Response r = transport.send(request(method, url, facility));
    if (r.status() == 401) {
      // The cached token may have been revoked or expired early: refresh once, then give up.
      tokens.invalidate();
      r = transport.send(request(method, url, facility));
    }
    HieErrorKind kind = HieErrorKind.fromHttpStatus(r.status());
    if (kind != null) {
      throw new HieException(
          kind, "AfyaLink " + action + " failed with HTTP " + r.status(), r.status(), ctx.correlationId(),
          retryAfter(r), null);
    }
    return r;
  }

  private Request request(Method method, String url, Facility facility) {
    Map<String, String> headers = new LinkedHashMap<>();
    headers.put("Authorization", "Bearer " + tokens.accessToken());
    headers.put("Accept", "application/json");
    headers.put(Facility.ID_HEADER, facility.id());
    headers.put(Facility.ID_TYPE_HEADER, facility.idType());
    return new Request(method, url, headers, null, config.timeout());
  }

  static String queryString(Map<String, String> query) {
    if (query == null || query.isEmpty()) return "";
    StringJoiner j = new StringJoiner("&", "?", "");
    query.forEach((k, v) -> {
      if (v != null) j.add(encode(k) + "=" + encode(v));
    });
    return j.length() == 1 ? "" : j.toString();
  }

  /** Percent-encoding with %20 for spaces: values such as {@code National ID} contain them. */
  private static String encode(String s) {
    return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
  }

  static Duration retryAfter(Response r) {
    for (Map.Entry<String, String> h : r.headers().entrySet()) {
      if ("retry-after".equalsIgnoreCase(h.getKey())) {
        try {
          long seconds = Long.parseLong(h.getValue().trim());
          return seconds >= 0 ? Duration.ofSeconds(seconds) : null;
        } catch (NumberFormatException e) {
          return null; // HTTP-date form: fall back to backoff
        }
      }
    }
    return null;
  }
}
