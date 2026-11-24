package com.trovanahub.gwena.api.logging;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.LoggingEvent;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RedactingJsonLogFormatterTest {

  private final RedactingJsonLogFormatter formatter = new RedactingJsonLogFormatter();

  private LoggingEvent event(String message, Object[] args, Throwable t) {
    return event(message, args, t, Map.of("requestId", "req-12345", "patientPhone", "0712345678"));
  }

  private LoggingEvent event(String message, Object[] args, Throwable t, Map<String, String> mdc) {
    var ctx = new LoggerContext();
    var event = new LoggingEvent("test", ctx.getLogger("gwena.test"), Level.INFO, message, t, args);
    event.setMDCPropertyMap(mdc);
    return event;
  }

  @Test
  void keepsGeneratedUuidRequestIdsWhole() {
    String id = "12345678-1add-4dbd-b2d3-7703f418da96";
    assertThat(formatter.format(event("ok", null, null, Map.of("requestId", id)))).contains("\"requestId\":\"" + id + "\"");
  }

  @Test
  void stillRedactsRequestIdsThatAreNotUuidsAndClientIds() {
    String line =
        formatter.format(event("ok", null, null, Map.of("requestId", "23456781", "clientRequestId", "23456781")));
    assertThat(line).doesNotContain("23456781").contains("\"requestId\":\"[ID]\"", "\"clientRequestId\":\"[ID]\"");
  }

  @Test
  void redactsMessageArgumentsMdcAndStackTraces() {
    String line =
        formatter.format(
            event("lookup {} for {}", new Object[] {"12345678", "a@b.co"}, new IllegalStateException("tel 0712345678")));

    assertThat(line)
        .doesNotContain("12345678", "0712345678", "a@b.co")
        .contains("\"message\":\"lookup [ID] for [EMAIL]\"")
        .contains("\"requestId\":\"req-12345\"")
        .contains("\"patientPhone\":\"[REDACTED]\"")
        .contains("IllegalStateException: tel [PHONE]");
  }

  @Test
  void writesOneLinePerEvent() {
    assertThat(formatter.format(event("ok", null, null))).endsWith("}\n").containsOnlyOnce("\n");
  }

  @Test
  void omitsErrorWhenThereIsNone() {
    assertThat(formatter.format(event("ok", null, null))).doesNotContain("\"error\"");
  }
}
