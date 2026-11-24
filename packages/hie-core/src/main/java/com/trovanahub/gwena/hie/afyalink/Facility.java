package com.trovanahub.gwena.hie.afyalink;

/**
 * The facility an AfyaLink call is made for. With a service-account (multitenant) token it is sent
 * on every request as the {@code X-Facility-Id} / {@code X-Facility-Id-Type} header pair; DHA only
 * accepts the pair together (docs/dha/afyalink-public-api.md §2).
 *
 * <p>It must come from the authenticated tenant, never from request input.
 *
 * @param id the facility's registry identifier, e.g. {@code FID-47-115307-8}
 * @param idType currently only {@code fr-code}
 */
public record Facility(String id, String idType) {

  public static final String ID_HEADER = "X-Facility-Id";
  public static final String ID_TYPE_HEADER = "X-Facility-Id-Type";
  public static final String FR_CODE = "fr-code";

  public Facility {
    requireHeaderSafe(id, "id");
    requireHeaderSafe(idType, "idType");
  }

  public static Facility frCode(String id) {
    return new Facility(id, FR_CODE);
  }

  private static void requireHeaderSafe(String value, String name) {
    if (value == null || value.isBlank() || value.length() > 64) {
      throw new IllegalArgumentException("facility " + name + " must be 1 to 64 characters");
    }
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (c < 0x21 || c > 0x7e) {
        throw new IllegalArgumentException("facility " + name + " must be printable ASCII without spaces");
      }
    }
  }
}
