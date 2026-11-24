package com.trovanahub.gwena.hie.afyalink;

import java.util.Objects;

/**
 * Who a call is made for, for the audit trail. Ids only, never PHI.
 *
 * @param actorUserId null for system jobs
 * @param correlationId the GWENA request id the call belongs to
 */
public record CallContext(String tenantId, String actorUserId, String correlationId) {

  public CallContext {
    Objects.requireNonNull(tenantId, "tenantId");
    Objects.requireNonNull(correlationId, "correlationId");
  }
}
