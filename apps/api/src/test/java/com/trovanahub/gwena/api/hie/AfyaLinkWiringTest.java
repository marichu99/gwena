package com.trovanahub.gwena.api.hie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.trovanahub.gwena.api.config.AfyaLinkClientProperties;
import com.trovanahub.gwena.api.config.AfyaLinkProperties;
import com.trovanahub.gwena.hie.HieErrorKind;
import com.trovanahub.gwena.hie.HieException;
import com.trovanahub.gwena.hie.Retry;
import com.trovanahub.gwena.hie.afyalink.AfyaLinkConfig;
import com.trovanahub.gwena.hie.afyalink.AfyaLinkConfig.TokenEncoding;
import com.trovanahub.gwena.hie.afyalink.CallContext;
import com.trovanahub.gwena.hie.afyalink.Facility;
import com.trovanahub.gwena.hie.eligibility.EligibilityClient;
import com.trovanahub.gwena.hie.registry.ClientRegistry;
import com.trovanahub.gwena.hie.registry.IdentificationType;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * The real adapters (JDK HTTP client, Jackson) and hie-core, wired as in the API, against a local
 * server that serves DHA's published examples from tools/mock-afyalink/recordings.
 */
class AfyaLinkWiringTest {

  private static final Path RECORDINGS = Path.of("../../tools/mock-afyalink/recordings");
  private static final CallContext CTX = new CallContext("tenant-1", "user-1", "req-1");
  private static final Facility FACILITY = Facility.frCode("FID-47-115307-8");

  private final List<String> seen = new CopyOnWriteArrayList<>();
  private HttpServer server;
  private HieConfiguration wiring;
  private ClientRegistry registry;
  private EligibilityClient eligibility;

  @BeforeEach
  void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/api/v1/", this::handle);
    server.start();
    URI base = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/api/v1");
    var client = new AfyaLinkClientProperties("gwena-client", "s3cret", Duration.ofSeconds(5), TokenEncoding.FORM,
        Duration.ofMinutes(5));
    wiring = new HieConfiguration();
    AfyaLinkConfig config = wiring.afyaLinkConfig(new AfyaLinkProperties(base), client);
    var transport = wiring.afyaLinkTransport(config);
    var json = wiring.afyaLinkJson();
    // Same policy as production, without the waiting.
    var retry = new Retry(HieConfiguration.INTERACTIVE, d -> {}, () -> 0.0, (a, e, d) -> {});
    var tokens = wiring.afyaLinkTokens(config, transport, json, wiring.afyaLinkCredentials(client), retry);
    var http = wiring.afyaLinkHttp(config, transport, tokens, json, wiring.hieAuditSink(), retry);
    registry = wiring.clientRegistry(http);
    eligibility = wiring.eligibilityClient(http);
  }

  @AfterEach
  void stop() {
    server.stop(0);
  }

  private void handle(HttpExchange ex) throws IOException {
    String path = ex.getRequestURI().getPath().substring("/api/v1".length());
    String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    seen.add(ex.getRequestMethod() + " " + path + " " + ex.getRequestURI().getRawQuery() + " | "
        + ex.getRequestHeaders().getFirst("Content-Type") + " | " + body + " | "
        + ex.getRequestHeaders().getFirst("Authorization") + " | " + ex.getRequestHeaders().getFirst("X-Facility-Id")
        + " " + ex.getRequestHeaders().getFirst("X-Facility-Id-Type"));
    String file = switch (path) {
      case "/tenants/token" -> "docs-tenants-token.json";
      case "/patients" -> "docs-patients-by-national-id.json";
      case "/patients/eligibility" -> "docs-patients-eligibility.json";
      default -> null;
    };
    byte[] out = file == null ? new byte[0] : recordedBody(file);
    ex.getResponseHeaders().add("Content-Type", "application/json");
    ex.sendResponseHeaders(file == null ? 404 : 200, out.length == 0 ? -1 : out.length);
    if (out.length > 0) ex.getResponseBody().write(out);
    ex.close();
  }

  private static byte[] recordedBody(String file) throws IOException {
    JsonMapper mapper = JsonMapper.builder().build();
    return mapper.writeValueAsBytes(mapper.readTree(Files.readString(RECORDINGS.resolve(file))).get("response").get("body"));
  }

  @Test
  void tokenThenRegistryThenEligibilityAsInDhasScenario() {
    var patient = registry.findPatient(IdentificationType.NATIONAL_ID, "33333333", FACILITY, CTX);
    var cover = eligibility.check(IdentificationType.CLIENT_REGISTRY_ID, patient.orElseThrow().id(), FACILITY, CTX);

    assertThat(cover.schemes()).hasSize(1);
    assertThat(seen).hasSize(3); // one token, reused for both calls
    assertThat(seen.get(0))
        .startsWith("POST /tenants/token null | application/x-www-form-urlencoded | client_id=gwena-client&client_secret=s3cret");
    assertThat(seen.get(1))
        .isEqualTo("GET /patients identification_number=33333333&identification_type=National%20ID | null |  "
            + "| Bearer access_token | FID-47-115307-8 fr-code");
    assertThat(seen.get(2))
        .startsWith("GET /patients/eligibility identification_number=id&identification_type=ClientRegistry%20ID");
  }

  @Test
  void anUnreachableAfyaLinkIsATransportErrorWithoutTheUrl() {
    server.stop(0);
    assertThatThrownBy(() -> registry.findPatient(IdentificationType.NATIONAL_ID, "33333333", FACILITY, CTX))
        .isInstanceOfSatisfying(HieException.class, e -> {
          assertThat(e.kind()).isEqualTo(HieErrorKind.TRANSPORT);
          assertThat(e.getMessage()).doesNotContain("33333333").doesNotContain("127.0.0.1");
        });
  }

  @Test
  void missingCredentialsFailAsAuthWithoutCallingAfyaLink() {
    var none = new AfyaLinkClientProperties(" ", null, Duration.ofSeconds(5), TokenEncoding.FORM, Duration.ofMinutes(5));
    assertThat(none.toString()).contains("credentials=unset");
    assertThatThrownBy(() -> wiring.afyaLinkCredentials(none).credentials())
        .isInstanceOfSatisfying(HieException.class, e -> assertThat(e.kind()).isEqualTo(HieErrorKind.AUTH));
    var set = new AfyaLinkClientProperties("id", "s3cret", Duration.ofSeconds(5), TokenEncoding.FORM, Duration.ofMinutes(5));
    assertThat(set.toString()).doesNotContain("s3cret");
  }

  @Test
  void jsonErrorsDoNotEchoTheInput() {
    assertThatThrownBy(() -> new JacksonJsonCodec().parse("{\"national_id\":\"12345678\"".getBytes(StandardCharsets.UTF_8)))
        .isInstanceOf(HieException.class)
        .hasMessageNotContaining("12345678");
  }
}
