package com.ludwind.training_api.template.controller;

import java.util.List;
import java.security.Principal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ludwind.training_api.routine.dto.RoutineResponse;
import com.ludwind.training_api.template.dto.TemplateApplyRequest;
import com.ludwind.training_api.template.dto.TemplateResponse;
import com.ludwind.training_api.template.service.TemplateService;

import jakarta.validation.Valid;
import com.ludwind.training_api.user.service.UserAccountService;

@RestController
@RequestMapping("/templates")
public class TemplateController {
    private final TemplateService templateService;
    private final UserAccountService userAccountService;

    public TemplateController(TemplateService templateService,
            UserAccountService userAccountService) {
        this.templateService = templateService;
        this.userAccountService = userAccountService;
    }

    @GetMapping
    public List<TemplateResponse> getTemplates() {
        return templateService.getTemplates();
    }

    @PostMapping("/{name}/apply")
    public List<RoutineResponse> applyTemplate(
            @PathVariable("name") String name,
            @Valid @RequestBody TemplateApplyRequest request,
            Principal principal) {
        Long ownerId = userAccountService.getAccount(principal.getName()).getId();
        return templateService.applyTemplate(name, request, ownerId);
    }
}
