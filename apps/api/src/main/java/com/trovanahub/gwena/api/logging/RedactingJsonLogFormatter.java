package com.trovanahub.gwena.api.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import com.trovanahub.gwena.common.Redactor;
import java.time.Instant;
import java.util.Map;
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

  private static Map<String, Object> mdc(ILoggingEvent e) {
    Map<String, String> mdc = e.getMDCPropertyMap();
    return mdc == null || mdc.isEmpty() ? Map.of() : Redactor.redactMap(mdc);
  }

  private static String error(ILoggingEvent e) {
    IThrowableProxy proxy = e.getThrowableProxy();
    return proxy == null ? null : Redactor.redactText(ThrowableProxyUtil.asString(proxy));
  }
}
