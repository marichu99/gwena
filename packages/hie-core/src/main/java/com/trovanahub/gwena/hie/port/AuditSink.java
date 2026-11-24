package com.trovanahub.gwena.hie.port;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/** Receives an audit record for every HIE interaction. */
public interface AuditSink {

  enum Outcome { SUCCESS, FAILURE }

  /**
   * IHE ATNA-style who/what/when/outcome record of one HIE interaction.
   *
   * @param actorUserId null for system jobs (polling, sync)
   * @param action e.g. {@code cr.search}, {@code eligibility.check}, {@code claim.submit}
   * @param detail must already be redacted; never PHI
   */
  record HieAuditEvent(
      Instant occurredAt,
      String tenantId,
      String actorUserId,
      String action,
      Outcome outcome,
      String correlationId,
      String idempotencyKey,
      Integer httpStatus,
      Duration duration,
      Map<String, Object> detail) {}

  void record(HieAuditEvent event);
}
