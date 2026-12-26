package com.abhi.employment.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

@Configuration
class OpenAiConfig {
    @Bean
    RestClient openAiTransport(RestClient.Builder builder, @Value("${openai.timeout-seconds:45}") int seconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10000);
        factory.setReadTimeout(Math.multiplyExact(seconds, 1000));
        return builder.requestFactory(factory).build();
    }
}
