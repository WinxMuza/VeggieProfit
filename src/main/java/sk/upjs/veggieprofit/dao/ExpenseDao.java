package sk.upjs.veggieprofit.dao;

import sk.upjs.veggieprofit.entity.Expense;

public interface ExpenseDao {
    Expense save(Expense expense);
}
