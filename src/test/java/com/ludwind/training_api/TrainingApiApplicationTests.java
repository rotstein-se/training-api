package com.ludwind.training_api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.time.DayOfWeek;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.ludwind.training_api.routine.entity.Routine;
import com.ludwind.training_api.routine.entity.RoutineExercise;
import com.ludwind.training_api.routine.entity.SetPrescriptionSegment;
import com.ludwind.training_api.routine.repository.RoutineRepository;

@SpringBootTest
class TrainingApiApplicationTests {

	@Autowired
	private RoutineRepository routineRepository;

	@Test
	void contextLoads() {
	}

	@Test
	@Transactional
	void loadsRoutineExercisesAndSegmentsWithoutFetchingMultipleBagsTogether() {
		Routine routine = new Routine();
		routine.setOwnerId(1L);
		routine.setName("Test routine");
		routine.setDescription("Routine for fetch regression test");
		routine.setEstimatedTime(3600);
		routine.setDays(Set.of(DayOfWeek.MONDAY));
		routine.setExercises(new ArrayList<>());

		RoutineExercise exercise = new RoutineExercise();
		exercise.setName("Test exercise");
		exercise.setSets(1);
		exercise.setReps(8);
		exercise.setRestTime(60);
		exercise.setDescription("Exercise for fetch regression test");
		exercise.setRir(2);
		exercise.setRoutine(routine);
		exercise.setSegments(new ArrayList<>());
		routine.getExercises().add(exercise);

		SetPrescriptionSegment segment = new SetPrescriptionSegment();
		segment.setSegmentOrder(1);
		segment.setSetCount(1);
		segment.setReps(8);
		segment.setRir(2);
		segment.setRestSeconds(60);
		segment.setRoutineExercise(exercise);
		exercise.getSegments().add(segment);

		Long routineId = routineRepository.saveAndFlush(routine).getId();
		Routine loaded = routineRepository.findByIdAndOwnerId(routineId, 1L).orElseThrow();

		assertEquals(1, loaded.getExercises().size());
		assertEquals(1, loaded.getExercises().getFirst().getSegments().size());
	}

}
