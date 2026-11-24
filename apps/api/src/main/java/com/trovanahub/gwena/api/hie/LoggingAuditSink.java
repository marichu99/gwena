package com.trovanahub.gwena.api.hie;

import com.trovanahub.gwena.hie.port.AuditSink;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Writes HIE audit events to the redacted JSON log.
 *
 * <p>TODO(phase-1): persist to the append-only {@code audit_event} table with the hash chain (SEC-06).
 * The log is an interim record, not the audit trail.
 */
public final class LoggingAuditSink implements AuditSink {

  private static final Logger log = LoggerFactory.getLogger("gwena.hie.audit");

  @Override
  public void record(HieAuditEvent e) {
    log.atInfo()
        .addKeyValue("action", e.action())
        .addKeyValue("outcome", e.outcome())
        .addKeyValue("httpStatus", e.httpStatus())
        .addKeyValue("durationMs", e.duration() == null ? null : e.duration().toMillis())
        .addKeyValue("tenantId", e.tenantId())
        .addKeyValue("actorUserId", e.actorUserId())
        .addKeyValue("correlationId", e.correlationId())
        .log("hie call");
  }
}
