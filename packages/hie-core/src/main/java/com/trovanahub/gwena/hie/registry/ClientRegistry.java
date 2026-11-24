package com.trovanahub.gwena.hie.registry;

import com.trovanahub.gwena.hie.HieErrorKind;
import com.trovanahub.gwena.hie.HieException;
import com.trovanahub.gwena.hie.afyalink.AfyaLinkHttp;
import com.trovanahub.gwena.hie.afyalink.CallContext;
import com.trovanahub.gwena.hie.afyalink.Facility;
import com.trovanahub.gwena.hie.afyalink.JsonFields;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Client Registry lookups (CR-01), from docs/dha/afyalink-public-api.md §3. */
public final class ClientRegistry {

  static final String PATIENTS = "/patients";

  private final AfyaLinkHttp http;

  public ClientRegistry(AfyaLinkHttp http) {
    this.http = http;
  }

  /**
   * Looks a patient up by one identifier. AfyaLink documents lookup by identifier only, not by name,
   * date of birth or phone (OQ-CR-01).
   *
   * <p>TODO(DHA-SPEC): the no-match response is not documented (OQ-CR-02). A 404, an empty body or a
   * body without {@code id} is treated as no match.
   */
  public Optional<RegistryPatient> findPatient(
      IdentificationType type, String number, Facility facility, CallContext ctx) {
    Map<String, String> query = new LinkedHashMap<>();
    query.put("identification_number", IdentificationType.requireNumber(number));
    query.put("identification_type", type.wireValue());
    Object body;
    try {
      body = http.get("cr.search", PATIENTS, query, facility, ctx);
    } catch (HieException e) {
      if (e.kind() == HieErrorKind.NOT_FOUND) return Optional.empty();
      throw e;
    }
    if (body == null) return Optional.empty();
    Map<String, Object> o = JsonFields.object(body, "cr.search");
    String id = JsonFields.string(o, "id");
    if (id == null || id.isBlank()) return Optional.empty();
    return Optional.of(new RegistryPatient(
        id,
        JsonFields.string(o, "first_name"),
        JsonFields.string(o, "middle_name"),
        JsonFields.string(o, "last_name"),
        JsonFields.string(o, "gender"),
        JsonFields.string(o, "date_of_birth"),
        JsonFields.string(o, "deceased_datetime"),
        JsonFields.string(o, "phone"),
        JsonFields.string(o, "identification_number"),
        JsonFields.string(o, "identification_type"),
        JsonFields.objects(o, "other_identifications").stream()
            .map(i -> new RegistryPatient.Identification(
                JsonFields.string(i, "identification_number"), JsonFields.string(i, "identification_type")))
            .toList()));
  }
}
