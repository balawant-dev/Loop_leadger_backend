package com.balawant.loopledger.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class GoalRequest {

    @NotBlank(message = "Title is required")
    private String title;

    @NotNull(message = "Target amount is required")
    private BigDecimal targetAmount;

    private LocalDate targetDate;
    private String description;
}
