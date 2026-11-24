package com.trovanahub.gwena.fhir;

import java.util.List;

/**
 * Validates a FHIR R4 resource (JSON) against a profile before it is sent to the HIE. Every claim and
 * preauth bundle must pass this before submission (CLM-09).
 */
public interface FhirValidator {

  enum Severity { FATAL, ERROR, WARNING, INFORMATION }

  /** Shaped after OperationOutcome.issue. */
  record Issue(Severity severity, String code, String diagnostics, List<String> expression) {}

  record Result(boolean valid, List<Issue> issues) {}

  /** @param profileUrl canonical profile URL, or null to validate against the resource's meta.profile */
  Result validate(String resourceJson, String profileUrl);
}
