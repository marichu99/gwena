package com.trovanahub.gwena.api.hie;

import com.trovanahub.gwena.api.config.AfyaLinkClientProperties;
import com.trovanahub.gwena.api.config.AfyaLinkProperties;
import com.trovanahub.gwena.hie.HieErrorKind;
import com.trovanahub.gwena.hie.HieException;
import com.trovanahub.gwena.hie.Retry;
import com.trovanahub.gwena.hie.RetryPolicy;
import com.trovanahub.gwena.hie.afyalink.AfyaLinkConfig;
import com.trovanahub.gwena.hie.afyalink.AfyaLinkHttp;
import com.trovanahub.gwena.hie.afyalink.AfyaLinkTokenProvider;
import com.trovanahub.gwena.hie.eligibility.EligibilityClient;
import com.trovanahub.gwena.hie.port.AuditSink;
import com.trovanahub.gwena.hie.port.ClientCredentialsSource;
import com.trovanahub.gwena.hie.port.ClientCredentialsSource.ClientCredentials;
import com.trovanahub.gwena.hie.port.HttpTransport;
import com.trovanahub.gwena.hie.port.JsonCodec;
import com.trovanahub.gwena.hie.port.TokenProvider;
import com.trovanahub.gwena.hie.registry.ClientRegistry;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires hie-core into the API process. hie-core runs in-process; there is no service in between. */
@Configuration(proxyBeanMethods = false)
public class HieConfiguration {

  private static final Logger log = LoggerFactory.getLogger(HieConfiguration.class);

  @Bean
  AfyaLinkConfig afyaLinkConfig(AfyaLinkProperties afyaLink, AfyaLinkClientProperties client) {
    return new AfyaLinkConfig(
        afyaLink.baseUrl(), client.timeout(), client.tokenEncoding(), client.fallbackTokenLifetime(),
        Duration.ofSeconds(30));
  }

  @Bean
  HttpTransport afyaLinkTransport(AfyaLinkConfig config) {
    return new JdkHttpTransport(config.timeout());
  }

  @Bean
  JsonCodec afyaLinkJson() {
    return new JacksonJsonCodec();
  }

  @Bean
  AuditSink hieAuditSink() {
    return new LoggingAuditSink();
  }

  /**
   * For interactive calls (search, eligibility), where staff are waiting: 3 attempts, at most 2 s apart.
   * Background work such as claim submission will use {@link RetryPolicy#DEFAULT} through the outbox.
   */
  static final RetryPolicy INTERACTIVE = new RetryPolicy(3, Duration.ofMillis(300), Duration.ofSeconds(2));

  @Bean
  Retry hieRetry() {
    return new Retry(
        INTERACTIVE,
        d -> Thread.sleep(d.toMillis()),
        () -> ThreadLocalRandom.current().nextDouble(),
        (attempt, error, delay) ->
            log.warn("AfyaLink call failed ({}), retry {} in {}ms", error.kind(), attempt, delay.toMillis()));
  }

  @Bean
  ClientCredentialsSource afyaLinkCredentials(AfyaLinkClientProperties client) {
    if (!client.hasCredentials()) {
      log.warn("AfyaLink client credentials are not set; AfyaLink calls will fail until they are");
    }
    return () -> {
      if (!client.hasCredentials()) {
        throw new HieException(HieErrorKind.AUTH, "AfyaLink client credentials are not configured");
      }
      return new ClientCredentials(client.id(), client.secret());
    };
  }

  @Bean
  TokenProvider afyaLinkTokens(
      AfyaLinkConfig config, HttpTransport transport, JsonCodec json, ClientCredentialsSource credentials, Retry retry) {
    return new AfyaLinkTokenProvider(config, transport, json, credentials, retry, Clock.systemUTC());
  }

  @Bean
  AfyaLinkHttp afyaLinkHttp(
      AfyaLinkConfig config, HttpTransport transport, TokenProvider tokens, JsonCodec json, AuditSink audit, Retry retry) {
    return new AfyaLinkHttp(config, transport, tokens, json, audit, retry, Clock.systemUTC());
  }

  @Bean
  ClientRegistry clientRegistry(AfyaLinkHttp http) {
    return new ClientRegistry(http);
  }

  @Bean
  EligibilityClient eligibilityClient(AfyaLinkHttp http) {
    return new EligibilityClient(http);
  }
}
