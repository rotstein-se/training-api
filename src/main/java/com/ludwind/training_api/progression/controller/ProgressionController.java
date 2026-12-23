package com.ludwind.training_api.progression.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ludwind.training_api.progression.dto.EstimatedOneRepMaxResponse;
import com.ludwind.training_api.progression.dto.DeloadRecommendationResponse;
import com.ludwind.training_api.progression.dto.ProgressionSuggestionResponse;
import com.ludwind.training_api.progression.service.DeloadService;
import com.ludwind.training_api.progression.service.ProgressionService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.security.Principal;
import com.ludwind.training_api.user.service.UserAccountService;

@RestController
@RequestMapping("/progression")
public class ProgressionController {
    private final ProgressionService progressionService;
    private final DeloadService deloadService;
    private final UserAccountService userAccountService;

    public ProgressionController(ProgressionService progressionService,
            DeloadService deloadService, UserAccountService userAccountService) {
        this.progressionService = progressionService;
        this.deloadService = deloadService;
        this.userAccountService = userAccountService;
    }

    @GetMapping("/estimated-1rm")
    public EstimatedOneRepMaxResponse getEstimatedOneRepMax(
            @RequestParam("wgerExerciseId") Long wgerExerciseId, Principal principal) {
        Long ownerId = userAccountService.getAccount(principal.getName()).getId();
        return progressionService.getEstimatedOneRepMax(wgerExerciseId, ownerId);
    }

    @GetMapping("/suggestion")
    public ProgressionSuggestionResponse getSuggestion(
            @RequestParam("wgerExerciseId") Long wgerExerciseId,
            @RequestParam("routineId") Long routineId,
            Principal principal) {
        Long ownerId = userAccountService.getAccount(principal.getName()).getId();
        return progressionService.getSuggestion(wgerExerciseId, routineId, ownerId);
    }

    @GetMapping("/deload-suggestion")
    public DeloadRecommendationResponse getDeloadSuggestion(
            @RequestParam("routineId") Long routineId, Principal principal) {
        Long ownerId = userAccountService.getAccount(principal.getName()).getId();
        return deloadService.getRecommendation(routineId, ownerId);
    }

}
