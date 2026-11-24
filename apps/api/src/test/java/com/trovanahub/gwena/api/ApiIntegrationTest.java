package com.trovanahub.gwena.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Boots the whole API against a real PostgreSQL (same major version as docker-compose). */
@SpringBootTest(properties = "gwena.afyalink.base-url=http://localhost:4010")
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class ApiIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

  @Autowired MockMvc mvc;
  @Autowired JdbcTemplate jdbc;

  @Test
  void healthProbesAreOpen() throws Exception {
    mvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
    mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
  }

  @Test
  void everythingElseNeedsASignedInUser() throws Exception {
    mvc.perform(get("/api/patients")).andExpect(status().isUnauthorized());
    mvc.perform(get("/actuator/health")).andExpect(status().isUnauthorized());
  }

  @Test
  void flywayCreatedTheSchema() {
    Integer tables =
        jdbc.queryForObject(
            "select count(*) from information_schema.tables where table_schema = 'public' and table_name in"
                + " ('tenant','facility','app_user','app_user_role','audit_event','outbox_message')",
            Integer.class);
    assertThat(tables).isEqualTo(6);
  }

  @Test
  void requestLogsKeepThePathOnly(CapturedOutput output) throws Exception {
    mvc.perform(
            get("/api/x")
                .queryParam("nationalId", "12345678")
                .header("Authorization", "Bearer secrettoken")
                .header("X-Request-Id", "abc-123-def"))
        .andExpect(header().string("X-Request-Id", matchesPattern("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")));

    assertThat(output.getOut())
        .contains("GET /api/x -> 401")
        .contains("\"clientRequestId\":\"abc-123-def\"")
        .containsPattern("\"requestId\":\"[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\"")
        .doesNotContain("12345678", "secrettoken", "nationalId");
  }

  @Test
  void callerRequestIdCannotSmuggleAnIdentifierIntoLogs(CapturedOutput output) throws Exception {
    mvc.perform(get("/api/y").header("X-Request-Id", "23456781"));
    assertThat(output.getOut()).contains("GET /api/y -> 401").doesNotContain("23456781");
  }

  @Test
  void noGeneratedPasswordIsLogged(CapturedOutput output) {
    assertThat(output.getAll()).doesNotContainIgnoringCase("generated security password");
  }
}
