package com.trovanahub.gwena.common;

import java.util.Set;

/**
 * Staff roles. Least privilege: each role gets only the permissions its workflow needs.
 * The permission matrix lives in docs/certification/security.md and is enforced in apps/api.
 */
public enum Role {
  RECORDS_OFFICER,
  CLINICIAN,
  PHARMACIST,
  LAB,
  CASHIER,
  CLAIMS_OFFICER,
  ADMIN;

  /** Roles that must use MFA on every login. */
  public static final Set<Role> MFA_REQUIRED = Set.of(ADMIN);

  public boolean requiresMfa() {
    return MFA_REQUIRED.contains(this);
  }
}
