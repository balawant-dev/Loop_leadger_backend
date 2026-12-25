package com.balawant.loopledger.dto.request;

import com.balawant.loopledger.entity.ListingType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ListingRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 150, message = "Title cannot exceed 150 characters")
    private String title;

    private String description;

    @DecimalMin(value = "0.00", message = "Price cannot be negative")
    private BigDecimal price;

    private String imageUrl;

    @NotNull(message = "Listing type is required")
    private ListingType listingType;

    private String category;
    private String location;
}
