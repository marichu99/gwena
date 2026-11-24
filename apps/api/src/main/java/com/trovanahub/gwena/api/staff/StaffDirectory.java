package com.trovanahub.gwena.api.staff;

import com.trovanahub.gwena.api.staff.StaffUser.FacilityRef;
import com.trovanahub.gwena.common.Role;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Reads staff accounts, roles and the tenant's facility from {@code app_user}, {@code app_user_role}, {@code facility}. */
@Repository
public class StaffDirectory {

  private final JdbcTemplate jdbc;

  public StaffDirectory(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public Optional<StaffUser> find(UUID tenantId, String username) {
    List<StaffUser> found = jdbc.query(
        "select id, username, password_hash, disabled_at is null as enabled from app_user"
            + " where tenant_id = ? and username = ?",
        (rs, n) -> {
          UUID id = rs.getObject("id", UUID.class);
          return new StaffUser(
              id, tenantId, rs.getString("username"), rs.getString("password_hash"), rs.getBoolean("enabled"),
              roles(id), facility(tenantId).orElse(null));
        },
        tenantId,
        username);
    return found.stream().findFirst();
  }

  private Set<Role> roles(UUID userId) {
    Set<Role> roles = EnumSet.noneOf(Role.class);
    jdbc.query("select role from app_user_role where user_id = ?", rs -> {
      roles.add(Role.valueOf(rs.getString("role")));
    }, userId);
    return roles;
  }

  /** The tenant's facility when it has exactly one. TODO(phase-2): let staff choose when there are several. */
  public Optional<FacilityRef> facility(UUID tenantId) {
    List<FacilityRef> facilities = jdbc.query(
        "select registry_code, display_name from facility where tenant_id = ? order by created_at limit 2",
        (rs, n) -> new FacilityRef(rs.getString("registry_code"), rs.getString("display_name")),
        tenantId);
    return facilities.size() == 1 ? Optional.of(facilities.get(0)) : Optional.empty();
  }
}
