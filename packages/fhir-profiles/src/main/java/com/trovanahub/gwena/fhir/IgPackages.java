package com.trovanahub.gwena.fhir;

import java.util.List;

/**
 * Kenya FHIR Implementation Guides GWENA validates against.
 *
 * <p>Packages are built by {@code tools/ig-build/build-igs.sh} from pinned commits of the public FSH
 * sources and bundled on the classpath under {@code ig-packages/}. They are <b>not official DHA
 * releases</b>: no published package.tgz was available on 2026-11-24. Replace them with DHA-issued
 * packages as soon as those exist, and confirm which versions the certification lab uses (OQ-FHIR-01,
 * OQ-FHIR-03).
 */
public final class IgPackages {

  public enum Key { KENYA_CORE, KENYA_ECLAIMS, KENYA_EPRESCRIPTION, KENYA_PATIENT_SUMMARY }

  /**
   * @param classpathResource tgz location on the classpath, or null if not bundled yet
   * @param source where the package was built from (repo@commit)
   * @param official true only for a package published by DHA/SHA
   */
  public record IgPackageRef(
      Key key,
      String title,
      String packageId,
      String version,
      String canonical,
      String classpathResource,
      String source,
      boolean official) {

    public boolean available() {
      return classpathResource != null;
    }
  }

  public static final IgPackageRef KENYA_CORE =
      new IgPackageRef(
          Key.KENYA_CORE,
          "Kenya Core FHIR IG",
          "ke.fhir.core",
          "1.0.0",
          "https://fhir.dha.go.ke/core",
          "ig-packages/ke.fhir.core-1.0.0.tgz",
          "https://github.com/IntelliSOFT-Consulting/Kenya-core-FHIR-IG@8682a6a",
          false);

  /** TODO(DHA-SPEC): draft 0.1.0 upstream; not bundled until Phase 3 needs it (OQ-FHIR-01). */
  public static final IgPackageRef KENYA_ECLAIMS =
      new IgPackageRef(Key.KENYA_ECLAIMS, "Kenya eClaims IG", "ke.fhir.eclaims", null, "https://fhir.dha.go.ke/eclaims", null, null, false);

  public static final IgPackageRef KENYA_EPRESCRIPTION =
      new IgPackageRef(Key.KENYA_EPRESCRIPTION, "Kenya ePrescription IG", null, null, null, null, null, false);

  public static final IgPackageRef KENYA_PATIENT_SUMMARY =
      new IgPackageRef(Key.KENYA_PATIENT_SUMMARY, "Kenya Patient Summary IG", null, null, null, null, null, false);

  public static final List<IgPackageRef> ALL =
      List.of(KENYA_CORE, KENYA_ECLAIMS, KENYA_EPRESCRIPTION, KENYA_PATIENT_SUMMARY);

  /** Profile canonical URLs in Kenya Core. */
  public static final class KenyaCore {
    private static final String SD = "https://fhir.dha.go.ke/core/StructureDefinition/";
    public static final String PATIENT = SD + "kenya-core-patient";
    public static final String ORGANIZATION = SD + "kenya-core-organization";
    public static final String PRACTITIONER = SD + "practitioner-sha-ke";
    public static final String ENCOUNTER = SD + "kenya-core-encounter";
    public static final String CONDITION = SD + "kenya-core-condition";

    private KenyaCore() {}
  }

  private IgPackages() {}
}
