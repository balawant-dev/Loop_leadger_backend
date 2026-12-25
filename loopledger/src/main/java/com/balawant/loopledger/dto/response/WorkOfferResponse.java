package com.balawant.loopledger.dto.response;

import com.balawant.loopledger.entity.WorkOfferStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class WorkOfferResponse {
    private Long id;
    private Long workRequestId;
    private String workTitle;
    private Long ownerId;
    private String ownerName;
    private String ownerPhone;
    private Long workerId;
    private String workerName;
    private String workerPhone;
    private BigDecimal proposedAmount;
    private Long lastProposedById;
    private BigDecimal agreedAmount;
    private WorkOfferStatus status;
    private Boolean workerMarkedComplete;
    private Boolean ownerConfirmedCash;
    private Boolean workerConfirmedCashReceived;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private LocalDateTime cashConfirmedAt;
}
