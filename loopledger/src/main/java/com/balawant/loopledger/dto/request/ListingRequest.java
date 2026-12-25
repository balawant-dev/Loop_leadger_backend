package com.balawant.loopledger.dto.request;

import com.balawant.loopledger.entity.ListingType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ListingRequest {

    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    private BigDecimal price;

    private String imageUrl;

    @NotNull(message = "Listing type is required")
    private ListingType listingType;

    private String category;
    private String location;
}
