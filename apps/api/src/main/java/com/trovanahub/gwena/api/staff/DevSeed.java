package com.trovanahub.gwena.api.staff;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates a development tenant, facility and staff accounts when {@code gwena.dev-seed.password} is
 * set, so the screens can be tried locally. Production refuses to start with it set
 * (ProductionGuards). The password is never logged.
 *
 * <p>Accounts: {@code records} (records officer), {@code cashier}, {@code clinician}, {@code admin}.
 */
@Component
@ConditionalOnExpression("!'${gwena.dev-seed.password:}'.isBlank()")
public class DevSeed implements ApplicationRunner {

  /** Fixed so the dev profile and docker-compose can point {@code gwena.tenancy.tenant-id} at it. */
  public static final UUID TENANT = UUID.fromString("00000000-0000-4000-8000-000000000001");

  private static final Logger log = LoggerFactory.getLogger(DevSeed.class);
  private static final String[][] USERS = {
    {"records", "RECORDS_OFFICER"}, {"cashier", "CASHIER"}, {"clinician", "CLINICIAN"}, {"admin", "ADMIN"}
  };

  private final JdbcTemplate jdbc;
  private final PasswordEncoder encoder;
  private final String password;
  private final String facilityCode;

  public DevSeed(
      JdbcTemplate jdbc,
      PasswordEncoder encoder,
      @Value("${gwena.dev-seed.password}") String password,
      @Value("${gwena.dev-seed.facility-code:FID-47-115307-8}")
          String facilityCode) {
    this.jdbc = jdbc;
    this.encoder = encoder;
    this.password = password;
    this.facilityCode = facilityCode;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    jdbc.update("insert into tenant (id, name) values (?, 'Development') on conflict do nothing", TENANT);
    jdbc.update(
        "insert into facility (id, tenant_id, registry_code, display_name) values (?, ?, ?, 'Development facility')"
            + " on conflict (tenant_id, registry_code) do nothing",
        UUID.nameUUIDFromBytes(("facility:" + facilityCode).getBytes()), TENANT, facilityCode);
    String hash = encoder.encode(password);
    for (String[] u : USERS) {
      UUID id = UUID.nameUUIDFromBytes(("dev-user:" + u[0]).getBytes());
      jdbc.update(
          "insert into app_user (id, tenant_id, username, password_hash) values (?, ?, ?, ?)"
              + " on conflict (tenant_id, username) do update set password_hash = excluded.password_hash",
          id, TENANT, u[0], hash);
      jdbc.update("insert into app_user_role (user_id, role) values (?, ?) on conflict do nothing", id, u[1]);
    }
    log.warn("Development accounts are enabled (records, cashier, clinician, admin). Never use this in production.");
  }
}
