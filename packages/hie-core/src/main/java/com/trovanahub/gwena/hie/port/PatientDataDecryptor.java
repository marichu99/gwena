package com.trovanahub.gwena.hie.port;

/**
 * Decrypts patient data returned by the Client Registry using keys issued by AfyaLink. Every call
 * must be audited by the implementation (who, which patient, why).
 *
 * <p>TODO(DHA-SPEC): algorithm, key format, key delivery and rotation (OQ-CR-03..05).
 */
public interface PatientDataDecryptor {

  enum Purpose { REGISTRATION, ELIGIBILITY, VISIT, CLAIM, UPDATE }

  /**
   * @param correlationId id of the HIE call that returned the ciphertext
   */
  record Context(String tenantId, String actorUserId, Purpose purpose, String correlationId) {}

  String decrypt(String ciphertext, Context context);
}
