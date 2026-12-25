package com.balawant.loopledger.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class WorkRequestCreateRequest {
    @NotBlank(message = "Work title is required")
    @Size(max = 150, message = "Work title cannot exceed 150 characters")
    private String title;

    @NotBlank(message = "Work description is required")
    @Size(max = 4000, message = "Description cannot exceed 4000 characters")
    private String description;

    @Size(max = 100, message = "Category cannot exceed 100 characters")
    private String category;

    @NotBlank(message = "Work location is required")
    @Size(max = 200, message = "Location cannot exceed 200 characters")
    private String location;

    private LocalDate workDate;

    @NotNull(message = "Number of workers is required")
    @Min(value = 1, message = "At least one worker is required")
    private Integer workersNeeded = 1;

    @DecimalMin(value = "0.01", message = "Expected pay per worker must be greater than zero")
    private BigDecimal expectedPayPerWorker;
}
