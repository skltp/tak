/*
 * Copyright © 2014-2026 Inera.
 * Copyright owner URL: https://www.inera.se/
 * SKLTP overview page: https://inera.atlassian.net/wiki/spaces/SKLTP/overview
 * This library is free software under the GNU Lesser General Public License v2.1 or later.
 * Please refer to the full license files at the project root.
 */
package se.skltp.tak.web.configuration;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import se.skltp.tak.web.client.AaaClient;

@Configuration(proxyBeanMethods = false)
@Conditional(AaaEnabledCondition.class)
public class AaaClientConfig {
    @Bean
    AaaClient aaaClient(RestClient.Builder builder, AaaConfig aaaConfig,
                        ObjectProvider<ClientHttpRequestFactoryBuilder<?>> requestFactoryBuilder,
                        ObjectProvider<HttpClientSettings> httpClientSettings) {
        // Start from the application-wide HTTP client settings and only override the AAA timeouts.
        HttpClientSettings settings = httpClientSettings.getIfAvailable(HttpClientSettings::defaults)
                .withTimeouts(aaaConfig.getConnectTimeout(), aaaConfig.getReadTimeout());
        RestClient restClient = builder
                .baseUrl(aaaConfig.getUrl())
                .requestFactory(requestFactoryBuilder.getIfAvailable(ClientHttpRequestFactoryBuilder::detect).build(settings))
                .build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build().createClient(AaaClient.class);
    }
}
