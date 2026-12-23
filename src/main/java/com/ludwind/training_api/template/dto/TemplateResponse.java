package com.ludwind.training_api.template.dto;

import java.util.List;

public record TemplateResponse(String name, List<TemplateDayResponse> days) {
}
