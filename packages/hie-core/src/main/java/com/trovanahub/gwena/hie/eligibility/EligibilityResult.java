package com.trovanahub.gwena.hie.eligibility;

import java.util.List;
import java.util.Locale;

/**
 * The response of {@code GET /patients/eligibility} (docs/dha/afyalink-public-api.md §4), as sent.
 *
 * <p>GWENA does not yet decide "eligible" itself. TODO(DHA-SPEC): the values of {@code statusCode},
 * {@code statusDesc} and {@code coverage.status} are not published (OQ-ELG-01); interpret them once
 * the sandbox shows real values. {@code principalContributor} describes another person and is not
 * read until a feature needs it.
 *
 * @param requestIdType an integer in the response, unlike the string request type (OQ-ELG-07)
 * @param isAlive when false, DHA requires every transaction for the patient to be blocked
 * @param whitelistedForOtp OTP may be used when biometrics can't be
 * @param facilityBiometricsEnforced when true, OTP is only for whitelisted patients
 */
public record EligibilityResult(
    String requestIdNumber,
    Integer requestIdType,
    String memberCrNumber,
    String fullName,
    String gender,
    Integer age,
    String dateOfBirth,
    String statusCode,
    String statusDesc,
    Boolean isAlive,
    Boolean whitelistedForOtp,
    Boolean facilityBiometricsEnforced,
    List<SchemeEligibility> schemes) {

  public EligibilityResult {
    schemes = schemes == null ? List.of() : List.copyOf(schemes);
  }

  /** DHA: when {@code isAlive} is false, integrators must block all transactions. */
  public boolean mustBlockTransactions() {
    return Boolean.FALSE.equals(isAlive);
  }

  /** Holds PHI, so it never prints its values. */
  @Override
  public String toString() {
    return "EligibilityResult[hidden]";
  }

  public record SchemeEligibility(
      Integer schemeId, String schemeName, String memberType, Policy policy, Coverage coverage) {

    /** POMSF has suffixed variants such as {@code POMSF-047}; DHA says to match it as a prefix. */
    public boolean isPomsf() {
      return schemeName != null && schemeName.strip().toUpperCase(Locale.ROOT).startsWith("POMSF");
    }

    @Override
    public String toString() {
      return "SchemeEligibility[" + schemeName + "]";
    }
  }

  public record Policy(String number, String startDate, String endDate) {
    @Override
    public String toString() {
      return "Policy[hidden]";
    }
  }

  /**
   * @param reason why the patient is not covered, as AfyaLink words it
   * @param possibleSolution AfyaLink's suggested fix, to show staff (OQ-ELG-04)
   */
  public record Coverage(
      String status, String startDate, String endDate, String reason, String message, String possibleSolution) {}
}
