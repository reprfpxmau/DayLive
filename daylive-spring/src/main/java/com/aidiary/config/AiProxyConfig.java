package com.aidiary.config;

import io.netty.channel.ChannelOption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.netty.http.client.HttpClient;
import java.time.Duration;

@Configuration
public class AiProxyConfig {

    @Value("${ai.proxy.base-url:http://localhost:8081}")
    private String aiProxyBaseUrl;

    @Value("${ai.proxy.api-key:dev-key-123}")
    private String aiProxyApiKey;

    @Value("${ai.proxy.read-timeout:310s}")
    private Duration responseTimeout;
    @Bean
    public WebClient aiWebClient() {

        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 5000)
                .responseTimeout(Duration.ofSeconds(310)); // 310s超时

        return WebClient.builder()
                .baseUrl(aiProxyBaseUrl)
                .defaultHeader("X-Internal-Key", aiProxyApiKey)
                .defaultHeader("Content-Type", "application/json")
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(4 * 1024 * 1024))
                .build();
    }
}
