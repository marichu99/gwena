package com.trovanahub.gwena.fhir;

import java.util.List;

/**
 * Placeholder used until the Kenya IG packages are loaded. It fails closed: nothing is considered
 * valid, so nothing unvalidated can reach the HIE by accident.
 *
 * <p>TODO(DHA-SPEC): replace with an IG-backed HAPI FHIR validator (OQ-FHIR-01, OQ-FHIR-02).
 */
public final class NotConfiguredValidator implements FhirValidator {

  @Override
  public Result validate(String resourceJson, String profileUrl) {
    return new Result(
        false,
        List.of(
            new Issue(
                Severity.FATAL,
                "not-supported",
                "FHIR validation is not configured: Kenya IG packages are not loaded.",
                List.of())));
  }
}
