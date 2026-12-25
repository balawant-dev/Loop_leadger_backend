package com.balawant.loopledger.dto.response;

import com.balawant.loopledger.entity.ListingType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class ListingResponse {
    private Long id;
    private String title;
    private String description;
    private BigDecimal price;
    private String imageUrl;
    private ListingType listingType;
    private String category;
    private String location;
    private Long userId;
    private String userName;
    private String userPhone;
    private LocalDateTime createdAt;
}
