package com.trovanahub.gwena.api.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import org.junit.jupiter.api.Test;

class ProductionGuardsTest {

  @Test
  void rejectsPlainHttpToAfyaLinkInProduction() {
    var props = new AfyaLinkProperties(URI.create("http://afyalink.example/s3cr3t"));
    assertThatThrownBy(() -> ProductionGuards.check(true, props))
        .hasMessageContaining("https")
        .hasMessageNotContaining("s3cr3t");
  }

  @Test
  void allowsHttpsInProductionAndHttpInDev() {
    assertThatCode(() -> ProductionGuards.check(true, new AfyaLinkProperties(URI.create("https://a.example"))))
        .doesNotThrowAnyException();
    assertThatCode(() -> ProductionGuards.check(false, new AfyaLinkProperties(URI.create("http://localhost:4010"))))
        .doesNotThrowAnyException();
  }
}
