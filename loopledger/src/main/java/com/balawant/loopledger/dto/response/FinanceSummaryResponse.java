package com.balawant.loopledger.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class FinanceSummaryResponse {
    private BigDecimal totalIncome;
    private BigDecimal totalExpenseThisMonth;
    private BigDecimal totalSavings;
    private BigDecimal remainingForGoals;
    private String analysisMessage;
}
