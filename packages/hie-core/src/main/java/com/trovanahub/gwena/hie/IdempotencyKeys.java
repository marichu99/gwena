package com.trovanahub.gwena.hie;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Deterministic idempotency keys for outbound HIE operations. Same tenant + operation + business key
 * gives the same key, so a retried or re-queued submission (after a crash or offline period) is
 * never sent as a second claim.
 *
 * <p>Business key examples: claim id + revision, preauth request id, visit id. Use internal ids only,
 * never PHI.
 *
 * <p>TODO(DHA-SPEC): whether AfyaLink accepts a client idempotency header or a FHIR
 * Bundle.identifier for de-duplication (OQ-GEN-05). Locally the key de-duplicates the outbox
 * regardless.
 */
public final class IdempotencyKeys {

  private IdempotencyKeys() {}

  public static String of(String tenantId, String operation, String businessKey) {
    if (isBlank(tenantId) || isBlank(operation) || isBlank(businessKey)) {
      throw new IllegalArgumentException("tenantId, operation and businessKey are required");
    }
    try {
      MessageDigest sha = MessageDigest.getInstance("SHA-256");
      String joined = tenantId + '\0' + operation + '\0' + businessKey;
      return HexFormat.of().formatHex(sha.digest(joined.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 unavailable", e);
    }
  }

  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
