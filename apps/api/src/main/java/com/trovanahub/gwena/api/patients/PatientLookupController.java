package com.trovanahub.gwena.api.patients;

import com.trovanahub.gwena.api.logging.RequestLoggingFilter;
import com.trovanahub.gwena.api.staff.StaffUser;
import com.trovanahub.gwena.hie.afyalink.CallContext;
import com.trovanahub.gwena.hie.afyalink.Facility;
import com.trovanahub.gwena.hie.eligibility.EligibilityClient;
import com.trovanahub.gwena.hie.eligibility.EligibilityResult;
import com.trovanahub.gwena.hie.registry.ClientRegistry;
import com.trovanahub.gwena.hie.registry.IdentificationType;
import com.trovanahub.gwena.hie.registry.RegistryPatient;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Patient search (CR-01) and the SHA eligibility check (ELG-01, ELG-03) for the web app. Both are POST
 * with a JSON body so identifiers never appear in a URL, where proxies and browsers would keep them.
 * Nothing is stored: results go straight back to the screen.
 */
@RestController
@RequestMapping("/api/patients")
public class PatientLookupController {

  public record SearchRequest(IdentificationType idType, String idNumber) {
    @Override
    public String toString() {
      return "SearchRequest[" + idType + "]";
    }
  }

  public record Identification(String type, String number) {}

  /**
   * The registry fields the screens show. TODO(DHA-SPEC): {@code gender} and {@code dateOfBirth} are
   * passed through as sent until their formats are confirmed (OQ-CR-01).
   */
  public record PatientView(
      String crId,
      String firstName,
      String middleName,
      String lastName,
      String gender,
      String dateOfBirth,
      String phone,
      List<Identification> identifiers) {}

  public record SearchResponse(PatientView patient) {}

  public record EligibilityRequest(String crId) {
    @Override
    public String toString() {
      return "EligibilityRequest[hidden]";
    }
  }

  public record SchemeView(
      String name,
      String memberType,
      boolean pomsf,
      String policyStart,
      String policyEnd,
      String coverageStatus,
      String coverageStart,
      String coverageEnd,
      String reason,
      String message,
      String possibleSolution) {}

  /**
   * @param mustBlockTransactions AfyaLink says the patient is not alive; DHA requires every
   *     transaction to be blocked
   */
  public record EligibilityView(
      Instant checkedAt,
      Boolean isAlive,
      boolean mustBlockTransactions,
      String statusCode,
      String statusDesc,
      Boolean whitelistedForOtp,
      Boolean facilityBiometricsEnforced,
      List<SchemeView> schemes) {}

  private final ClientRegistry registry;
  private final EligibilityClient eligibility;
  private final Clock clock;

  public PatientLookupController(ClientRegistry registry, EligibilityClient eligibility) {
    this.registry = registry;
    this.eligibility = eligibility;
    this.clock = Clock.systemUTC();
  }

  @PostMapping("/search")
  public SearchResponse search(@RequestBody SearchRequest body, @AuthenticationPrincipal StaffUser user) {
    if (body == null || body.idType() == null) throw new IllegalArgumentException("idType is required");
    return new SearchResponse(registry
        .findPatient(body.idType(), body.idNumber(), facility(user), context(user))
        .map(PatientLookupController::view)
        .orElse(null));
  }

  @PostMapping("/eligibility")
  public EligibilityView eligibility(@RequestBody EligibilityRequest body, @AuthenticationPrincipal StaffUser user) {
    if (body == null) throw new IllegalArgumentException("crId is required");
    // DHA prefers the Client Registry id for eligibility; other types are fallbacks.
    EligibilityResult r =
        eligibility.check(IdentificationType.CLIENT_REGISTRY_ID, body.crId(), facility(user), context(user));
    return new EligibilityView(
        clock.instant(),
        r.isAlive(),
        r.mustBlockTransactions(),
        r.statusCode(),
        r.statusDesc(),
        r.whitelistedForOtp(),
        r.facilityBiometricsEnforced(),
        r.schemes().stream()
            .map(s -> new SchemeView(
                s.schemeName(), s.memberType(), s.isPomsf(), s.policy().startDate(), s.policy().endDate(),
                s.coverage().status(), s.coverage().startDate(), s.coverage().endDate(), s.coverage().reason(),
                s.coverage().message(), s.coverage().possibleSolution()))
            .toList());
  }

  private static PatientView view(RegistryPatient p) {
    List<Identification> ids = new ArrayList<>();
    if (p.identificationNumber() != null) ids.add(new Identification(p.identificationType(), p.identificationNumber()));
    p.otherIdentifications().forEach(i -> {
      if (i.identificationNumber() != null) ids.add(new Identification(i.identificationType(), i.identificationNumber()));
    });
    return new PatientView(
        p.id(), p.firstName(), p.middleName(), p.lastName(), p.gender(), p.dateOfBirth(), p.phone(), List.copyOf(ids));
  }

  private static Facility facility(StaffUser user) {
    if (user.facility() == null) throw new NoFacilityException();
    return Facility.frCode(user.facility().registryCode());
  }

  private static CallContext context(StaffUser user) {
    String requestId = MDC.get(RequestLoggingFilter.MDC_KEY);
    return new CallContext(
        user.tenantId().toString(), user.userId().toString(),
        requestId != null ? requestId : UUID.randomUUID().toString());
  }

  /** The signed-in session has no facility to act for. */
  public static final class NoFacilityException extends RuntimeException {
    NoFacilityException() {
      super("no facility for this session");
    }
  }
}
