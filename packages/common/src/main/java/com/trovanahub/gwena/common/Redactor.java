package com.trovanahub.gwena.common;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * PII/PHI redaction for logs, error messages and audit "detail" fields.
 *
 * <p>Two layers:
 *
 * <ol>
 *   <li>Key-based: any map entry whose key looks sensitive is replaced outright.
 *   <li>Pattern-based: free text is scanned for identifiers (Kenyan phone numbers, emails, long digit
 *       runs such as national ID / SHA numbers, bearer tokens).
 * </ol>
 *
 * <p>This is defence in depth. Code should still avoid putting PHI in log messages.
 */
public final class Redactor {

  public static final String REDACTED = "[REDACTED]";

  private static final List<Pattern> SENSITIVE_KEYS =
      List.of(
          Pattern.compile("(?i).*name$"), // firstName, lastName, fullName, middle_name, name
          Pattern.compile("(?i).*national.?id.*"),
          Pattern.compile("(?i)^id.?(number|no)$"),
          Pattern.compile("(?i).*identification.*"),
          Pattern.compile("(?i).*passport.*"),
          Pattern.compile("(?i).*birth.?cert.*"),
          Pattern.compile("(?i)^(dob|date.?of.?birth|birth.?date)$"),
          Pattern.compile("(?i).*(phone|msisdn|mobile).*"),
          Pattern.compile("(?i).*e.?mail.*"),
          Pattern.compile("(?i).*address.*"),
          Pattern.compile("(?i)^(pin|password|passcode|secret|otp)$"),
          Pattern.compile("(?i).*token.*"),
          Pattern.compile("(?i).*authorization.*"),
          Pattern.compile("(?i).*api.?key.*"),
          Pattern.compile("(?i).*client.?secret.*"),
          Pattern.compile("(?i).*private.?key.*"),
          Pattern.compile("(?i)(.*cr.?id.*|.*client.?registry.?id.*|^upi$)"),
          Pattern.compile("(?i).*sha.?(number|no|id).*"),
          Pattern.compile("(?i).*diagnos.*"),
          Pattern.compile("(?i)(.*clinical.?notes?.*|^notes?$)"));

  /** Keys that match a sensitive pattern but are known-safe operational metadata. */
  private static final Set<String> SAFE_KEYS =
      Set.of("facilityName", "hostname", "pathname", "eventName", "queueName", "jobName", "tenantName", "loggerName", "threadName");

  private record Rule(Pattern pattern, String replacement) {}

  private static final List<Rule> TEXT_RULES =
      List.of(
          new Rule(Pattern.compile("Bearer\\s+[A-Za-z0-9\\-._~+/]+=*"), "Bearer " + REDACTED),
          new Rule(Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"), "[EMAIL]"),
          // Kenyan mobile numbers: +2547XXXXXXXX, 2541XXXXXXXX, 07XXXXXXXX, 01XXXXXXXX
          new Rule(Pattern.compile("(?:\\+?254|\\b0)[17]\\d{8}\\b"), "[PHONE]"),
          // Client Registry / SHA numbers and household numbers (Kenya Core IG: CR|HH + 13 digits + -seq).
          // Needed because \b\d{6,}\b does not match digits glued to letters.
          new Rule(Pattern.compile("(?i)\\b(?:CR|HH)\\d{6,}(?:-\\d+)?\\b"), "[ID]"),
          // Any run of 6+ digits (national ID, birth cert, SHA/CR numbers, card numbers), except the
          // middle part of a facility registry code (FID-NN-NNNNNN-N), which is not personal data.
          new Rule(Pattern.compile("(?<!FID-\\d{2}-)\\b\\d{6,}\\b"), "[ID]"));

  private static final int MAX_DEPTH = 12;

  private Redactor() {}

  public static boolean isSensitiveKey(String key) {
    if (key == null || SAFE_KEYS.contains(key)) {
      return false;
    }
    return SENSITIVE_KEYS.stream().anyMatch(p -> p.matcher(key).matches());
  }

  public static String redactText(String input) {
    if (input == null || input.isEmpty()) {
      return input;
    }
    String out = input;
    for (Rule rule : TEXT_RULES) {
      out = rule.pattern().matcher(out).replaceAll(rule.replacement());
    }
    return out;
  }

  /**
   * Deep-redacts maps, collections, strings and throwables. Returns new structures and never mutates
   * the input. Handles cycles and caps depth so a hostile payload cannot blow the stack.
   */
  public static Object redact(Object value) {
    return walk(value, 0, new IdentityHashMap<>());
  }

  @SuppressWarnings("unchecked")
  public static Map<String, Object> redactMap(Map<String, ?> map) {
    return (Map<String, Object>) redact(map);
  }

  private static Object walk(Object v, int depth, IdentityHashMap<Object, Boolean> seen) {
    if (v == null) {
      return null;
    }
    if (v instanceof CharSequence s) {
      return redactText(s.toString());
    }
    if (v instanceof Number || v instanceof Boolean || v instanceof Enum<?> || v instanceof java.time.temporal.Temporal) {
      return v;
    }
    if (depth > MAX_DEPTH) {
      return "[TRUNCATED]";
    }
    if (seen.put(v, Boolean.TRUE) != null) {
      return "[CIRCULAR]";
    }
    if (v instanceof Throwable t) {
      Map<String, Object> err = new LinkedHashMap<>();
      err.put("type", t.getClass().getName());
      err.put("message", redactText(t.getMessage()));
      return err;
    }
    if (v instanceof Map<?, ?> m) {
      Map<String, Object> out = new LinkedHashMap<>();
      m.forEach(
          (k, val) -> {
            String key = String.valueOf(k);
            out.put(key, isSensitiveKey(key) && val != null ? REDACTED : walk(val, depth + 1, seen));
          });
      return out;
    }
    if (v instanceof Collection<?> c) {
      List<Object> out = new ArrayList<>(c.size());
      c.forEach(item -> out.add(walk(item, depth + 1, seen)));
      return out;
    }
    // Unknown object types: their toString() may embed PHI, so scan it as text.
    return redactText(v.toString());
  }
}
