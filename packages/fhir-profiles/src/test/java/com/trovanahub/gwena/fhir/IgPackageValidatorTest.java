package com.trovanahub.gwena.fhir;

import static com.trovanahub.gwena.fhir.FhirValidator.Severity.ERROR;
import static com.trovanahub.gwena.fhir.FhirValidator.Severity.FATAL;
import static com.trovanahub.gwena.fhir.FhirValidator.Severity.WARNING;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.hl7.fhir.utilities.npm.NpmPackage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** All patient data here is synthetic. */
class IgPackageValidatorTest {

  private static IgPackageValidator validator;

  @BeforeAll
  static void load() {
    validator = IgPackageValidator.loadBundled();
  }

  private static String patient(String identifiers, String birthDate) {
    return """
        {
          "resourceType": "Patient",
          "id": "CR1735689600000-1",
          "meta": { "profile": ["https://fhir.dha.go.ke/core/StructureDefinition/kenya-core-patient"] },
          "identifier": [%s],
          "name": [{ "family": "Testfamily", "given": ["Testgiven"] }],
          "gender": "female"%s
        }
        """
        .formatted(identifiers, birthDate == null ? "" : ",\n  \"birthDate\": \"" + birthDate + "\"");
  }

  private static final String NATIONAL_ID =
      "{ \"use\": \"official\", \"system\": \"https://fhir.sha.go.ke/fhir/identifier/nationalid\", \"value\": \"%s\" }";

  private static List<FhirValidator.Issue> errors(FhirValidator.Result r) {
    return r.issues().stream().filter(i -> i.severity() == ERROR || i.severity() == FATAL).toList();
  }

  @Test
  void acceptsAConformantPatient() {
    var result = validator.validate(patient(NATIONAL_ID.formatted("12345678"), "1990-01-01"), IgPackages.KenyaCore.PATIENT);
    assertThat(errors(result)).isEmpty();
    assertThat(result.valid()).isTrue();
  }

  @Test
  void rejectsAPatientWithoutBirthDate() {
    var result = validator.validate(patient(NATIONAL_ID.formatted("12345678"), null), IgPackages.KenyaCore.PATIENT);
    assertThat(result.valid()).isFalse();
    assertThat(errors(result)).anySatisfy(i -> assertThat(i.diagnostics()).contains("birthDate"));
  }

  @Test
  void rejectsAPatientWithoutAnyRecognisedIdentifier() {
    String other = "{ \"system\": \"https://example.org/mrn\", \"value\": \"A1\" }";
    var result = validator.validate(patient(other, "1990-01-01"), IgPackages.KenyaCore.PATIENT);
    assertThat(result.valid()).isFalse();
    assertThat(errors(result)).anySatisfy(i -> assertThat(i.diagnostics()).contains("sha-patient-min-identifier"));
  }

  @Test
  void rejectsABirthDateInTheFuture() {
    var result = validator.validate(patient(NATIONAL_ID.formatted("12345678"), "2999-01-01"), IgPackages.KenyaCore.PATIENT);
    assertThat(errors(result)).anySatisfy(i -> assertThat(i.diagnostics()).contains("valid-birth-date"));
  }

  @Test
  void wrongNationalIdFormatIsOnlyAWarningInThisIgVersion() {
    var result = validator.validate(patient(NATIONAL_ID.formatted("1234567"), "1990-01-01"), IgPackages.KenyaCore.PATIENT);
    assertThat(result.valid()).isTrue();
    assertThat(result.issues()).anySatisfy(i -> {
      assertThat(i.severity()).isEqualTo(WARNING);
      assertThat(i.diagnostics()).contains("national-id-format");
    });
  }

  @Test
  void rejectsAnUnknownProfile() {
    var result =
        validator.validate(patient(NATIONAL_ID.formatted("12345678"), "1990-01-01"), "https://fhir.dha.go.ke/core/StructureDefinition/does-not-exist");
    assertThat(result.valid()).isFalse();
  }

  @Test
  void rejectsMalformedJson() {
    assertThat(validator.validate("{ not json", IgPackages.KenyaCore.PATIENT).valid()).isFalse();
  }

  /**
   * Regression check on the bundled package: DHA's own examples must keep validating. Measure is
   * excluded because its criteria need CQL libraries the IG does not ship; GWENA does not use Measure.
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("igExamples")
  void igOwnExamplesValidate(String file, String json) {
    assertThat(errors(validator.validate(json, null))).as(file).isEmpty();
  }

  static Stream<Object[]> igExamples() throws Exception {
    try (InputStream in =
        IgPackageValidatorTest.class.getClassLoader().getResourceAsStream(IgPackages.KENYA_CORE.classpathResource())) {
      var folder = NpmPackage.fromPackage(in).getFolders().get("example");
      List<Object[]> out = new ArrayList<>();
      for (String file : folder.listFiles()) {
        if (file.endsWith(".json") && !file.startsWith(".") && !file.startsWith("Measure-")) {
          out.add(new Object[] {file, new String(folder.fetchFile(file), StandardCharsets.UTF_8)});
        }
      }
      assertThat(out).hasSize(25);
      return out.stream();
    }
  }
}
