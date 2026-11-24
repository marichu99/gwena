package com.trovanahub.gwena.hie.registry;

import java.util.List;

/**
 * The Client Registry fields GWENA uses from {@code GET /patients}. Other published fields
 * (employment, income, address detail, dependants) are deliberately not read until a feature needs
 * them, so they are never held.
 *
 * <p>Values are kept as AfyaLink sends them. TODO(DHA-SPEC): the formats of {@code gender} and the
 * dates are not published (the docs' example has placeholders) (OQ-CR-01).
 *
 * @param id the Client Registry id, used as {@code patient_id} in later calls
 * @param identificationType as sent; may be outside {@link IdentificationType}
 */
public record RegistryPatient(
    String id,
    String firstName,
    String middleName,
    String lastName,
    String gender,
    String dateOfBirth,
    String deceasedDatetime,
    String phone,
    String identificationNumber,
    String identificationType,
    List<Identification> otherIdentifications) {

  public record Identification(String identificationNumber, String identificationType) {
    @Override
    public String toString() {
      return "Identification[hidden]";
    }
  }

  public RegistryPatient {
    otherIdentifications = otherIdentifications == null ? List.of() : List.copyOf(otherIdentifications);
  }

  /** Holds PHI, so it never prints its values. */
  @Override
  public String toString() {
    return "RegistryPatient[hidden]";
  }
}
