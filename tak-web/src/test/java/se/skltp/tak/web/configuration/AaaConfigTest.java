/*
 * Copyright © 2014-2026 Inera.
 * Copyright owner URL: https://www.inera.se/
 * SKLTP overview page: https://inera.atlassian.net/wiki/spaces/SKLTP/overview
 * This library is free software under the GNU Lesser General Public License v2.1 or later.
 * Please refer to the full license files at the project root.
 */
package se.skltp.tak.web.configuration;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("HttpUrlsUsage") // HTTP links used in test
class AaaConfigTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDownValidator() {
        validatorFactory.close();
    }

    @Test
    void testDefaults() {
        AaaConfig properties = new AaaConfig();

        assertEquals(20, properties.getMaxConcurrentRequests(), "Default number of parallel AAA requests");
        assertEquals("", properties.getUrl(), "URL defaults to empty, meaning the integration is disabled");
        assertEquals(Duration.ofSeconds(5), properties.getConnectTimeout(), "Default AAA connect timeout");
        assertEquals(Duration.ofSeconds(30), properties.getReadTimeout(), "Default AAA read timeout");
        assertTrue(validator.validate(properties).isEmpty(), "Defaults must be valid");
    }

    @ParameterizedTest
    @ValueSource(strings = {"PT0S", "-PT1S"})
    void testNonPositiveTimeoutsAreRejected(String invalidTimeout) {
        AaaConfig properties = new AaaConfig();
        properties.setConnectTimeout(Duration.parse(invalidTimeout));
        properties.setReadTimeout(Duration.parse(invalidTimeout));

        Set<String> messages = validator.validate(properties).stream()
                .map(ConstraintViolation::getMessage).collect(Collectors.toSet());

        assertEquals(Set.of("aaa.connectTimeout must be positive", "aaa.readTimeout must be positive"), messages);
    }

    @Test
    void testMissingTimeoutsAreRejected() {
        AaaConfig properties = new AaaConfig();
        properties.setConnectTimeout(null);
        properties.setReadTimeout(null);

        Set<String> messages = validator.validate(properties).stream()
                .map(ConstraintViolation::getMessage).collect(Collectors.toSet());

        assertEquals(Set.of("aaa.connectTimeout must be set", "aaa.readTimeout must be set"), messages);
    }

    @Test
    void testSettersRoundTrip() {
        AaaConfig properties = new AaaConfig();
        properties.setUrl("https://aaa.example.com/aaa");
        properties.setMaxConcurrentRequests(5);

        assertEquals("https://aaa.example.com/aaa", properties.getUrl());
        assertEquals(5, properties.getMaxConcurrentRequests());
        assertTrue(validator.validate(properties).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 20, 100})
    void testValidMaxConcurrentRequestsAccepted(int validConcurrency) {
        AaaConfig properties = new AaaConfig();
        properties.setMaxConcurrentRequests(validConcurrency);

        assertTrue(validator.validate(properties).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void testMaxConcurrentRequestsBelowOneIsRejected(int invalidConcurrency) {
        AaaConfig properties = new AaaConfig();
        properties.setMaxConcurrentRequests(invalidConcurrency);

        Set<ConstraintViolation<AaaConfig>> violations = validator.validate(properties);

        assertEquals(1, violations.size(), "Expected exactly one violation for " + invalidConcurrency);
        ConstraintViolation<AaaConfig> violation = violations.iterator().next();
        assertEquals("maxConcurrentRequests", violation.getPropertyPath().toString());
        assertEquals("aaa.maxConcurrentRequests must be at least 1", violation.getMessage());
    }

    @ParameterizedTest
    @ValueSource(ints = {101, 1000, Integer.MAX_VALUE})
    void testMaxConcurrentRequestsAboveHundredIsRejected(int invalidConcurrency) {
        AaaConfig properties = new AaaConfig();
        properties.setMaxConcurrentRequests(invalidConcurrency);

        Set<ConstraintViolation<AaaConfig>> violations = validator.validate(properties);

        assertEquals(1, violations.size(), "Expected exactly one violation for " + invalidConcurrency);
        ConstraintViolation<AaaConfig> violation = violations.iterator().next();
        assertEquals("maxConcurrentRequests", violation.getPropertyPath().toString());
        assertEquals("aaa.maxConcurrentRequests must be at most 100", violation.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "https://aaa.example.com",
            "https://aaa.example.com/aaa",
            "https://aaa.example.com:8443/aaa",
            "https://aaa.example.com:65535",
            "https://192.168.0.1:8443/aaa",
            "https://[2001:db8::1]:8443/aaa"
    })
    void testValidUrlAccepted(String validUrl) {
        AaaConfig properties = new AaaConfig();
        properties.setUrl(validUrl);

        assertTrue(validator.validate(properties).isEmpty(), "Expected no violation for '" + validUrl + "'");
    }

    @ParameterizedTest
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    void testBlankUrlIsNormalizedToEmptyAndAccepted(String blankUrl) {
        AaaConfig properties = new AaaConfig();
        properties.setUrl(blankUrl);

        assertEquals("", properties.getUrl(), "Blank URL must be normalized to empty, i.e. disabled");
        assertTrue(validator.validate(properties).isEmpty(), "Blank URL must disable the integration, not fail startup");
    }

    @Test
    void testNullUrlIsNormalizedToEmpty() {
        AaaConfig properties = new AaaConfig();
        properties.setUrl(null);

        assertEquals("", properties.getUrl());
        assertTrue(validator.validate(properties).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {" https://aaa.example.com", "https://aaa.example.com/aaa  "})
    void testSurroundingWhitespaceIsRejected(String paddedUrl) {
        AaaConfig properties = new AaaConfig();
        properties.setUrl(paddedUrl);

        assertEquals(paddedUrl, properties.getUrl(), "Non-blank values must be kept as configured");
        assertEquals(1, validator.validate(properties).size(), "Expected a violation for '" + paddedUrl + "'");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // Wrong or missing scheme
            "http://aaa.example.com/aaa",
            "aaa.example.com",
            "ftp://aaa.example.com",
            "Https://aaa.example.com",
            "/aaa",
            // Missing or malformed host
            "https://",
            "https://:80",
            "https:///aaa",
            "https:// aaa.example.com",
            "https://aaa.example.com/aa a",
            "https://aaa exempel.com",
            // Illegal port
            "https://aaa.example.com:port",
            "https://aaa.example.com:0",
            "https://aaa.example.com:65536",
            "https://aaa.example.com:999999",
            // User info must not be part of a service base URL
            "https://user:password@aaa.example.com",
            "https://user@aaa.example.com/aaa",
            // Query/fragment would break the URL the HTTP interface client builds from the base URL
            "https://aaa.example.com?x=1",
            "https://aaa.example.com:8443/aaa?x=1",
            "https://aaa.example.com#top",
            // Broken percent encoding
            "https://aaa.example.com/aaa%2",
            "https://aaa.example.com/%GG%00"
    })
    void testInvalidUrlIsRejected(String invalidUrl) {
        AaaConfig properties = new AaaConfig();
        properties.setUrl(invalidUrl);

        Set<ConstraintViolation<AaaConfig>> violations = validator.validate(properties);

        assertEquals(1, violations.size(), "Expected exactly one violation for '" + invalidUrl + "'");
        ConstraintViolation<AaaConfig> violation = violations.iterator().next();
        assertEquals("url", violation.getPropertyPath().toString());
        assertEquals("aaa.url must be empty or a valid https URL", violation.getMessage());
    }
}


