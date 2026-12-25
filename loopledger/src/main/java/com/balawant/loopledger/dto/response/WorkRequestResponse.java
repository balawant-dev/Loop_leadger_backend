package com.balawant.loopledger.dto.response;

import com.balawant.loopledger.entity.WorkRequestStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class WorkRequestResponse {
    private Long id;
    private String title;
    private String description;
    private String category;
    private String location;
    private LocalDate workDate;
    private Integer workersNeeded;
    private BigDecimal expectedPayPerWorker;
    private WorkRequestStatus status;
    private Long ownerId;
    private String ownerName;
    private LocalDateTime createdAt;
}
