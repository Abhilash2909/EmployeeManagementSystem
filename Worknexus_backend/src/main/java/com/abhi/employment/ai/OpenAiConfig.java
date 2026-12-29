package com.abhi.employment.ai;

import com.abhi.employment.ai.OpenAiClient.Provider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

@Configuration
class OpenAiConfig {
    @Bean
    RestClient openAiTransport(RestClient.Builder builder, @Value("${worknexus.ai.timeout-seconds:45}") int seconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10000);
        factory.setReadTimeout(Math.multiplyExact(seconds, 1000));
        return builder.requestFactory(factory).build();
    }

    @Bean
    OpenAiClient openAiClient(RestClient openAiTransport, ObjectMapper mapper,
                              @Value("${worknexus.ai.provider:groq}") String setting,
                              @Value("${openai.api-key:}") String openAiKey,
                              @Value("${openai.model:gpt-5.4-mini}") String openAiModel,
                              @Value("${groq.api-key:}") String groqKey,
                              @Value("${groq.model:openai/gpt-oss-20b}") String groqModel) {
        Provider provider = Provider.fromSetting(setting);
        return switch (provider) {
            case OPENAI -> new OpenAiClient(openAiTransport, mapper, provider, openAiKey, openAiModel);
            case GROQ -> new OpenAiClient(openAiTransport, mapper, provider, groqKey, groqModel);
        };
    }
}
