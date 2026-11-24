package com.trovanahub.gwena.fhir;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.context.support.DefaultProfileValidationSupport;
import ca.uhn.fhir.context.support.IValidationSupport;
import ca.uhn.fhir.validation.ResultSeverityEnum;
import ca.uhn.fhir.validation.SingleValidationMessage;
import ca.uhn.fhir.validation.ValidationOptions;
import ca.uhn.fhir.validation.ValidationResult;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.hl7.fhir.common.hapi.validation.support.CommonCodeSystemsTerminologyService;
import org.hl7.fhir.common.hapi.validation.support.InMemoryTerminologyServerValidationSupport;
import org.hl7.fhir.common.hapi.validation.support.NpmPackageValidationSupport;
import org.hl7.fhir.common.hapi.validation.support.SnapshotGeneratingValidationSupport;
import org.hl7.fhir.common.hapi.validation.support.UnknownCodeSystemWarningValidationSupport;
import org.hl7.fhir.common.hapi.validation.support.ValidationSupportChain;
import org.hl7.fhir.common.hapi.validation.validator.FhirInstanceValidator;

/**
 * Validates FHIR R4 JSON against the Kenya IG packages bundled on the classpath, using the HAPI FHIR
 * instance validator. Thread-safe; build once and reuse (loading takes a few seconds).
 *
 * <p>Code systems the validator has no content for (ICD-11, the DHA OCL terminology at
 * nhts.dha.go.ke) are reported as warnings, not errors, until a terminology service is connected.
 * TODO(DHA-SPEC): connect OCL / ICD-11 terminology (OQ-TERM-01).
 */
public final class IgPackageValidator implements FhirValidator {

  private final ca.uhn.fhir.validation.FhirValidator hapi;
  private final IValidationSupport support;

  private IgPackageValidator(ca.uhn.fhir.validation.FhirValidator hapi, IValidationSupport support) {
    this.hapi = hapi;
    this.support = support;
  }

  /** Loads every bundled package in {@link IgPackages#ALL}. */
  public static IgPackageValidator loadBundled() {
    return load(IgPackages.ALL.stream().filter(IgPackages.IgPackageRef::available).toList());
  }

  public static IgPackageValidator load(List<IgPackages.IgPackageRef> packages) {
    if (packages.isEmpty()) {
      throw new IllegalArgumentException("no IG packages to load");
    }
    FhirContext ctx = FhirContext.forR4Cached();
    NpmPackageValidationSupport npm = new NpmPackageValidationSupport(ctx);
    for (IgPackages.IgPackageRef ref : packages) {
      try {
        npm.loadPackageFromClasspath("classpath:" + ref.classpathResource());
      } catch (IOException e) {
        throw new UncheckedIOException("cannot load IG package " + ref.packageId(), e);
      }
    }

    UnknownCodeSystemWarningValidationSupport unknownCodeSystems = new UnknownCodeSystemWarningValidationSupport(ctx);
    unknownCodeSystems.setNonExistentCodeSystemSeverity(IValidationSupport.IssueSeverity.WARNING);

    ValidationSupportChain chain =
        new ValidationSupportChain(
            npm,
            new DefaultProfileValidationSupport(ctx),
            new CommonCodeSystemsTerminologyService(ctx),
            new InMemoryTerminologyServerValidationSupport(ctx),
            new SnapshotGeneratingValidationSupport(ctx),
            unknownCodeSystems);

    FhirInstanceValidator module = new FhirInstanceValidator(chain);
    return new IgPackageValidator(ctx.newValidator().registerValidatorModule(module), chain);
  }

  @Override
  public Result validate(String resourceJson, String profileUrl) {
    ValidationOptions options = new ValidationOptions();
    if (profileUrl != null) {
      // HAPI only warns about an unresolvable profile and then validates against base FHIR, so a typo
      // would silently switch off every Kenyan rule. Fail closed instead.
      if (support.fetchStructureDefinition(profileUrl) == null) {
        return failed("not-found", "Profile is not in any loaded IG package: " + profileUrl);
      }
      options.addProfile(profileUrl);
    }
    ValidationResult result;
    try {
      result = hapi.validateWithResult(resourceJson, options);
    } catch (RuntimeException e) {
      // Malformed input. The parser message can quote input text, so it is not passed through.
      return failed("structure", "Resource could not be parsed as FHIR JSON");
    }
    List<Issue> issues = result.getMessages().stream().map(IgPackageValidator::toIssue).toList();
    boolean valid = issues.stream().noneMatch(i -> i.severity() == Severity.FATAL || i.severity() == Severity.ERROR);
    return new Result(valid, issues);
  }

  private static Result failed(String code, String diagnostics) {
    return new Result(false, List.of(new Issue(Severity.FATAL, code, diagnostics, List.of())));
  }

  private static Issue toIssue(SingleValidationMessage m) {
    String code = m.getMessageId() == null ? "invalid" : m.getMessageId();
    List<String> location = m.getLocationString() == null ? List.of() : List.of(m.getLocationString());
    return new Issue(severity(m.getSeverity()), code, m.getMessage(), location);
  }

  private static Severity severity(ResultSeverityEnum s) {
    return switch (s) {
      case FATAL -> Severity.FATAL;
      case ERROR -> Severity.ERROR;
      case WARNING -> Severity.WARNING;
      case INFORMATION -> Severity.INFORMATION;
    };
  }
}
