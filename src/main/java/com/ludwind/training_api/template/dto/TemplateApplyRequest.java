package com.ludwind.training_api.template.dto;

import java.time.DayOfWeek;
import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TemplateApplyRequest {
    @NotEmpty
    @Size(max = 7)
    private List<DayOfWeek> days;
}
