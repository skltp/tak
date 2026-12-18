/*
 * Copyright © 2014-2026 Inera.
 * Copyright owner URL: https://www.inera.se/
 * SKLTP overview page: https://inera.atlassian.net/wiki/spaces/SKLTP/overview
 * This library is free software under the GNU Lesser General Public License v2.1 or later.
 * Please refer to the full license files at the project root.
 */
package se.skltp.tak.web.client;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import se.skltp.tak.web.configuration.AaaClientConfig;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that the AAA integration is only enabled when {@code aaa.url} has a non-blank value.
 */
class AaaClientTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(RestClientAutoConfiguration.class))
            .withUserConfiguration(AaaClientConfig.class);

    @Test
    void testClientNotCreatedWhenUrlPropertyIsMissing() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).doesNotHaveBean(AaaClient.class);
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   "})
    void testClientNotCreatedWhenUrlPropertyIsBlank(String blankUrl) {
        contextRunner
                .withPropertyValues("aaa.url=" + blankUrl)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(AaaClient.class);
                });
    }

    @Test
    void testClientCreatedWhenUrlPropertyIsSet() {
        contextRunner
                .withPropertyValues("aaa.url=https://aaa.example.com")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(AaaClient.class);
                });
    }
}


