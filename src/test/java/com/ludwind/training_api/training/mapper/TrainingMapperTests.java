package com.ludwind.training_api.training.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ludwind.training_api.training.dto.TrainingRequest;
import com.ludwind.training_api.training.dto.TrainingResponse;
import com.ludwind.training_api.training.entity.Training;

class TrainingMapperTests {
    private final TrainingMapper trainingMapper = new TrainingMapper();

    @Test
    void mapsReadinessAndFatigueScoresToEntityAndResponse() {
        TrainingRequest request = new TrainingRequest();
        request.setDate(LocalDate.of(2026, 12, 20));
        request.setSets(List.of());
        request.setReadinessScore(2);
        request.setFatigueScore(4);
        request.setDeload(true);

        Training entity = trainingMapper.toEntity(request);
        TrainingResponse response = trainingMapper.toResponse(entity);

        assertEquals(2, entity.getReadinessScore());
        assertEquals(4, entity.getFatigueScore());
        assertTrue(entity.isDeload());
        assertEquals(2, response.getReadinessScore());
        assertEquals(4, response.getFatigueScore());
    }
}
