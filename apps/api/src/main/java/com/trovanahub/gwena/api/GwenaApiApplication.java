package com.trovanahub.gwena.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class GwenaApiApplication {

  public static void main(String[] args) {
    SpringApplication.run(GwenaApiApplication.class, args);
  }
}
