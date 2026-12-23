package com.ludwind.training_api.routine.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ludwind.training_api.routine.dto.RoutinePatchRequest;
import com.ludwind.training_api.routine.dto.RoutineRequest;
import com.ludwind.training_api.routine.dto.RoutineResponse;
import com.ludwind.training_api.routine.service.RoutineService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.security.Principal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import com.ludwind.training_api.user.service.UserAccountService;

@RestController
@RequestMapping("/routines")
public class RoutineController {
    private final RoutineService routineService;
    private final UserAccountService userAccountService;

    public RoutineController(RoutineService routineService, UserAccountService userAccountService) {
        this.routineService = routineService;
        this.userAccountService = userAccountService;
    }

    @PostMapping
    public ResponseEntity<RoutineResponse> postRoutine(
            @Valid @RequestBody RoutineRequest routine, Principal principal) {
        Long ownerId = userAccountService.getAccount(principal.getName()).getId();
        RoutineResponse created = routineService.createRoutine(routine, ownerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public List<RoutineResponse> getAllRoutines(Principal principal) {
        Long ownerId = userAccountService.getAccount(principal.getName()).getId();
        return routineService.getAllRoutines(ownerId);
    }

    @GetMapping("/{id}")
    public RoutineResponse getRoutine(@PathVariable("id") Long id, Principal principal) {
        Long ownerId = userAccountService.getAccount(principal.getName()).getId();
        return routineService.getRoutine(id, ownerId);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRoutine(@PathVariable("id") Long id, Principal principal) {
        Long ownerId = userAccountService.getAccount(principal.getName()).getId();
        routineService.deleteRoutine(id, ownerId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}")
    public RoutineResponse patchRoutine(@PathVariable("id") Long id,
            @Valid @RequestBody RoutinePatchRequest request, Principal principal) {
        Long ownerId = userAccountService.getAccount(principal.getName()).getId();
        return routineService.patchRoutine(id, request, ownerId);
    }

}
