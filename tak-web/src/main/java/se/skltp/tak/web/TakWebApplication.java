/*
 * Copyright © 2014-2026 Inera.
 * Copyright owner URL: https://www.inera.se/
 * SKLTP overview page: https://inera.atlassian.net/wiki/spaces/SKLTP/overview
 * This library is free software under the GNU Lesser General Public License v2.1 or later.
 * Please refer to the full license files at the project root.
 */
package se.skltp.tak.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.session.autoconfigure.SessionAutoConfiguration;
import org.springframework.boot.session.jdbc.autoconfigure.JdbcSessionAutoConfiguration;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.event.EventListener;
import org.springframework.core.SpringVersion;
import se.skltp.tak.web.service.ConfigurationService;

import java.io.IOException;

@SpringBootApplication(exclude = {SessionAutoConfiguration.class, JdbcSessionAutoConfiguration.class}) // Configuring this manually in JdbcConfig instead
@EnableFeignClients
@EntityScan("se.skltp.tak.*")
public class TakWebApplication {
	private static final Logger log = LoggerFactory.getLogger(TakWebApplication.class);

	public static void main(String[] args) {
		SpringApplication.run(TakWebApplication.class, args);
	}

	ConfigurationService configurationService;

	@Autowired
	public TakWebApplication(ConfigurationService configurationService) {
		this.configurationService = configurationService;
	}

	@EventListener(ApplicationReadyEvent.class)
	public void addCustomConfiguration() {
		try {
			configurationService.init();
		}
		catch (IOException e) {
			log.error("Failed to load configuration: {}", e.getMessage());
		}
	}

	/**
	 * This function exists specifically to do some simple logging of what Spring Boot and Spring Framework versions
	 * are being used in the application. When the Spring Boot banner is hidden in an app, this is otherwise only done
	 * through a debug-level log-entry from Spring Boot. This function thus helps make clear versions through logging,
	 * as the application undergoes normal lifecycle upgrades.
	 */
	@EventListener(ApplicationStartedEvent.class)
	void springLogger() {
		final Logger logVersion = LoggerFactory.getLogger(TakWebApplication.class);
		logVersion.info("Application Launching with Spring Boot v{}, Spring v{}",
				SpringBootVersion.getVersion(),
				SpringVersion.getVersion());
	}
}
