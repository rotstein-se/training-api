package com.ludwind.training_api.template.dto;

import java.util.List;

public record TemplateDayResponse(String name, List<TemplateSlotResponse> slots) {
}
