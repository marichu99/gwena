package com.trovanahub.gwena.api.hie;

import com.trovanahub.gwena.hie.HieErrorKind;
import com.trovanahub.gwena.hie.HieException;
import com.trovanahub.gwena.hie.port.JsonCodec;
import java.util.Map;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** {@link JsonCodec} on Jackson. Parse errors never include the input, which may be PHI. */
public final class JacksonJsonCodec implements JsonCodec {

  private final JsonMapper mapper = JsonMapper.builder().build();

  @Override
  public Object parse(byte[] json) {
    try {
      return mapper.readValue(json, Object.class);
    } catch (JacksonException e) {
      throw new HieException(HieErrorKind.UNKNOWN, "AfyaLink response was not valid JSON");
    }
  }

  @Override
  public byte[] write(Map<String, ?> value) {
    return mapper.writeValueAsBytes(value);
  }
}
