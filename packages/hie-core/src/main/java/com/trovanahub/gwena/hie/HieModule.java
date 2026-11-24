package com.trovanahub.gwena.hie;

import java.util.List;

/**
 * Integration modules hie-core will expose, one per DHA checklist area. Each is implemented only once
 * its AfyaLink spec is in docs/dha/ (see docs/open-questions.md).
 */
public enum HieModule {
  AUTH(1, List.of("GEN-01", "GEN-02")),
  CLIENT_REGISTRY(1, List.of("CR-01", "CR-02", "CR-03", "CR-04", "CR-05", "CR-06", "CR-07")),
  ELIGIBILITY(1, List.of("ELG-01", "ELG-02", "ELG-03")),
  FACILITY_REGISTRY(1, List.of("FR-01", "FR-02")),
  PRACTITIONER_REGISTRY(1, List.of("HWR-01", "HWR-02")),
  TERMINOLOGY(3, List.of("CLM-01", "CLM-04")),
  PREAUTHORIZATION(3, List.of("CLM-02", "CLM-03")),
  CLAIMS(3, List.of("CLM-05", "CLM-06", "CLM-07", "CLM-08", "CLM-09"));

  private final int phase;
  private final List<String> traceability;

  HieModule(int phase, List<String> traceability) {
    this.phase = phase;
    this.traceability = traceability;
  }

  public int phase() {
    return phase;
  }

  public List<String> traceability() {
    return traceability;
  }
}
