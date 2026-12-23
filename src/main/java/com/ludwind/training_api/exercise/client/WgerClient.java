package com.ludwind.training_api.exercise.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.ludwind.training_api.exercise.record.WgerExercisePage;

@Component
public class WgerClient {
    private final RestClient restClient;

    public WgerClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public WgerExercisePage getExercises() {
        return restClient.get() // GET request
                .uri("/exerciseinfo/?format=json&limit=1000") // where (base URL comes from your config)
                .retrieve() // send it
                .body(WgerExercisePage.class); // turn the JSON into your record
    }
}
