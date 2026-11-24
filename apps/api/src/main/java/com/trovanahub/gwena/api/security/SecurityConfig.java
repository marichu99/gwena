package com.trovanahub.gwena.api.security;

import com.trovanahub.gwena.common.Role;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Staff sessions for the web app (SEC-04). Deny by default: only the health probes and the sign-in
 * endpoint are open, and each API area names the roles that may use it (docs/certification/security.md
 * permission matrix).
 *
 * <p>The session is a server-side session behind an HttpOnly, SameSite=Strict cookie. CSRF uses the
 * double-submit cookie: the web app copies the {@code XSRF-TOKEN} cookie into the {@code X-XSRF-TOKEN}
 * header.
 */
@Configuration
public class SecurityConfig {

  /** Anyone who may search the registry: every role except ADMIN, which has no patient access. */
  private static final String[] PATIENT_SEARCH = {
    Role.RECORDS_OFFICER.name(), Role.CLINICIAN.name(), Role.PHARMACIST.name(), Role.LAB.name(),
    Role.CASHIER.name(), Role.CLAIMS_OFFICER.name()
  };

  private static final String[] ELIGIBILITY = {
    Role.RECORDS_OFFICER.name(), Role.CASHIER.name(), Role.CLAIMS_OFFICER.name()
  };

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http, SecurityContextRepository contexts, CsrfTokenRepository csrf) throws Exception {
    return http.authorizeHttpRequests(auth -> auth
            .requestMatchers("/actuator/health/liveness", "/actuator/health/readiness").permitAll()
            .requestMatchers("/api/session").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/patients/search").hasAnyRole(PATIENT_SEARCH)
            .requestMatchers(HttpMethod.POST, "/api/patients/eligibility").hasAnyRole(ELIGIBILITY)
            .anyRequest().denyAll())
        .securityContext(c -> c.securityContextRepository(contexts))
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
        .csrf(c -> c.csrfTokenRepository(csrf).csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
        .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
        .exceptionHandling(e -> e
            .authenticationEntryPoint((req, res, ex) -> code(res, HttpStatus.UNAUTHORIZED, "SIGNED_OUT"))
            .accessDeniedHandler((req, res, ex) -> code(res, HttpStatus.FORBIDDEN, "FORBIDDEN")))
        .httpBasic(b -> b.disable())
        .formLogin(f -> f.disable())
        .logout(l -> l.disable())
        .requestCache(r -> r.disable())
        .build();
  }

  /** The same {"error": CODE} body as ApiErrors, so the web app reads one shape. */
  private static void code(HttpServletResponse res, HttpStatus status, String code) throws IOException {
    res.setStatus(status.value());
    res.setContentType("application/json");
    res.getWriter().write("{\"error\":\"" + code + "\"}");
  }

  @Bean
  SecurityContextRepository securityContextRepository() {
    return new HttpSessionSecurityContextRepository();
  }

  @Bean
  CsrfTokenRepository csrfTokenRepository() {
    CookieCsrfTokenRepository repo = CookieCsrfTokenRepository.withHttpOnlyFalse();
    repo.setCookieCustomizer(c -> c.sameSite("Strict").path("/"));
    return repo;
  }

  /** bcrypt by default; the {id} prefix lets the algorithm change later without a data migration. */
  @Bean
  PasswordEncoder passwordEncoder() {
    return PasswordEncoderFactories.createDelegatingPasswordEncoder();
  }

  @Bean
  AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder encoder) {
    DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
    provider.setPasswordEncoder(encoder);
    return new ProviderManager(provider);
  }

  /** Loads the deferred CSRF token on every request so the cookie is always set for the web app. */
  static final class CsrfCookieFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
        throws ServletException, IOException {
      CsrfToken token = (CsrfToken) req.getAttribute(CsrfToken.class.getName());
      if (token != null) token.getToken();
      chain.doFilter(req, res);
    }
  }
}
