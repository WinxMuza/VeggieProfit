package sk.upjs.veggieprofit.dao;

import sk.upjs.veggieprofit.entity.Expense;

import java.util.List;

public interface ExpenseDao {
    Expense save(Expense expense);
    boolean updateManualExpense(Long userId, Expense expense);
    List<Expense> findAllByUserId(Long userId);
}