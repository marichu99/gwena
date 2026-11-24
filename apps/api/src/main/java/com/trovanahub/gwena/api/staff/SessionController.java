package com.trovanahub.gwena.api.staff;

import com.trovanahub.gwena.common.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Staff sign-in with a server-side session (SEC-04). */
@RestController
@RequestMapping("/api/session")
public class SessionController {

  private static final Logger log = LoggerFactory.getLogger(SessionController.class);

  public record SignIn(String username, String password) {
    @Override
    public String toString() {
      return "SignIn[hidden]";
    }
  }

  public record FacilityView(String registryCode, String displayName) {}

  public record Me(String username, List<Role> roles, FacilityView facility) {
    static Me of(StaffUser u) {
      var f = u.facility();
      return new Me(
          u.getUsername(),
          u.roles().stream().sorted().toList(),
          f == null ? null : new FacilityView(f.registryCode(), f.displayName()));
    }
  }

  private final AuthenticationManager authentication;
  private final SecurityContextRepository contexts;
  private final CsrfTokenRepository csrf;

  public SessionController(
      AuthenticationManager authentication, SecurityContextRepository contexts, CsrfTokenRepository csrf) {
    this.authentication = authentication;
    this.contexts = contexts;
    this.csrf = csrf;
  }

  @GetMapping
  public ResponseEntity<?> me(@AuthenticationPrincipal StaffUser user) {
    return user == null
        ? ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "SIGNED_OUT"))
        : ResponseEntity.ok(Me.of(user));
  }

  @PostMapping
  public ResponseEntity<?> signIn(@RequestBody SignIn body, HttpServletRequest req, HttpServletResponse res) {
    Authentication result;
    try {
      result = authentication.authenticate(
          UsernamePasswordAuthenticationToken.unauthenticated(body.username(), body.password()));
    } catch (AuthenticationException e) {
      // One answer for unknown user, wrong password and disabled account.
      // TODO(phase-2): lockout after repeated failures, and MFA for admins (SEC-05).
      log.info("Sign-in refused ({})", e.getClass().getSimpleName());
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "INVALID_CREDENTIALS"));
    }
    // New session id and new CSRF token on sign-in (session fixation, token reuse).
    if (req.getSession(false) != null) req.changeSessionId();
    rotateCsrf(req, res);
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(result);
    SecurityContextHolder.setContext(context);
    contexts.saveContext(context, req, res);
    StaffUser user = (StaffUser) result.getPrincipal();
    log.info("Signed in user {}", user.userId());
    return ResponseEntity.ok(Me.of(user));
  }

  /** A new CSRF cookie whenever the session changes (the old one is overwritten in the browser). */
  private void rotateCsrf(HttpServletRequest req, HttpServletResponse res) {
    csrf.saveToken(csrf.generateToken(req), req, res);
  }

  @DeleteMapping
  public ResponseEntity<Void> signOut(HttpServletRequest req, HttpServletResponse res) {
    HttpSession session = req.getSession(false);
    if (session != null) session.invalidate();
    SecurityContextHolder.clearContext();
    rotateCsrf(req, res);
    return ResponseEntity.noContent().build();
  }
}
