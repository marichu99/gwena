package com.trovanahub.gwena.hie.registry;

import static com.trovanahub.gwena.hie.testing.Fixtures.CTX;
import static com.trovanahub.gwena.hie.testing.Fixtures.FACILITY;
import static com.trovanahub.gwena.hie.testing.Fixtures.ok;
import static com.trovanahub.gwena.hie.testing.Fixtures.recordedBody;
import static com.trovanahub.gwena.hie.testing.Fixtures.status;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.trovanahub.gwena.hie.HieErrorKind;
import com.trovanahub.gwena.hie.HieException;
import com.trovanahub.gwena.hie.port.AuditSink.Outcome;
import com.trovanahub.gwena.hie.port.HttpTransport.Method;
import com.trovanahub.gwena.hie.testing.Fixtures.Stack;
import java.util.ArrayDeque;
import java.util.List;
import org.junit.jupiter.api.Test;

class ClientRegistryTest {

  @Test
  void searchesByIdentifierWithTokenAndFacilityHeadersAndReadsDhasExample() {
    Stack s = new Stack(r -> ok(recordedBody("docs-patients-by-national-id.json")));
    var patient = new ClientRegistry(s.http).findPatient(IdentificationType.NATIONAL_ID, " 33333333 ", FACILITY, CTX);

    var r = s.transport.to("/patients").get(0);
    assertThat(r.method()).isEqualTo(Method.GET);
    assertThat(r.url())
        .isEqualTo("https://afyalink.test/uat-middleware/api/v1/patients"
            + "?identification_number=33333333&identification_type=National%20ID");
    assertThat(r.headers())
        .containsEntry("Authorization", "Bearer access_token")
        .containsEntry("X-Facility-Id", "FID-47-115307-8")
        .containsEntry("X-Facility-Id-Type", "fr-code");

    assertThat(patient).hasValueSatisfying(p -> {
      assertThat(p.id()).isEqualTo("id");
      assertThat(p.firstName()).isEqualTo("first_name");
      assertThat(p.dateOfBirth()).isEqualTo("date_of_birth"); // DHA's placeholder, kept as sent
      assertThat(p.otherIdentifications()).singleElement()
          .satisfies(i -> assertThat(i.identificationType()).isEqualTo("National ID"));
      assertThat(p.toString()).doesNotContain("first_name");
    });
  }

  @Test
  void noMatchIsEmpty() {
    assertThat(new ClientRegistry(new Stack(r -> status(404)).http)
            .findPatient(IdentificationType.NATIONAL_ID, "1", FACILITY, CTX))
        .isEmpty();
    assertThat(new ClientRegistry(new Stack(r -> ok("{}")).http)
            .findPatient(IdentificationType.NATIONAL_ID, "1", FACILITY, CTX))
        .isEmpty();
  }

  @Test
  void a401RefreshesTheTokenOnceAndRetries() {
    var answers = new ArrayDeque<>(List.of(status(401), ok("{\"id\":\"CR1\"}")));
    Stack s = new Stack(r -> answers.poll());
    assertThat(new ClientRegistry(s.http).findPatient(IdentificationType.NATIONAL_ID, "1", FACILITY, CTX)).isPresent();
    assertThat(s.transport.to("/tenants/token")).hasSize(2);
  }

  @Test
  void aRejectedRequestIsAValidationErrorAndIsAuditedWithoutTheIdentifier() {
    Stack s = new Stack(r -> status(400));
    assertThatThrownBy(() -> new ClientRegistry(s.http).findPatient(IdentificationType.NATIONAL_ID, "33333333", FACILITY, CTX))
        .isInstanceOfSatisfying(HieException.class, e -> {
          assertThat(e.kind()).isEqualTo(HieErrorKind.VALIDATION);
          assertThat(e.getMessage()).doesNotContain("33333333");
        });
    assertThat(s.audit.events).singleElement().satisfies(e -> {
      assertThat(e.action()).isEqualTo("cr.search");
      assertThat(e.outcome()).isEqualTo(Outcome.FAILURE);
      assertThat(e.httpStatus()).isEqualTo(400);
      assertThat(e.correlationId()).isEqualTo("req-1");
      assertThat(e.toString()).doesNotContain("33333333");
    });
  }

  @Test
  void identificationNumbersAreCheckedWithoutEchoingThem() {
    var registry = new ClientRegistry(new Stack(r -> ok("{}")).http);
    assertThatThrownBy(() -> registry.findPatient(IdentificationType.NATIONAL_ID, " ", FACILITY, CTX))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> registry.findPatient(IdentificationType.NATIONAL_ID, "12\n34", FACILITY, CTX))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageNotContaining("12");
  }

  @Test
  void identificationTypesUseDhasExactWording() {
    assertThat(IdentificationType.CLIENT_REGISTRY_ID.wireValue()).isEqualTo("ClientRegistry ID");
    assertThat(IdentificationType.fromWire("Mandate Number")).contains(IdentificationType.MANDATE_NUMBER);
    assertThat(IdentificationType.fromWire("national id")).isEmpty();
    assertThat(IdentificationType.values()).hasSize(7);
  }
}
