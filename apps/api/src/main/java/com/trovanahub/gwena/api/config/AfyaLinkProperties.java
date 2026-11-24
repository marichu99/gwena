package com.trovanahub.gwena.api.config;

import jakarta.validation.constraints.NotNull;
import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * AfyaLink connection settings. Client credentials are NOT configured here: see {@link
 * AfyaLinkClientProperties}.
 *
 * @param baseUrl AfyaLink API base URL, e.g. DHA's UAT {@code
 *     https://ilm-dev.dha.go.ke/uat-middleware/api/v1}. Local dev points at tools/mock-afyalink.
 */
@Validated
@ConfigurationProperties("gwena.afyalink")
public record AfyaLinkProperties(@NotNull URI baseUrl) {}
