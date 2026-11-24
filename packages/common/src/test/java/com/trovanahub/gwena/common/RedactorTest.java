package com.trovanahub.gwena.common;

import static com.trovanahub.gwena.common.Redactor.REDACTED;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RedactorTest {

  @Test
  void masksKenyanPhoneNumbersInAllCommonFormats() {
    assertThat(Redactor.redactText("call 0712345678 or +254712345678 or 254112345678"))
        .isEqualTo("call [PHONE] or [PHONE] or [PHONE]");
  }

  @Test
  void masksLongDigitRunsSuchAsNationalIds() {
    assertThat(Redactor.redactText("patient 12345678 not found")).isEqualTo("patient [ID] not found");
  }

  @Test
  void masksClientRegistryAndHouseholdNumbers() {
    assertThat(Redactor.redactText("CR ID CR1735689600000-1, household hh1735689600000-12"))
        .isEqualTo("CR ID [ID], household [ID]");
  }

  @Test
  void leavesFacilityCodesAndOrdinaryWordsAlone() {
    assertThat(Redactor.redactText("facility FID-22-123456-7 sent a CRITICAL alert"))
        .isEqualTo("facility FID-22-123456-7 sent a CRITICAL alert");
  }

  @Test
  void leavesShortNumbersAlone() {
    assertThat(Redactor.redactText("upstream returned 503 after 3 attempts"))
        .isEqualTo("upstream returned 503 after 3 attempts");
  }

  @Test
  void masksEmailsAndBearerTokens() {
    assertThat(Redactor.redactText("a@b.co Bearer abc.def-ghi")).isEqualTo("[EMAIL] Bearer [REDACTED]");
  }

  @Test
  void replacesSensitiveKeysAndScansOtherStrings() {
    Map<String, Object> input = new LinkedHashMap<>();
    input.put("firstName", "Wanjiku");
    input.put("nationalId", "12345678");
    input.put("facilityName", "Demo Clinic");
    input.put("message", "lookup for 0712345678 failed");
    input.put("nested", List.of(Map.of("phoneNumber", "0712345678", "status", "active")));

    Map<String, Object> out = Redactor.redactMap(input);

    assertThat(out)
        .containsEntry("firstName", REDACTED)
        .containsEntry("nationalId", REDACTED)
        .containsEntry("facilityName", "Demo Clinic")
        .containsEntry("message", "lookup for [PHONE] failed");
    assertThat(out.get("nested"))
        .isEqualTo(List.of(Map.of("phoneNumber", REDACTED, "status", "active")));
  }

  @Test
  void doesNotMutateInput() {
    Map<String, Object> input = new HashMap<>(Map.of("lastName", "Otieno"));
    Redactor.redact(input);
    assertThat(input).containsEntry("lastName", "Otieno");
  }

  @Test
  void handlesCyclesAndThrowables() {
    Map<String, Object> a = new LinkedHashMap<>();
    a.put("status", "x");
    a.put("self", a);
    assertThat(Redactor.redactMap(a)).containsEntry("status", "x").containsEntry("self", "[CIRCULAR]");

    Object err = Redactor.redact(new IllegalStateException("id 12345678"));
    assertThat(err).isEqualTo(Map.of("type", "java.lang.IllegalStateException", "message", "id [ID]"));
  }

  @Test
  void scansToStringOfUnknownObjects() {
    record Patient(String phone) {}
    assertThat(Redactor.redact(new Patient("0712345678"))).isEqualTo("Patient[phone=[PHONE]]");
  }

  @Test
  void classifiesKeys() {
    assertThat(Redactor.isSensitiveKey("dateOfBirth")).isTrue();
    assertThat(Redactor.isSensitiveKey("access_token")).isTrue();
    assertThat(Redactor.isSensitiveKey("claimStatus")).isFalse();
  }

  @Test
  void roleMfa() {
    assertThat(Role.ADMIN.requiresMfa()).isTrue();
    assertThat(Role.CLINICIAN.requiresMfa()).isFalse();
  }
}
