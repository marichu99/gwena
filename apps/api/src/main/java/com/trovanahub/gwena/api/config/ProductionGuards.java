package com.trovanahub.gwena.api.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

/** Refuses to start in production with settings that are only acceptable in development. */
@Component
public class ProductionGuards implements InitializingBean {

  private final Environment environment;
  private final AfyaLinkProperties afyaLink;

  public ProductionGuards(Environment environment, AfyaLinkProperties afyaLink) {
    this.environment = environment;
    this.afyaLink = afyaLink;
  }

  @Override
  public void afterPropertiesSet() {
    check(environment.acceptsProfiles(Profiles.of("prod")), afyaLink);
  }

  static void check(boolean production, AfyaLinkProperties afyaLink) {
    if (production && !"https".equalsIgnoreCase(afyaLink.baseUrl().getScheme())) {
      // Name the setting, never echo its value.
      throw new IllegalStateException("gwena.afyalink.base-url must use https in production");
    }
  }
}
