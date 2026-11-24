package com.trovanahub.gwena.api.config;

import jakarta.validation.constraints.NotNull;
import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * AfyaLink connection settings. Client credentials are NOT configured here: they come from the
 * vault through a TokenProvider adapter (Phase 1).
 *
 * @param baseUrl AfyaLink gateway base URL. Local dev points at tools/mock-afyalink.
 */
@Validated
@ConfigurationProperties("gwena.afyalink")
public record AfyaLinkProperties(@NotNull URI baseUrl) {}
