/*
 * Copyright © 2014-2026 Inera.
 * Copyright owner URL: https://www.inera.se/
 * SKLTP overview page: https://inera.atlassian.net/wiki/spaces/SKLTP/overview
 * This library is free software under the GNU Lesser General Public License v2.1 or later.
 * Please refer to the full license files at the project root.
 */
package se.skltp.tak.monitor;

import io.kubernetes.client.openapi.apis.CoreV1Api;
import io.kubernetes.client.util.Config;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.event.EventListener;
import org.springframework.core.SpringVersion;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.io.IOException;

@SpringBootApplication
@EnableScheduling
@ComponentScan("se.skltp.tak.*")
@EntityScan("se.skltp.tak.*")
public class TakMonitorApplication extends SpringBootServletInitializer {
  private static final Logger log = LoggerFactory.getLogger(TakMonitorApplication.class);

  public static void main(String[] args) {
    SpringApplication.run(TakMonitorApplication.class, args);
  }

  /** This Bean only activates if the use-pod-lookup property is set.
   *  Same as the K8sApiService service-class.
   */
  @Bean
  @ConditionalOnProperty(value = "tak.monitor.reset.use-pod-lookup", havingValue = "true")
  CoreV1Api coreV1Api() throws IOException {
    return new CoreV1Api(Config.defaultClient());
  }

  @EventListener(ApplicationStartedEvent.class)
  void springLogger() {
    log.info("Application Launching with Spring Boot v{}, Spring v{}",
            SpringBootVersion.getVersion(),
            SpringVersion.getVersion());
  }
}
