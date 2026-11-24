package com.trovanahub.gwena.api.staff;

import java.util.UUID;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Which tenant sign-ins belong to.
 *
 * <p>An on-prem install serves one tenant, set here. TODO(saas): resolve the tenant per request (for
 * example from the host name) before GWENA hosts several tenants in one deployment.
 *
 * @param tenantId null means no tenant is configured, and every sign-in fails
 */
@ConfigurationProperties("gwena.tenancy")
public record TenancyProperties(UUID tenantId) {}
