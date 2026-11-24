package com.trovanahub.gwena.hie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class IdempotencyKeysTest {

  @Test
  void isDeterministic() {
    assertThat(IdempotencyKeys.of("t1", "claim.submit", "claim-9:r1"))
        .isEqualTo(IdempotencyKeys.of("t1", "claim.submit", "claim-9:r1"))
        .hasSize(64);
  }

  @Test
  void differsByTenantOperationAndBusinessKey() {
    String base = IdempotencyKeys.of("t1", "claim.submit", "claim-9:r1");
    assertThat(IdempotencyKeys.of("t2", "claim.submit", "claim-9:r1")).isNotEqualTo(base);
    assertThat(IdempotencyKeys.of("t1", "preauth.submit", "claim-9:r1")).isNotEqualTo(base);
    assertThat(IdempotencyKeys.of("t1", "claim.submit", "claim-9:r2")).isNotEqualTo(base);
  }

  @Test
  void fieldBoundariesCannotBeShifted() {
    assertThat(IdempotencyKeys.of("ab", "c", "d")).isNotEqualTo(IdempotencyKeys.of("a", "bc", "d"));
  }

  @Test
  void rejectsBlankParts() {
    assertThatThrownBy(() -> IdempotencyKeys.of(" ", "x", "y")).isInstanceOf(IllegalArgumentException.class);
  }
}
