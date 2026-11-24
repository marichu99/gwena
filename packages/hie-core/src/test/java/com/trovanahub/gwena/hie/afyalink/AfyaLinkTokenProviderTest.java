package com.trovanahub.gwena.hie.afyalink;

import static com.trovanahub.gwena.hie.testing.Fixtures.BASE;
import static com.trovanahub.gwena.hie.testing.Fixtures.JSON;
import static com.trovanahub.gwena.hie.testing.Fixtures.ok;
import static com.trovanahub.gwena.hie.testing.Fixtures.recordedBody;
import static com.trovanahub.gwena.hie.testing.Fixtures.retry;
import static com.trovanahub.gwena.hie.testing.Fixtures.status;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.trovanahub.gwena.hie.HieErrorKind;
import com.trovanahub.gwena.hie.HieException;
import com.trovanahub.gwena.hie.port.ClientCredentialsSource.ClientCredentials;
import com.trovanahub.gwena.hie.port.HttpTransport.Method;
import com.trovanahub.gwena.hie.testing.Fixtures.FakeTransport;
import com.trovanahub.gwena.hie.testing.Fixtures.MutableClock;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class AfyaLinkTokenProviderTest {

  private final MutableClock clock = new MutableClock();

  private AfyaLinkTokenProvider provider(FakeTransport transport, AfyaLinkConfig config) {
    return new AfyaLinkTokenProvider(
        config, transport, JSON, () -> new ClientCredentials("gwena-client", "s&cret"), retry(), clock);
  }

  private AfyaLinkTokenProvider provider(FakeTransport transport) {
    return provider(transport, AfyaLinkConfig.defaults(BASE));
  }

  @Test
  void postsFormEncodedCredentialsToTheDocumentedPath() {
    FakeTransport t = FakeTransport.queue(ok(recordedBody("docs-tenants-token.json")));
    assertThat(provider(t).accessToken()).isEqualTo("access_token");
    var r = t.requests.get(0);
    assertThat(r.method()).isEqualTo(Method.POST);
    assertThat(r.url()).isEqualTo("https://afyalink.test/uat-middleware/api/v1/tenants/token");
    assertThat(r.headers()).containsEntry("Content-Type", "application/x-www-form-urlencoded");
    assertThat(new String(r.body(), StandardCharsets.UTF_8)).isEqualTo("client_id=gwena-client&client_secret=s%26cret");
  }

  @Test
  void canSendJsonInsteadWhileTheEncodingIsUnconfirmed() {
    FakeTransport t = FakeTransport.queue(ok(recordedBody("docs-tenants-token.json")));
    AfyaLinkConfig json = new AfyaLinkConfig(
        BASE, Duration.ofSeconds(5), AfyaLinkConfig.TokenEncoding.JSON, Duration.ofMinutes(5), Duration.ofSeconds(30));
    provider(t, json).accessToken();
    assertThat(t.requests.get(0).headers()).containsEntry("Content-Type", "application/json");
    assertThat(new String(t.requests.get(0).body(), StandardCharsets.UTF_8))
        .contains("\"client_id\":\"gwena-client\"")
        .contains("\"client_secret\":\"s&cret\"");
  }

  @Test
  void documentedExpiresInOfZeroFallsBackToTheConfiguredLifetime() {
    FakeTransport t = FakeTransport.queue(
        ok(recordedBody("docs-tenants-token.json")), ok(recordedBody("docs-tenants-token.json")));
    AfyaLinkTokenProvider p = provider(t);
    p.accessToken();
    clock.advance(Duration.ofMinutes(4));
    p.accessToken();
    assertThat(t.requests).hasSize(1);
    clock.advance(Duration.ofSeconds(31)); // 5 min lifetime minus 30 s skew has passed
    p.accessToken();
    assertThat(t.requests).hasSize(2);
  }

  @Test
  void usesExpiresInWhenPositive() {
    FakeTransport t = FakeTransport.queue(
        ok("{\"access_token\":\"a\",\"expires_in\":120}"), ok("{\"access_token\":\"b\",\"expires_in\":120}"));
    AfyaLinkTokenProvider p = provider(t);
    assertThat(p.accessToken()).isEqualTo("a");
    clock.advance(Duration.ofSeconds(89));
    assertThat(p.accessToken()).isEqualTo("a");
    clock.advance(Duration.ofSeconds(2));
    assertThat(p.accessToken()).isEqualTo("b");
  }

  @Test
  void invalidateForcesANewToken() {
    FakeTransport t = FakeTransport.queue(ok("{\"access_token\":\"a\"}"), ok("{\"access_token\":\"b\"}"));
    AfyaLinkTokenProvider p = provider(t);
    p.accessToken();
    p.invalidate();
    assertThat(p.accessToken()).isEqualTo("b");
  }

  @Test
  void refusedCredentialsAreAnAuthErrorThatIsNotRetriedAndHidesTheSecret() {
    FakeTransport t = FakeTransport.queue(status(400), status(400));
    assertThatThrownBy(() -> provider(t).accessToken())
        .isInstanceOfSatisfying(HieException.class, e -> {
          assertThat(e.kind()).isEqualTo(HieErrorKind.AUTH);
          assertThat(e.getMessage()).doesNotContain("s&cret").doesNotContain("gwena-client");
        });
    assertThat(t.requests).hasSize(1);
  }

  @Test
  void retriesWhenAfyaLinkIsUnavailable() {
    FakeTransport t = FakeTransport.queue(status(503), ok("{\"access_token\":\"a\"}"));
    assertThat(provider(t).accessToken()).isEqualTo("a");
    assertThat(t.requests).hasSize(2);
  }

  @Test
  void aResponseWithoutATokenIsAnAuthError() {
    FakeTransport t = FakeTransport.queue(ok("{\"token_type\":\"Bearer\"}"));
    assertThatThrownBy(() -> provider(t).accessToken())
        .isInstanceOfSatisfying(HieException.class, e -> assertThat(e.kind()).isEqualTo(HieErrorKind.AUTH));
  }

  @Test
  void credentialsNeverPrint() {
    assertThat(new ClientCredentials("id", "secret").toString()).doesNotContain("secret").doesNotContain("id,");
  }
}
