package com.balawant.loopledger.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class WorkMessageResponse {
    private Long id;
    private Long offerId;
    private Long senderId;
    private String senderName;
    private String message;
    private LocalDateTime createdAt;
}
