package com.trovanahub.gwena.hie.testing;

import com.trovanahub.gwena.hie.HieErrorKind;
import com.trovanahub.gwena.hie.HieException;
import com.trovanahub.gwena.hie.Retry;
import com.trovanahub.gwena.hie.RetryPolicy;
import com.trovanahub.gwena.hie.afyalink.AfyaLinkConfig;
import com.trovanahub.gwena.hie.afyalink.AfyaLinkHttp;
import com.trovanahub.gwena.hie.afyalink.AfyaLinkTokenProvider;
import com.trovanahub.gwena.hie.afyalink.CallContext;
import com.trovanahub.gwena.hie.afyalink.Facility;
import com.trovanahub.gwena.hie.port.AuditSink;
import com.trovanahub.gwena.hie.port.ClientCredentialsSource.ClientCredentials;
import com.trovanahub.gwena.hie.port.HttpTransport;
import com.trovanahub.gwena.hie.port.JsonCodec;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Shared test doubles. DHA's published examples are read from the mock server's recordings. */
public final class Fixtures {

  public static final JsonMapper MAPPER = JsonMapper.builder().build();
  public static final URI BASE = URI.create("https://afyalink.test/uat-middleware/api/v1");
  public static final Facility FACILITY = Facility.frCode("FID-47-115307-8");
  public static final CallContext CTX = new CallContext("tenant-1", "user-1", "req-1");
  private static final Path RECORDINGS = Path.of("../../tools/mock-afyalink/recordings");

  private Fixtures() {}

  public static final JsonCodec JSON = new JsonCodec() {
    @Override
    public Object parse(byte[] json) {
      try {
        return MAPPER.readValue(json, Object.class);
      } catch (RuntimeException e) {
        throw new HieException(HieErrorKind.UNKNOWN, "not JSON");
      }
    }

    @Override
    public byte[] write(Map<String, ?> value) {
      return MAPPER.writeValueAsBytes(value);
    }
  };

  /** The response body of a recording in tools/mock-afyalink/recordings. */
  public static byte[] recordedBody(String file) {
    try {
      JsonNode rec = MAPPER.readTree(Files.readString(RECORDINGS.resolve(file)));
      return MAPPER.writeValueAsBytes(rec.get("response").get("body"));
    } catch (java.io.IOException e) {
      throw new IllegalStateException(e);
    }
  }

  public static HttpTransport.Response ok(byte[] body) {
    return new HttpTransport.Response(200, Map.of("content-type", "application/json"), body);
  }

  public static HttpTransport.Response ok(String json) {
    return ok(json.getBytes(StandardCharsets.UTF_8));
  }

  public static HttpTransport.Response status(int status) {
    return new HttpTransport.Response(status, Map.of(), new byte[0]);
  }

  /** Never sleeps, so retries run instantly. */
  public static Retry retry() {
    return new Retry(new RetryPolicy(3, Duration.ofMillis(1), Duration.ofMillis(1)), d -> {}, () -> 0.0, (a, e, d) -> {});
  }

  /** Records requests and answers from a function, or from a queue of responses. */
  public static final class FakeTransport implements HttpTransport {
    public final List<Request> requests = new ArrayList<>();
    private final Function<Request, Response> responder;

    public FakeTransport(Function<Request, Response> responder) {
      this.responder = responder;
    }

    public static FakeTransport queue(Response... responses) {
      Deque<Response> q = new ArrayDeque<>(List.of(responses));
      return new FakeTransport(r -> q.isEmpty() ? status(599) : q.poll());
    }

    @Override
    public Response send(Request request) {
      requests.add(request);
      return responder.apply(request);
    }

    public List<Request> to(String path) {
      return requests.stream().filter(r -> URI.create(r.url()).getPath().endsWith(path)).toList();
    }
  }

  public static final class MutableClock extends Clock {
    private Instant now = Instant.parse("2026-11-24T08:00:00Z");

    public void advance(Duration d) {
      now = now.plus(d);
    }

    @Override
    public Instant instant() {
      return now;
    }

    @Override
    public java.time.ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(java.time.ZoneId zone) {
      return this;
    }
  }

  public static final class RecordingAudit implements AuditSink {
    public final List<HieAuditEvent> events = new ArrayList<>();

    @Override
    public void record(HieAuditEvent event) {
      events.add(event);
    }
  }

  /** A full client stack over a fake transport that serves the token and then {@code api}. */
  public static final class Stack {
    public final FakeTransport transport;
    public final RecordingAudit audit = new RecordingAudit();
    public final MutableClock clock = new MutableClock();
    public final AfyaLinkTokenProvider tokens;
    public final AfyaLinkHttp http;

    public Stack(Function<HttpTransport.Request, HttpTransport.Response> api) {
      byte[] token = recordedBody("docs-tenants-token.json");
      transport = new FakeTransport(r -> r.url().endsWith("/tenants/token") ? ok(token) : api.apply(r));
      AfyaLinkConfig config = AfyaLinkConfig.defaults(BASE);
      tokens = new AfyaLinkTokenProvider(
          config, transport, JSON, () -> new ClientCredentials("client", "secret"), retry(), clock);
      http = new AfyaLinkHttp(config, transport, tokens, JSON, audit, retry(), clock);
    }
  }
}
