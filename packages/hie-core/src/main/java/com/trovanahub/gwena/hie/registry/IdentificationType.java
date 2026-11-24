package com.trovanahub.gwena.hie.registry;

import java.util.Arrays;
import java.util.Optional;

/**
 * The {@code identification_type} values accepted by {@code GET /patients} and {@code GET
 * /patients/eligibility} (docs/dha/afyalink-public-api.md §3). DHA prefers {@link #CLIENT_REGISTRY_ID};
 * the others are fallbacks.
 */
public enum IdentificationType {
  NATIONAL_ID("National ID"),
  CLIENT_REGISTRY_ID("ClientRegistry ID"),
  BIRTH_NOTIFICATION("Birth Notification"),
  BIRTH_CERTIFICATE("Birth Certificate"),
  ALIEN_ID("Alien ID"),
  REFUGEE_ID("Refugee ID"),
  MANDATE_NUMBER("Mandate Number");

  private final String wireValue;

  IdentificationType(String wireValue) {
    this.wireValue = wireValue;
  }

  /** The exact text AfyaLink expects. */
  public String wireValue() {
    return wireValue;
  }

  public static Optional<IdentificationType> fromWire(String value) {
    return Arrays.stream(values()).filter(t -> t.wireValue.equals(value)).findFirst();
  }

  /**
   * Checks an identification number before it is sent. The message never includes the value.
   *
   * <p>TODO(DHA-SPEC): per-type formats are not published; only presence and length are checked.
   */
  public static String requireNumber(String number) {
    if (number == null) throw new IllegalArgumentException("identification number is required");
    String trimmed = number.strip();
    if (trimmed.isEmpty() || trimmed.length() > 64) {
      throw new IllegalArgumentException("identification number must be 1 to 64 characters");
    }
    if (trimmed.chars().anyMatch(Character::isISOControl)) {
      throw new IllegalArgumentException("identification number contains control characters");
    }
    return trimmed;
  }
}
