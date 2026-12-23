package com.ludwind.training_api.exercise.record;

import java.util.List;

public record WgerExercise(Long id, WgerCategory category, List<WgerTranslation> translations) {

}
