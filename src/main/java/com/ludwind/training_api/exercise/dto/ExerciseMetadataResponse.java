package com.ludwind.training_api.exercise.dto;

import java.util.List;

public record ExerciseMetadataResponse(
        Long id,
        String name,
        String category,
        List<String> primaryMuscles,
        List<String> secondaryMuscles,
        List<String> equipment,
        String movementPattern,
        List<String> substitutions) {

    public static ExerciseMetadataResponse fromWger(Long id, String name, String category) {
        String normalizedCategory = category == null ? "Unknown" : category;
        String lowerName = name == null ? "" : name.toLowerCase();
        return switch (normalizedCategory) {
            case "Chest" -> new ExerciseMetadataResponse(
                    id, name, normalizedCategory, List.of("CHEST"), List.of("TRICEPS", "SHOULDERS"),
                    inferEquipment(lowerName), "HORIZONTAL_PUSH",
                    List.of("Push-up", "Chest press", "Incline press"));
            case "Back" -> new ExerciseMetadataResponse(
                    id, name, normalizedCategory, List.of("BACK"), List.of("BICEPS"),
                    inferEquipment(lowerName), lowerName.contains("row") ? "HORIZONTAL_PULL" : "VERTICAL_PULL",
                    List.of("Lat pulldown", "Row", "Inverted row"));
            case "Legs" -> new ExerciseMetadataResponse(
                    id, name, normalizedCategory, List.of("QUADRICEPS", "GLUTES"), List.of("HAMSTRINGS"),
                    inferEquipment(lowerName), "KNEE_DOMINANT",
                    List.of("Goblet squat", "Leg press", "Lunge"));
            case "Shoulders" -> new ExerciseMetadataResponse(
                    id, name, normalizedCategory, List.of("SHOULDERS"), List.of("TRICEPS"),
                    inferEquipment(lowerName), "VERTICAL_PUSH",
                    List.of("Dumbbell press", "Landmine press", "Lateral raise"));
            case "Arms" -> new ExerciseMetadataResponse(
                    id, name, normalizedCategory,
                    lowerName.contains("curl") ? List.of("BICEPS") : List.of("TRICEPS"),
                    List.of("FOREARMS"), inferEquipment(lowerName), "ELBOW_FLEXION_OR_EXTENSION",
                    List.of("Cable curl", "Dumbbell curl", "Triceps pushdown"));
            case "Calves" -> new ExerciseMetadataResponse(
                    id, name, normalizedCategory, List.of("CALVES"), List.of("TIBIALIS"),
                    inferEquipment(lowerName), "ANKLE_PLANTAR_FLEXION",
                    List.of("Standing calf raise", "Seated calf raise"));
            case "Abs" -> new ExerciseMetadataResponse(
                    id, name, normalizedCategory, List.of("ABS"), List.of("OBLIQUES"),
                    inferEquipment(lowerName), "TRUNK_FLEXION",
                    List.of("Dead bug", "Plank", "Cable crunch"));
            default -> new ExerciseMetadataResponse(
                    id, name, normalizedCategory, List.of(), List.of(),
                    inferEquipment(lowerName), "UNSPECIFIED", List.of());
        };
    }

    private static List<String> inferEquipment(String lowerName) {
        if (lowerName.contains("dumbbell")) return List.of("DUMBBELL");
        if (lowerName.contains("barbell")) return List.of("BARBELL");
        if (lowerName.contains("machine") || lowerName.contains("smith")) return List.of("MACHINE");
        if (lowerName.contains("cable")) return List.of("CABLE");
        if (lowerName.contains("band")) return List.of("RESISTANCE_BAND");
        if (lowerName.contains("bodyweight") || lowerName.contains("push-up")
                || lowerName.contains("pull-up") || lowerName.contains("dip")) {
            return List.of("BODYWEIGHT");
        }
        return List.of("UNSPECIFIED");
    }
}
