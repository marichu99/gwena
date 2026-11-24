package com.trovanahub.gwena.hie.eligibility;

import com.trovanahub.gwena.hie.afyalink.AfyaLinkHttp;
import com.trovanahub.gwena.hie.afyalink.CallContext;
import com.trovanahub.gwena.hie.afyalink.Facility;
import com.trovanahub.gwena.hie.afyalink.JsonFields;
import com.trovanahub.gwena.hie.eligibility.EligibilityResult.Coverage;
import com.trovanahub.gwena.hie.eligibility.EligibilityResult.Policy;
import com.trovanahub.gwena.hie.eligibility.EligibilityResult.SchemeEligibility;
import com.trovanahub.gwena.hie.registry.IdentificationType;
import java.util.LinkedHashMap;
import java.util.Map;

/** The SHA eligibility check (ELG-01, ELG-03), from docs/dha/afyalink-public-api.md §4. */
public final class EligibilityClient {

  static final String ELIGIBILITY = "/patients/eligibility";

  private final AfyaLinkHttp http;

  public EligibilityClient(AfyaLinkHttp http) {
    this.http = http;
  }

  /**
   * Checks SHA cover. DHA prefers {@link IdentificationType#CLIENT_REGISTRY_ID}. This is the gate in
   * DHA's process: if the patient is not eligible, benefit and intervention lookups are skipped.
   */
  public EligibilityResult check(IdentificationType type, String number, Facility facility, CallContext ctx) {
    Map<String, String> query = new LinkedHashMap<>();
    query.put("identification_number", IdentificationType.requireNumber(number));
    query.put("identification_type", type.wireValue());
    Map<String, Object> o =
        JsonFields.object(http.get("eligibility.check", ELIGIBILITY, query, facility, ctx), "eligibility.check");
    return new EligibilityResult(
        JsonFields.string(o, "requestIdNumber"),
        JsonFields.integer(o, "requestIdType"),
        JsonFields.string(o, "memberCrNumber"),
        JsonFields.string(o, "fullName"),
        JsonFields.string(o, "gender"),
        JsonFields.integer(o, "age"),
        JsonFields.string(o, "dateOfBirth"),
        JsonFields.string(o, "statusCode"),
        JsonFields.string(o, "statusDesc"),
        JsonFields.bool(o, "isAlive"),
        JsonFields.bool(o, "whitelistedForOTP"),
        JsonFields.bool(o, "facilityBiometricsEnforced"),
        JsonFields.objects(o, "schemes").stream().map(EligibilityClient::scheme).toList());
  }

  private static SchemeEligibility scheme(Map<String, Object> s) {
    Map<String, Object> policy = JsonFields.child(s, "policy");
    Map<String, Object> coverage = JsonFields.child(s, "coverage");
    return new SchemeEligibility(
        JsonFields.integer(s, "schemeId"),
        JsonFields.string(s, "schemeName"),
        JsonFields.string(s, "memberType"),
        new Policy(
            JsonFields.string(policy, "number"),
            JsonFields.string(policy, "startDate"),
            JsonFields.string(policy, "endDate")),
        new Coverage(
            JsonFields.string(coverage, "status"),
            JsonFields.string(coverage, "startDate"),
            JsonFields.string(coverage, "endDate"),
            JsonFields.string(coverage, "reason"),
            JsonFields.string(coverage, "message"),
            JsonFields.string(coverage, "possibleSolution")));
  }
}
