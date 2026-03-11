package com.identity.identityservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * Application configuration beans.
 */
@Configuration
public class AppConfig {

    /**
     * Creates a shared {@link RestTemplate} bean used by all downstream clients.
     *
     * @return configured RestTemplate instance
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
