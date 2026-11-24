package com.trovanahub.gwena.api.patients;

import com.trovanahub.gwena.hie.HieException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Stable error codes for the web app. Bodies carry a code only: never a message that could include
 * patient data or AfyaLink internals.
 */
@RestControllerAdvice
public class ApiErrors {

  private static final Logger log = LoggerFactory.getLogger(ApiErrors.class);

  @ExceptionHandler(HieException.class)
  ResponseEntity<Map<String, String>> hie(HieException e) {
    log.warn("AfyaLink call failed: {} (HTTP {})", e.kind(), e.httpStatus().map(String::valueOf).orElse("none"));
    return switch (e.kind()) {
      case TRANSPORT, UNAVAILABLE, RATE_LIMITED -> body(HttpStatus.SERVICE_UNAVAILABLE, "HIE_UNAVAILABLE");
      case AUTH -> body(HttpStatus.BAD_GATEWAY, "HIE_AUTH"); // GWENA's own credentials were refused
      case VALIDATION -> body(HttpStatus.BAD_GATEWAY, "HIE_REJECTED");
      case NOT_FOUND -> body(HttpStatus.NOT_FOUND, "NOT_FOUND");
      case CONFLICT, UNKNOWN -> body(HttpStatus.BAD_GATEWAY, "HIE_ERROR");
    };
  }

  @ExceptionHandler({IllegalArgumentException.class, HttpMessageNotReadableException.class})
  ResponseEntity<Map<String, String>> badRequest(Exception e) {
    return body(HttpStatus.BAD_REQUEST, "INVALID_REQUEST");
  }

  @ExceptionHandler(PatientLookupController.NoFacilityException.class)
  ResponseEntity<Map<String, String>> noFacility() {
    return body(HttpStatus.CONFLICT, "NO_FACILITY");
  }

  private static ResponseEntity<Map<String, String>> body(HttpStatus status, String code) {
    return ResponseEntity.status(status).body(Map.of("error", code));
  }

}
