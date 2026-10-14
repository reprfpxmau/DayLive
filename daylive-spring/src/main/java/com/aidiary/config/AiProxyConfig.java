package com.aidiary.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class AiProxyConfig {

    @Value("${ai.proxy.base-url:http://localhost:8081}")
    private String aiProxyBaseUrl;

    @Value("${ai.proxy.api-key:dev-key-123}")
    private String aiProxyApiKey;

    @Bean
    public WebClient aiWebClient() {

        return WebClient.builder()
                .baseUrl(aiProxyBaseUrl)
                .defaultHeader("X-Internal-Key",aiProxyApiKey)
                .defaultHeader( "Content-Type" , "application/json" )
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(4 * 1024 * 1024))
                .build();
    }
}
