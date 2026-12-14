package com.spring.config;

import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * The Pinecone client brings OkHttp, so Spring Boot uses OkHttp for every RestClient,
 * with its default 10 second read timeout. A local Ollama model can take longer than that
 * (cold start, slow CPU generation), so give Ollama calls up to 120 seconds to answer.
 */
@Configuration
public class HttpTimeoutConfig {

    @Bean
    public RestClientCustomizer longReadTimeout() {
        return builder -> builder.requestFactory(
                ClientHttpRequestFactories.get(
                        ClientHttpRequestFactorySettings.DEFAULTS
                                .withConnectTimeout(Duration.ofSeconds(10))
                                .withReadTimeout(Duration.ofSeconds(120))));
    }
}
