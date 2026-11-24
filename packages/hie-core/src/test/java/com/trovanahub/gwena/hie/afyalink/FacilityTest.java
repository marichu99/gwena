package com.trovanahub.gwena.hie.afyalink;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FacilityTest {

  @Test
  void frCodeIsTheOnlyDocumentedType() {
    assertThat(Facility.frCode("FID-47-115307-8")).isEqualTo(new Facility("FID-47-115307-8", "fr-code"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", " ", "FID 47", "FID-47\r\nX-Evil: 1", "FID-é"})
  void rejectsValuesThatAreUnsafeInAHeader(String id) {
    assertThatThrownBy(() -> Facility.frCode(id)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void queryValuesArePercentEncodedWithSpacesAsPercent20() {
    Map<String, String> q = new LinkedHashMap<>();
    q.put("identification_number", "33333333");
    q.put("identification_type", "National ID");
    q.put("x", "a&b=c");
    assertThat(AfyaLinkHttp.queryString(q))
        .isEqualTo("?identification_number=33333333&identification_type=National%20ID&x=a%26b%3Dc");
    assertThat(AfyaLinkHttp.queryString(Map.of())).isEmpty();
  }
}
