package com.trovanahub.gwena.api.staff;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class StaffUserDetailsService implements UserDetailsService {

  private final StaffDirectory staff;
  private final TenancyProperties tenancy;

  public StaffUserDetailsService(StaffDirectory staff, TenancyProperties tenancy) {
    this.staff = staff;
    this.tenancy = tenancy;
  }

  @Override
  public UserDetails loadUserByUsername(String username) {
    if (tenancy.tenantId() == null || username == null || username.isBlank()) {
      throw new UsernameNotFoundException("unknown user");
    }
    return staff.find(tenancy.tenantId(), username.strip())
        .orElseThrow(() -> new UsernameNotFoundException("unknown user"));
  }
}
