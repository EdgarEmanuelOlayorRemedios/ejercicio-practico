package com.transport.order.common.config;

import com.transport.order.client.BearerTokenRelayInterceptor;
import com.transport.order.client.DriverClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.time.Duration;

@Configuration
public class DriverClientConfig {

    @Bean
    RestClient driverRestClient(
            RestClient.Builder builder,
            @Value("${clients.driver.url}") String url
    ) {

        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(1));
        requestFactory.setReadTimeout(Duration.ofSeconds(2));

        return builder.baseUrl(url)
                .requestFactory(requestFactory)
                .requestInterceptor(new BearerTokenRelayInterceptor())
                .build();
    }

    @Bean
    public DriverClient driverClient(RestClient driverRestClient) {
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(driverRestClient))
                .build()
                .createClient(DriverClient.class);
    }
}
