package com.ludwind.training_api.exercise.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ludwind.training_api.exercise.dto.ExerciseResponse;
import com.ludwind.training_api.exercise.dto.ExerciseMetadataResponse;
import com.ludwind.training_api.exercise.service.WgerClientService;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/exercises")
public class ExerciseController {
    private final WgerClientService service;

    public ExerciseController(WgerClientService service) {
        this.service = service;
    }

    @GetMapping
    public List<ExerciseResponse> search(@RequestParam("search") String search) {
        return service.getExercises(search);
    }

    @GetMapping("/{id}/metadata")
    public ExerciseMetadataResponse metadata(@PathVariable("id") Long id) {
        return service.getExerciseMetadata(id);
    }

}
