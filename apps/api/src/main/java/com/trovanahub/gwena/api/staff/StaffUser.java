package com.trovanahub.gwena.api.staff;

import com.trovanahub.gwena.common.Role;
import java.io.Serial;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * A signed-in staff member, kept in the server-side session. The password hash is dropped once
 * authentication succeeds.
 *
 * @param facility the facility this session works for; null when the tenant has none or several
 *     (choosing among several is not built yet)
 */
public final class StaffUser implements UserDetails, CredentialsContainer {

  @Serial private static final long serialVersionUID = 1L;

  /** The facility as sent to AfyaLink, and its name for display. */
  public record FacilityRef(String registryCode, String displayName) implements java.io.Serializable {}

  private final UUID userId;
  private final UUID tenantId;
  private final String username;
  private String passwordHash;
  private final boolean enabled;
  private final Set<Role> roles;
  private final FacilityRef facility;

  public StaffUser(
      UUID userId, UUID tenantId, String username, String passwordHash, boolean enabled, Set<Role> roles,
      FacilityRef facility) {
    this.userId = userId;
    this.tenantId = tenantId;
    this.username = username;
    this.passwordHash = passwordHash;
    this.enabled = enabled;
    this.roles = Set.copyOf(roles);
    this.facility = facility;
  }

  public UUID userId() {
    return userId;
  }

  public UUID tenantId() {
    return tenantId;
  }

  public Set<Role> roles() {
    return roles;
  }

  public FacilityRef facility() {
    return facility;
  }

  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    return roles.stream().map(r -> new SimpleGrantedAuthority("ROLE_" + r.name())).toList();
  }

  @Override
  public String getPassword() {
    return passwordHash;
  }

  @Override
  public String getUsername() {
    return username;
  }

  @Override
  public boolean isEnabled() {
    return enabled;
  }

  @Override
  public void eraseCredentials() {
    passwordHash = null;
  }

  @Override
  public String toString() {
    return "StaffUser[" + userId + "]";
  }
}
