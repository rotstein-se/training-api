package com.ludwind.training_api.exercise.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.exercise.dto.ExerciseFeedbackRequest;
import com.ludwind.training_api.exercise.dto.ExerciseFeedbackResponse;
import com.ludwind.training_api.exercise.entity.ExerciseFeedback;
import com.ludwind.training_api.exercise.repository.ExerciseFeedbackRepository;
import com.ludwind.training_api.user.entity.UserAccount;
import com.ludwind.training_api.user.service.UserAccountService;

@Service
public class ExerciseFeedbackService {
    private final ExerciseFeedbackRepository repository;
    private final UserAccountService accountService;

    public ExerciseFeedbackService(ExerciseFeedbackRepository repository,
            UserAccountService accountService) {
        this.repository = repository;
        this.accountService = accountService;
    }

    public ExerciseFeedbackResponse upsert(String username, ExerciseFeedbackRequest request) {
        UserAccount account = accountService.getAccount(username);
        ExerciseFeedback feedback = repository
                .findByAccountAndWgerExerciseId(account, request.getWgerExerciseId())
                .orElseGet(() -> {
                    ExerciseFeedback created = new ExerciseFeedback();
                    created.setAccount(account);
                    created.setWgerExerciseId(request.getWgerExerciseId());
                    return created;
                });
        feedback.setStatus(request.getStatus());
        feedback.setNote(request.getNote());
        return toResponse(repository.save(feedback));
    }

    public List<ExerciseFeedbackResponse> list(String username) {
        UserAccount account = accountService.getAccount(username);
        return repository.findByAccount(account).stream()
                .map(this::toResponse)
                .toList();
    }

    public void delete(String username, Long wgerExerciseId) {
        UserAccount account = accountService.getAccount(username);
        ExerciseFeedback feedback = repository
                .findByAccountAndWgerExerciseId(account, wgerExerciseId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Exercise feedback not found: " + wgerExerciseId));
        repository.delete(feedback);
    }

    private ExerciseFeedbackResponse toResponse(ExerciseFeedback feedback) {
        return new ExerciseFeedbackResponse(
                feedback.getId(),
                feedback.getWgerExerciseId(),
                feedback.getStatus(),
                feedback.getNote());
    }
}
