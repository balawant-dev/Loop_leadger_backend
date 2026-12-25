package com.balawant.loopledger.service.impl;

import com.balawant.loopledger.dto.request.ExpenseRequest;
import com.balawant.loopledger.dto.request.GoalRequest;
import com.balawant.loopledger.dto.response.ExpenseResponse;
import com.balawant.loopledger.dto.response.FinanceSummaryResponse;
import com.balawant.loopledger.dto.response.GoalResponse;
import com.balawant.loopledger.entity.Expense;
import com.balawant.loopledger.entity.Goal;
import com.balawant.loopledger.entity.User;
import com.balawant.loopledger.exception.ApiException;
import com.balawant.loopledger.exception.ResourceNotFoundException;
import com.balawant.loopledger.repository.ExpenseRepository;
import com.balawant.loopledger.repository.GoalRepository;
import com.balawant.loopledger.repository.UserRepository;
import com.balawant.loopledger.service.FinanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FinanceServiceImpl implements FinanceService {

    private final ExpenseRepository expenseRepository;
    private final GoalRepository goalRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public ExpenseResponse addExpense(ExpenseRequest request, String userEmail) {
        User user = getUserByEmail(userEmail);

        Expense expense = Expense.builder()
                .title(request.getTitle())
                .amount(request.getAmount())
                .category(request.getCategory())
                .note(request.getNote())
                .expenseDate(request.getExpenseDate() != null ? request.getExpenseDate() : LocalDate.now())
                .user(user)
                .build();

        expense = expenseRepository.save(expense);
        return mapToExpenseResponse(expense);
    }

    @Override
    public List<ExpenseResponse> getMyExpenses(String userEmail) {
        User user = getUserByEmail(userEmail);
        return expenseRepository.findByUserIdOrderByExpenseDateDesc(user.getId())
                .stream()
                .map(this::mapToExpenseResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public GoalResponse createGoal(GoalRequest request, String userEmail) {
        User user = getUserByEmail(userEmail);

        Goal goal = Goal.builder()
                .title(request.getTitle())
                .targetAmount(request.getTargetAmount())
                .currentAmount(BigDecimal.ZERO)
                .targetDate(request.getTargetDate())
                .description(request.getDescription())
                .isCompleted(false)
                .user(user)
                .build();

        goal = goalRepository.save(goal);
        return mapToGoalResponse(goal);
    }

    @Override
    public List<GoalResponse> getMyGoals(String userEmail) {
        User user = getUserByEmail(userEmail);
        return goalRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::mapToGoalResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public GoalResponse updateGoalProgress(Long goalId, BigDecimal amount, String userEmail) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Progress amount must be greater than zero.");
        }
        Goal goal = goalRepository.findById(goalId)
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found"));

        if (!goal.getUser().getEmail().equals(userEmail)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only update your own goals.");
        }

        BigDecimal newAmount = goal.getCurrentAmount().add(amount);
        goal.setCurrentAmount(newAmount);

        if (newAmount.compareTo(goal.getTargetAmount()) >= 0) {
            goal.setIsCompleted(true);
        }

        goal = goalRepository.save(goal);
        return mapToGoalResponse(goal);
    }

    @Override
    public FinanceSummaryResponse getFinanceSummary(String userEmail) {
        User user = getUserByEmail(userEmail);

        LocalDate startOfMonth = LocalDate.now().withDayOfMonth(1);
        LocalDate endOfMonth = LocalDate.now();

        BigDecimal totalExpense = expenseRepository.sumAmountByUserAndDateRange(
                user.getId(), startOfMonth, endOfMonth);
        if (totalExpense == null) totalExpense = BigDecimal.ZERO;

        List<Goal> activeGoals = goalRepository.findByUserIdAndIsCompletedFalse(user.getId());
        BigDecimal remainingForGoals = activeGoals.stream()
                .map(g -> g.getTargetAmount().subtract(g.getCurrentAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        String analysis = generateAnalysis(totalExpense, remainingForGoals);

        return FinanceSummaryResponse.builder()
                .totalExpenseThisMonth(totalExpense)
                .remainingForGoals(remainingForGoals)
                .analysisMessage(analysis)
                .build();
    }

    private String generateAnalysis(BigDecimal expense, BigDecimal remaining) {
        if (expense.compareTo(new BigDecimal("10000")) > 0) {
            return "You are spending more than ₹10,000 this month. Consider reviewing your expenses.";
        }
        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            return "You have active goals. Keep saving consistently to achieve them on time.";
        }
        return "Good financial discipline! Keep tracking your expenses.";
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private ExpenseResponse mapToExpenseResponse(Expense expense) {
        return ExpenseResponse.builder()
                .id(expense.getId())
                .title(expense.getTitle())
                .amount(expense.getAmount())
                .category(expense.getCategory())
                .note(expense.getNote())
                .expenseDate(expense.getExpenseDate())
                .createdAt(expense.getCreatedAt())
                .build();
    }

    private GoalResponse mapToGoalResponse(Goal goal) {
        double progress = 0.0;
        if (goal.getTargetAmount().compareTo(BigDecimal.ZERO) > 0) {
            progress = goal.getCurrentAmount()
                    .divide(goal.getTargetAmount(), 4, java.math.RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"))
                    .doubleValue();
        }

        return GoalResponse.builder()
                .id(goal.getId())
                .title(goal.getTitle())
                .targetAmount(goal.getTargetAmount())
                .currentAmount(goal.getCurrentAmount())
                .targetDate(goal.getTargetDate())
                .description(goal.getDescription())
                .isCompleted(goal.getIsCompleted())
                .progressPercentage(progress)
                .createdAt(goal.getCreatedAt())
                .build();
    }
}
