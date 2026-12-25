package com.balawant.loopledger.controller;

import com.balawant.loopledger.dto.request.ExpenseRequest;
import com.balawant.loopledger.dto.request.GoalRequest;
import com.balawant.loopledger.dto.response.ExpenseResponse;
import com.balawant.loopledger.dto.response.FinanceSummaryResponse;
import com.balawant.loopledger.dto.response.GoalResponse;
import com.balawant.loopledger.service.FinanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/finance")
@RequiredArgsConstructor
public class FinanceController {

    private final FinanceService financeService;

    @PostMapping("/expenses")
    public ResponseEntity<ExpenseResponse> addExpense(
            @Valid @RequestBody ExpenseRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(financeService.addExpense(request, authentication.getName()));
    }

    @GetMapping("/expenses")
    public ResponseEntity<List<ExpenseResponse>> getMyExpenses(Authentication authentication) {
        return ResponseEntity.ok(financeService.getMyExpenses(authentication.getName()));
    }

    @PostMapping("/goals")
    public ResponseEntity<GoalResponse> createGoal(
            @Valid @RequestBody GoalRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(financeService.createGoal(request, authentication.getName()));
    }

    @GetMapping("/goals")
    public ResponseEntity<List<GoalResponse>> getMyGoals(Authentication authentication) {
        return ResponseEntity.ok(financeService.getMyGoals(authentication.getName()));
    }

    @PutMapping("/goals/{id}/progress")
    public ResponseEntity<GoalResponse> updateGoalProgress(
            @PathVariable Long id,
            @RequestParam BigDecimal amount,
            Authentication authentication) {
        return ResponseEntity.ok(financeService.updateGoalProgress(id, amount, authentication.getName()));
    }

    @GetMapping("/summary")
    public ResponseEntity<FinanceSummaryResponse> getSummary(Authentication authentication) {
        return ResponseEntity.ok(financeService.getFinanceSummary(authentication.getName()));
    }
}
