package com.ludwind.training_api.exercise.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ExerciseMetadataResponseTests {
    @Test
    void derivesChestMetadataAndEquipment() {
        ExerciseMetadataResponse metadata = ExerciseMetadataResponse.fromWger(
                10L, "Dumbbell Bench Press", "Chest");

        assertEquals("HORIZONTAL_PUSH", metadata.movementPattern());
        assertEquals("CHEST", metadata.primaryMuscles().getFirst());
        assertEquals("DUMBBELL", metadata.equipment().getFirst());
        assertTrue(metadata.substitutions().contains("Chest press"));
    }

    @Test
    void derivesBackPullMetadata() {
        ExerciseMetadataResponse metadata = ExerciseMetadataResponse.fromWger(
                11L, "Cable Row", "Back");

        assertEquals("HORIZONTAL_PULL", metadata.movementPattern());
        assertEquals("CABLE", metadata.equipment().getFirst());
    }
}
