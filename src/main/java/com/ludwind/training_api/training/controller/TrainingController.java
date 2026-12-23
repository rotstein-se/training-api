package com.ludwind.training_api.training.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ludwind.training_api.training.dto.TrainingRequest;
import com.ludwind.training_api.training.dto.TrainingPatchRequest;
import com.ludwind.training_api.training.dto.TrainingResponse;
import com.ludwind.training_api.training.service.TrainingService;

import jakarta.validation.Valid;

import java.util.List;
import java.security.Principal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import com.ludwind.training_api.user.service.UserAccountService;

@RestController
@RequestMapping("/trainings")
public class TrainingController {
    private final TrainingService trainingService;
    private final UserAccountService userAccountService;

    public TrainingController(TrainingService trainingService,
            UserAccountService userAccountService) {
        this.trainingService = trainingService;
        this.userAccountService = userAccountService;
    }

    @PostMapping
    public ResponseEntity<TrainingResponse> postTraining(
            @Valid @RequestBody TrainingRequest training, Principal principal) {
        Long ownerId = userAccountService.getAccount(principal.getName()).getId();
        TrainingResponse created = trainingService.createTraining(training, ownerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public List<TrainingResponse> getAllTrainings(Principal principal) {
        Long ownerId = userAccountService.getAccount(principal.getName()).getId();
        return trainingService.getAllTrainings(ownerId);
    }

    @GetMapping("/{id}")
    public TrainingResponse getTraining(
            @PathVariable("id") Long id, Principal principal) {
        Long ownerId = userAccountService.getAccount(principal.getName()).getId();
        return trainingService.getTraining(id, ownerId);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTraining(
            @PathVariable("id") Long id, Principal principal) {
        Long ownerId = userAccountService.getAccount(principal.getName()).getId();
        trainingService.deleteTraining(id, ownerId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}")
    public TrainingResponse patchTraining(@PathVariable("id") Long id,
            @Valid @RequestBody TrainingPatchRequest request, Principal principal) {
        Long ownerId = userAccountService.getAccount(principal.getName()).getId();
        return trainingService.patchTraining(id, request, ownerId);
    }

}
