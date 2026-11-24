package com.trovanahub.gwena.hie.port;

import java.util.Map;

/**
 * JSON reading and writing, supplied by the host so hie-core needs no JSON library.
 *
 * <p>Implementations throw {@link com.trovanahub.gwena.hie.HieException} of kind UNKNOWN for input
 * that is not JSON, with a message that never includes the input.
 */
public interface JsonCodec {

  /**
   * Parses a JSON document into plain Java values: {@code Map<String, Object>} for objects, {@code
   * List<Object>} for arrays, and {@code String}, {@code Number}, {@code Boolean} or {@code null}.
   */
  Object parse(byte[] json);

  byte[] write(Map<String, ?> value);
}
