package com.trovanahub.gwena.hie.eligibility;

import static com.trovanahub.gwena.hie.testing.Fixtures.CTX;
import static com.trovanahub.gwena.hie.testing.Fixtures.FACILITY;
import static com.trovanahub.gwena.hie.testing.Fixtures.ok;
import static com.trovanahub.gwena.hie.testing.Fixtures.recordedBody;
import static org.assertj.core.api.Assertions.assertThat;

import com.trovanahub.gwena.hie.eligibility.EligibilityResult.SchemeEligibility;
import com.trovanahub.gwena.hie.port.AuditSink.Outcome;
import com.trovanahub.gwena.hie.registry.IdentificationType;
import com.trovanahub.gwena.hie.testing.Fixtures.Stack;
import org.junit.jupiter.api.Test;

class EligibilityClientTest {

  @Test
  void checksByClientRegistryIdAndReadsDhasExample() {
    Stack s = new Stack(r -> ok(recordedBody("docs-patients-eligibility.json")));
    EligibilityResult e =
        new EligibilityClient(s.http).check(IdentificationType.CLIENT_REGISTRY_ID, "33333333", FACILITY, CTX);

    assertThat(s.transport.to("/patients/eligibility").get(0).url())
        .endsWith("/patients/eligibility?identification_number=33333333&identification_type=ClientRegistry%20ID");
    assertThat(e.requestIdType()).isZero();
    assertThat(e.isAlive()).isTrue();
    assertThat(e.mustBlockTransactions()).isFalse();
    assertThat(e.facilityBiometricsEnforced()).isTrue();
    assertThat(e.whitelistedForOtp()).isFalse();
    assertThat(e.statusCode()).isEqualTo("statusCode");
    assertThat(e.schemes()).singleElement().satisfies(scheme -> {
      assertThat(scheme.schemeName()).isEqualTo("schemeName");
      assertThat(scheme.policy().number()).isEqualTo("number");
      assertThat(scheme.coverage().possibleSolution()).isEqualTo("possibleSolution");
    });
    assertThat(e.toString()).doesNotContain("fullName");
    assertThat(s.audit.events).singleElement().satisfies(a -> {
      assertThat(a.action()).isEqualTo("eligibility.check");
      assertThat(a.outcome()).isEqualTo(Outcome.SUCCESS);
    });
  }

  @Test
  void aDeceasedPatientBlocksAllTransactions() {
    Stack s = new Stack(r -> ok("{\"requestIdNumber\":\"x\",\"requestIdType\":1,\"isAlive\":false}"));
    var e = new EligibilityClient(s.http).check(IdentificationType.CLIENT_REGISTRY_ID, "x", FACILITY, CTX);
    assertThat(e.mustBlockTransactions()).isTrue();
    assertThat(e.schemes()).isEmpty();
  }

  @Test
  void unknownAliveStatusDoesNotBlock() {
    Stack s = new Stack(r -> ok("{\"requestIdNumber\":\"x\"}"));
    var e = new EligibilityClient(s.http).check(IdentificationType.NATIONAL_ID, "x", FACILITY, CTX);
    assertThat(e.isAlive()).isNull();
    assertThat(e.mustBlockTransactions()).isFalse();
  }

  @Test
  void pomsfIsMatchedAsAPrefix() {
    assertThat(new SchemeEligibility(1, "POMSF-047", null, null, null).isPomsf()).isTrue();
    assertThat(new SchemeEligibility(1, "POMSF", null, null, null).isPomsf()).isTrue();
    assertThat(new SchemeEligibility(1, "TSC", null, null, null).isPomsf()).isFalse();
    assertThat(new SchemeEligibility(1, null, null, null, null).isPomsf()).isFalse();
  }
}
