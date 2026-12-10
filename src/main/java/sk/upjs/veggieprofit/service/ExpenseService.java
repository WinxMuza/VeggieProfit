package sk.upjs.veggieprofit.service;

import sk.upjs.veggieprofit.dao.ExpenseCategoryDao;
import sk.upjs.veggieprofit.dao.ExpenseDao;
import sk.upjs.veggieprofit.entity.Expense;
import sk.upjs.veggieprofit.entity.ExpenseCategory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class ExpenseService {

    private final ExpenseDao expenseDao;
    private final ExpenseCategoryDao expenseCategoryDao;

    public ExpenseService(ExpenseDao expenseDao, ExpenseCategoryDao expenseCategoryDao) {
        this.expenseDao = expenseDao;
        this.expenseCategoryDao = expenseCategoryDao;
    }

    // Vsetky vydavky pouzivatela
    public List<Expense> getExpenses(Long userId) {
        return expenseDao.findAllByUserId(userId);
    }

    // Kategorie dostupne pri rucnom pridavani vydavku
    public List<ExpenseCategory> getAvailableCategories(Long userId) {
        return expenseCategoryDao.findAllByUserId(userId).stream()
                .filter(c -> !ExpenseCategory.WRITE_OFF.equals(c.name()))
                .toList();
    }

    // Vytvori novy vydavok pouzivatela
    public Expense create(Long userId, Long categoryId, LocalDate date,
                          BigDecimal amount, String description) {

        return expenseDao.save(validatedExpense(userId, categoryId, date, amount, description));
    }

    public void update(Long userId, Long expenseId, Long categoryId, LocalDate date,
                       BigDecimal amount, String description) {
        Expense expense = validatedExpense(userId, categoryId, date, amount, description).withId(expenseId);
        if (!expenseDao.updateManualExpense(userId, expense)) {
            throw new IllegalArgumentException("Tento výdavok nie je možné upraviť!");
        }
    }

    private Expense validatedExpense(Long userId, Long categoryId, LocalDate date,
                                     BigDecimal amount, String description) {
        if (date == null) {
            throw new IllegalArgumentException("Zadajte dátum výdavku!");
        }

        if (date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Dátum výdavku nemôže byť v budúcnosti!");
        }

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Suma musí byť väčšia ako 0!");
        }

        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Suma môže mať najviac dve desatinné miesta!");
        }

        if (amount.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("Suma je príliš vysoká!");
        }

        if (description != null) {
            description = description.trim();
            if (description.length() > 200) {
                throw new IllegalArgumentException("Popis môže mať najviac 200 znakov!");
            }
        }

        boolean own = getAvailableCategories(userId).stream()
                .anyMatch(c -> c.id().equals(categoryId));

        if (!own) {
            throw new IllegalArgumentException("Vyberte kategóriu výdavku!");
        }

        return new Expense(null, categoryId, date, amount, description);
    }
}
