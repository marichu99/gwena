package com.trovanahub.gwena.hie.afyalink;

import com.trovanahub.gwena.hie.HieErrorKind;
import com.trovanahub.gwena.hie.HieException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Lenient readers for parsed AfyaLink JSON. The published examples use placeholder values (for
 * example {@code "date_of_birth": "date_of_birth"}), so field formats are not yet known: values are
 * read as given and a missing or differently typed field becomes null rather than an error.
 */
public final class JsonFields {

  private JsonFields() {}

  /** The value as an object, or an UNKNOWN error naming only the operation. */
  @SuppressWarnings("unchecked")
  public static Map<String, Object> object(Object value, String what) {
    if (value instanceof Map<?, ?> map) return (Map<String, Object>) map;
    throw new HieException(HieErrorKind.UNKNOWN, "unexpected response shape for " + what);
  }

  /** Strings as they are; numbers and booleans as text; anything else null. */
  public static String string(Map<String, Object> o, String key) {
    Object v = o.get(key);
    if (v instanceof String s) return s;
    if (v instanceof Number || v instanceof Boolean) return v.toString();
    return null;
  }

  public static Integer integer(Map<String, Object> o, String key) {
    Object v = o.get(key);
    if (v instanceof Number n) return n.intValue();
    if (v instanceof String s) {
      try {
        return Integer.valueOf(s.trim());
      } catch (NumberFormatException e) {
        return null;
      }
    }
    return null;
  }

  public static Boolean bool(Map<String, Object> o, String key) {
    Object v = o.get(key);
    if (v instanceof Boolean b) return b;
    if (v instanceof String s) {
      if ("true".equalsIgnoreCase(s.trim())) return Boolean.TRUE;
      if ("false".equalsIgnoreCase(s.trim())) return Boolean.FALSE;
    }
    return null;
  }

  /** A nested object, or an empty map when absent. */
  @SuppressWarnings("unchecked")
  public static Map<String, Object> child(Map<String, Object> o, String key) {
    return o.get(key) instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
  }

  /** The objects in an array field, skipping anything that is not an object. */
  @SuppressWarnings("unchecked")
  public static List<Map<String, Object>> objects(Map<String, Object> o, String key) {
    List<Map<String, Object>> out = new ArrayList<>();
    if (o.get(key) instanceof List<?> list) {
      for (Object item : list) {
        if (item instanceof Map<?, ?> m) out.add((Map<String, Object>) m);
      }
    }
    return List.copyOf(out);
  }
}
