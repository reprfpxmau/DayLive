package com.aidiary.config;

import io.netty.channel.ChannelOption;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.netty.http.client.HttpClient;
import java.time.Duration;

/**
 * 微信配置类
 * */
@Data
@Configuration
@ConfigurationProperties(prefix = "wx.mini")
public class WechatConfig {

    private String appId;
    private String secret;

    @Bean
    public WebClient wechatWebClient(){
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 5000)
                .responseTimeout(Duration.ofSeconds(120));
        return WebClient.builder()
                .baseUrl("https://api.weixin.qq.com")
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();
    }
}
