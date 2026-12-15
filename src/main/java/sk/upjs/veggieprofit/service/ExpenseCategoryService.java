package sk.upjs.veggieprofit.service;

import org.springframework.dao.DuplicateKeyException;
import sk.upjs.veggieprofit.dao.ExpenseCategoryDao;
import sk.upjs.veggieprofit.entity.ExpenseCategory;

import java.util.List;

public class ExpenseCategoryService {

    private final ExpenseCategoryDao expenseCategoryDao;

    public ExpenseCategoryService(ExpenseCategoryDao expenseCategoryDao) {
        this.expenseCategoryDao = expenseCategoryDao;
    }

    public List<ExpenseCategory> getCategories(Long userId) {
        return expenseCategoryDao.findAllByUserId(userId);
    }

    public ExpenseCategory create(Long userId, String name) {
        validate(name);
        try {
            return expenseCategoryDao.save(new ExpenseCategory(null, userId, name.trim()));
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Kategória s týmto názvom už existuje!");
        }
    }

    public void rename(Long userId, Long categoryId, String newName) {
        validate(newName);

        ExpenseCategory category = null;
        for (ExpenseCategory c : expenseCategoryDao.findAllByUserId(userId)) {
            if (c.id().equals(categoryId)) {
                category = c;
                break;
            }
        }

        if (category == null) {
            throw new IllegalArgumentException("Vyberte kategóriu!");
        }

        if (ExpenseCategory.DEFAULTS.contains(category.name())) {
            throw new IllegalArgumentException("Predvolenú kategóriu „" + category.name() + "“ nie je možné premenovať.");
        }

        try {
            expenseCategoryDao.update(new ExpenseCategory(categoryId, userId, newName.trim()));
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Kategória s týmto názvom už existuje!");
        }
    }

    private void validate(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Zadajte názov kategórie!");
        }
    }
}