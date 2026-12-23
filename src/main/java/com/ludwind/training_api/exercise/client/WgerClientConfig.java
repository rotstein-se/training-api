package com.ludwind.training_api.exercise.client;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.web.client.RestClient;

@Configuration
public class WgerClientConfig {
    @Bean
    public RestClient wgerRestClient() {
        return RestClient.builder()
                .baseUrl("https://wger.de/api/v2")
                .build();
    }
}
