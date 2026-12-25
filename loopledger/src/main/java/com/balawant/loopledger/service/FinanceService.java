package com.balawant.loopledger.service;

import com.balawant.loopledger.dto.request.ExpenseRequest;
import com.balawant.loopledger.dto.request.GoalRequest;
import com.balawant.loopledger.dto.response.ExpenseResponse;
import com.balawant.loopledger.dto.response.FinanceSummaryResponse;
import com.balawant.loopledger.dto.response.GoalResponse;

import java.util.List;

public interface FinanceService {
    ExpenseResponse addExpense(ExpenseRequest request, String userEmail);
    List<ExpenseResponse> getMyExpenses(String userEmail);
    GoalResponse createGoal(GoalRequest request, String userEmail);
    List<GoalResponse> getMyGoals(String userEmail);
    GoalResponse updateGoalProgress(Long goalId, java.math.BigDecimal amount, String userEmail);
    FinanceSummaryResponse getFinanceSummary(String userEmail);
}
