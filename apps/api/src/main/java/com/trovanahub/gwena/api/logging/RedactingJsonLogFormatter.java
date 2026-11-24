package com.trovanahub.gwena.api.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import com.trovanahub.gwena.common.Redactor;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.boot.json.JsonWriter;
import org.springframework.boot.logging.structured.JsonWriterStructuredLogFormatter;

/**
 * JSON log lines with PII/PHI redaction applied to the message, MDC values and stack traces. It is
 * used for every profile (see application.yaml), so no unredacted format exists to fall back to.
 */
public class RedactingJsonLogFormatter extends JsonWriterStructuredLogFormatter<ILoggingEvent> {

  public RedactingJsonLogFormatter() {
    super(
        JsonWriter.<ILoggingEvent>of(
            members -> {
              members.add("@timestamp", e -> Instant.ofEpochMilli(e.getTimeStamp()).toString());
              members.add("level", e -> e.getLevel().toString());
              members.add("logger", ILoggingEvent::getLoggerName);
              members.add("thread", ILoggingEvent::getThreadName);
              members.add("message", e -> Redactor.redactText(e.getFormattedMessage()));
              members.add("mdc", RedactingJsonLogFormatter::mdc).whenNotEmpty();
              members.add("error", RedactingJsonLogFormatter::error).whenNotNull();
            })
            .withNewLineAtEnd());
  }

  private static final Pattern UUID =
      Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");

  private static Map<String, Object> mdc(ILoggingEvent e) {
    Map<String, String> mdc = e.getMDCPropertyMap();
    if (mdc == null || mdc.isEmpty()) {
      return Map.of();
    }
    Map<String, Object> out = new LinkedHashMap<>(Redactor.redactMap(mdc));
    // GWENA's own request id is a random UUID. The digit-run rule would otherwise mask UUIDs that
    // start with 6+ digits and break log correlation. Anything that is not a UUID stays redacted.
    String requestId = mdc.get(RequestLoggingFilter.MDC_KEY);
    if (requestId != null && UUID.matcher(requestId).matches()) {
      out.put(RequestLoggingFilter.MDC_KEY, requestId);
    }
    return out;
  }

  private static String error(ILoggingEvent e) {
    IThrowableProxy proxy = e.getThrowableProxy();
    return proxy == null ? null : Redactor.redactText(ThrowableProxyUtil.asString(proxy));
  }
}
