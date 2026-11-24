package com.trovanahub.gwena.fhir;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class NotConfiguredValidatorTest {

  @Test
  void failsClosed() {
    FhirValidator.Result result = new NotConfiguredValidator().validate("{\"resourceType\":\"Bundle\"}", null);
    assertThat(result.valid()).isFalse();
    assertThat(result.issues()).first().extracting(FhirValidator.Issue::severity).isEqualTo(FhirValidator.Severity.FATAL);
  }

  @Test
  void onlyKenyaCoreIsBundledAndItIsMarkedUnofficial() {
    assertThat(IgPackages.ALL).filteredOn(IgPackages.IgPackageRef::available).containsExactly(IgPackages.KENYA_CORE);
    assertThat(IgPackages.KENYA_CORE.official()).isFalse();
    assertThat(getClass().getClassLoader().getResource(IgPackages.KENYA_CORE.classpathResource())).isNotNull();
  }
}
