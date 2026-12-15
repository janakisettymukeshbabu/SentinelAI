package com.sentinelai.backend.common.config;

import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.ByteArrayHttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClientCustomizer restClientCustomizer() {
        return restClientBuilder -> {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(Duration.ofSeconds(15));
            factory.setReadTimeout(Duration.ofSeconds(60));
            restClientBuilder.requestFactory(factory);

            // Configure ByteArrayHttpMessageConverter to support application/octet-stream and all media types
            ByteArrayHttpMessageConverter byteArrayConverter = new ByteArrayHttpMessageConverter();
            byteArrayConverter.setSupportedMediaTypes(Arrays.asList(
                    MediaType.APPLICATION_OCTET_STREAM,
                    MediaType.ALL,
                    MediaType.APPLICATION_JSON
            ));

            StringHttpMessageConverter stringConverter = new StringHttpMessageConverter(StandardCharsets.UTF_8);
            stringConverter.setSupportedMediaTypes(Arrays.asList(
                    MediaType.TEXT_PLAIN,
                    MediaType.TEXT_HTML,
                    MediaType.APPLICATION_JSON,
                    MediaType.APPLICATION_OCTET_STREAM,
                    MediaType.ALL
            ));

            restClientBuilder.messageConverters(converters -> {
                converters.add(0, byteArrayConverter);
                converters.add(1, stringConverter);
            });
        };
    }
}
