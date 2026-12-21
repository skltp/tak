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
import org.mockito.ArgumentCaptor;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import se.skltp.tak.web.configuration.AaaClientConfig;
import se.skltp.tak.web.configuration.AaaConfig;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies that the AAA integration is only enabled when {@code aaa.url} has a non-blank value, and
 * that the client uses the configured AAA timeouts.
 */
class AaaClientTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    ConfigurationPropertiesAutoConfiguration.class, RestClientAutoConfiguration.class))
            .withUserConfiguration(AaaConfig.class, AaaClientConfig.class);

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

    @ParameterizedTest
    @ValueSource(strings = {"", "aaa.connect-timeout=2s,aaa.read-timeout=45s"})
    void testClientUsesConfiguredTimeouts(String timeoutProperties) {
        boolean defaults = timeoutProperties.isEmpty();
        Duration expectedConnect = defaults ? Duration.ofSeconds(5) : Duration.ofSeconds(2);
        Duration expectedRead = defaults ? Duration.ofSeconds(30) : Duration.ofSeconds(45);

        ClientHttpRequestFactoryBuilder<?> factoryBuilder = mock(ClientHttpRequestFactoryBuilder.class);
        when(factoryBuilder.build(any())).thenAnswer(invocation -> new SimpleClientHttpRequestFactory());

        contextRunner
                .withBean(ClientHttpRequestFactoryBuilder.class, () -> factoryBuilder)
                .withPropertyValues("aaa.url=https://aaa.example.com")
                .withPropertyValues(defaults ? new String[0] : timeoutProperties.split(","))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    context.getBean(AaaClient.class);

                    ArgumentCaptor<HttpClientSettings> settings = ArgumentCaptor.forClass(HttpClientSettings.class);
                    verify(factoryBuilder, atLeastOnce()).build(settings.capture());
                    assertThat(settings.getAllValues()).anySatisfy(s -> {
                        assertThat(s.connectTimeout()).isEqualTo(expectedConnect);
                        assertThat(s.readTimeout()).isEqualTo(expectedRead);
                    });
                });
    }
}


