package com.trovanahub.gwena.api.patients;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trovanahub.gwena.api.testing.DocsAfyaLink;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Sign-in, roles, and the patient search and eligibility endpoints end to end: real PostgreSQL, the
 * real security chain, and a local AfyaLink serving DHA's published examples.
 */
@SpringBootTest(properties = {
  "gwena.dev-seed.password=test-only-password",
  "gwena.tenancy.tenant-id=00000000-0000-4000-8000-000000000001",
  "gwena.afyalink.client.id=test-client",
  "gwena.afyalink.client.secret=test-secret"
})
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class PatientLookupIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

  static final DocsAfyaLink afyaLink = new DocsAfyaLink();

  @DynamicPropertySource
  static void afyaLink(DynamicPropertyRegistry r) {
    r.add("gwena.afyalink.base-url", afyaLink::baseUrl);
  }

  @AfterAll
  static void stop() {
    afyaLink.close();
  }

  @Autowired MockMvc mvc;

  /**
   * The double-submit pair the web app sends: the XSRF-TOKEN cookie copied into the header. Used
   * instead of Spring's csrf() helper, which swaps the token repository and skips the real check.
   */
  private static RequestPostProcessor xsrf() {
    String token = UUID.randomUUID().toString();
    return req -> {
      req.setCookies(new Cookie("XSRF-TOKEN", token));
      req.addHeader("X-XSRF-TOKEN", token);
      return req;
    };
  }

  private MockHttpSession signIn(String user) throws Exception {
    return (MockHttpSession) mvc.perform(post("/api/session").with(xsrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"" + user + "\",\"password\":\"test-only-password\"}"))
        .andExpect(status().isOk())
        .andReturn().getRequest().getSession(false);
  }

  private static String search(String type, String number) {
    return "{\"idType\":\"" + type + "\",\"idNumber\":\"" + number + "\"}";
  }

  @Test
  void signedOutSessionsGet401AndACsrfCookie() throws Exception {
    mvc.perform(get("/api/session"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.error").value("SIGNED_OUT"))
        .andExpect(cookie().exists("XSRF-TOKEN"));
  }

  @Test
  void signInIssuesANewCsrfToken() throws Exception {
    mvc.perform(post("/api/session").with(xsrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"records\",\"password\":\"test-only-password\"}"))
        .andExpect(status().isOk())
        .andExpect(cookie().exists("XSRF-TOKEN"))
        .andExpect(cookie().maxAge("XSRF-TOKEN", -1));
  }

  /** What the browser does: copy the XSRF-TOKEN cookie into the header, with no test shortcut. */
  @Test
  void theCsrfCookieRoundTripWorksAcrossSignIn() throws Exception {
    var first = mvc.perform(get("/api/session")).andReturn().getResponse().getCookie("XSRF-TOKEN");
    var signIn = mvc.perform(post("/api/session").cookie(first).header("X-XSRF-TOKEN", first.getValue())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"records\",\"password\":\"test-only-password\"}"))
        .andExpect(status().isOk())
        .andReturn();
    var session = (MockHttpSession) signIn.getRequest().getSession(false);
    var rotated = signIn.getResponse().getCookie("XSRF-TOKEN");
    assertThat(rotated.getValue()).isNotEqualTo(first.getValue());
    mvc.perform(post("/api/patients/search").session(session).cookie(rotated).header("X-XSRF-TOKEN", "forged")
            .contentType(MediaType.APPLICATION_JSON).content(search("NATIONAL_ID", "33333333")))
        .andExpect(status().isForbidden());
    mvc.perform(post("/api/patients/search").session(session).cookie(rotated).header("X-XSRF-TOKEN", rotated.getValue())
            .contentType(MediaType.APPLICATION_JSON).content(search("NATIONAL_ID", "33333333")))
        .andExpect(status().isOk());
  }

  @Test
  void signInNeedsTheCsrfToken() throws Exception {
    mvc.perform(post("/api/session").contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"records\",\"password\":\"test-only-password\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void wrongPasswordAndUnknownUserGetTheSameAnswer() throws Exception {
    for (String body : new String[] {
      "{\"username\":\"records\",\"password\":\"nope\"}", "{\"username\":\"nobody\",\"password\":\"nope\"}"}) {
      mvc.perform(post("/api/session").with(xsrf()).contentType(MediaType.APPLICATION_JSON).content(body))
          .andExpect(status().isUnauthorized())
          .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"));
    }
  }

  @Test
  void signedInUserSeesRolesAndFacilityAndCanSignOut() throws Exception {
    MockHttpSession session = signIn("records");
    mvc.perform(get("/api/session").session(session))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.username").value("records"))
        .andExpect(jsonPath("$.roles", contains("RECORDS_OFFICER")))
        .andExpect(jsonPath("$.facility.registryCode").value("FID-47-115307-8"));
    mvc.perform(delete("/api/session").session(session).with(xsrf())).andExpect(status().isNoContent());
    mvc.perform(post("/api/patients/search").session(session).with(xsrf())
            .contentType(MediaType.APPLICATION_JSON).content(search("NATIONAL_ID", "33333333")))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void searchCallsAfyaLinkForTheSessionsFacilityAndReturnsThePatient() throws Exception {
    afyaLink.seen.clear();
    mvc.perform(post("/api/patients/search").session(signIn("records")).with(xsrf())
            .contentType(MediaType.APPLICATION_JSON).content(search("NATIONAL_ID", "33333333")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.patient.crId").value("id"))
        .andExpect(jsonPath("$.patient.firstName").value("first_name"))
        .andExpect(jsonPath("$.patient.identifiers[1].type").value("National ID"));
    var call = afyaLink.seen.stream().filter(s -> s.path().equals("/patients")).findFirst().orElseThrow();
    assertThat(call.query()).isEqualTo("identification_number=33333333&identification_type=National ID");
    assertThat(call.authorization()).isEqualTo("Bearer access_token");
    assertThat(call.facilityId()).isEqualTo("FID-47-115307-8");
    assertThat(call.facilityIdType()).isEqualTo("fr-code");
  }

  @Test
  void noMatchIsAnEmptyResult() throws Exception {
    mvc.perform(post("/api/patients/search").session(signIn("cashier")).with(xsrf())
            .contentType(MediaType.APPLICATION_JSON).content(search("BIRTH_CERTIFICATE", "999")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.patient").value(nullValue()));
  }

  @Test
  void eligibilityUsesTheClientRegistryIdAndPassesDhasFlagsThrough() throws Exception {
    afyaLink.seen.clear();
    mvc.perform(post("/api/patients/eligibility").session(signIn("records")).with(xsrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"crId\":\"CR1234567890123-1\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.isAlive").value(true))
        .andExpect(jsonPath("$.mustBlockTransactions").value(false))
        .andExpect(jsonPath("$.facilityBiometricsEnforced").value(true))
        .andExpect(jsonPath("$.schemes[0].possibleSolution").value("possibleSolution"))
        .andExpect(jsonPath("$.checkedAt").exists());
    assertThat(afyaLink.seen).anySatisfy(s ->
        assertThat(s.query()).isEqualTo("identification_number=CR1234567890123-1&identification_type=ClientRegistry ID"));
  }

  @Test
  void rolesFollowThePermissionMatrix() throws Exception {
    mvc.perform(post("/api/patients/search").session(signIn("admin")).with(xsrf())
            .contentType(MediaType.APPLICATION_JSON).content(search("NATIONAL_ID", "33333333")))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.error").value("FORBIDDEN"));
    mvc.perform(post("/api/patients/eligibility").session(signIn("clinician")).with(xsrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"crId\":\"x\"}"))
        .andExpect(status().isForbidden());
    mvc.perform(post("/api/patients/search").with(xsrf())
            .contentType(MediaType.APPLICATION_JSON).content(search("NATIONAL_ID", "33333333")))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void badInputAndAfyaLinkOutagesGetStableCodes(CapturedOutput output) throws Exception {
    MockHttpSession session = signIn("records");
    mvc.perform(post("/api/patients/search").session(session).with(xsrf())
            .contentType(MediaType.APPLICATION_JSON).content(search("PASSPORT", "1")))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("INVALID_REQUEST"));
    mvc.perform(post("/api/patients/search").session(session).with(xsrf())
            .contentType(MediaType.APPLICATION_JSON).content(search("NATIONAL_ID", "50300000")))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.error").value("HIE_UNAVAILABLE"));
    assertThat(output.getOut()).doesNotContain("50300000", "test-only-password", "test-secret");
  }

  @Test
  void identifiersAndPasswordsNeverReachTheLogs(CapturedOutput output) throws Exception {
    mvc.perform(post("/api/patients/search").session(signIn("records")).with(xsrf())
            .contentType(MediaType.APPLICATION_JSON).content(search("NATIONAL_ID", "33333333")))
        .andExpect(status().isOk());
    assertThat(output.getOut())
        .contains("POST /api/patients/search -> 200")
        .doesNotContain("33333333", "test-only-password", "test-secret", "first_name");
  }
}
