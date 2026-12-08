package sk.upjs.veggieprofit.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Expense(Long id, Long expenseCategoryId, LocalDate expenseDate, BigDecimal amount, String description) {
    public Expense withId(Long id) {
        return new Expense(id, expenseCategoryId, expenseDate, amount, description);
    }
}
