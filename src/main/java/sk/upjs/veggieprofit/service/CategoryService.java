package sk.upjs.veggieprofit.service;

import org.springframework.dao.DuplicateKeyException;
import sk.upjs.veggieprofit.dao.CategoryDao;
import sk.upjs.veggieprofit.entity.Category;

import java.util.List;

public class CategoryService {

    private final CategoryDao categoryDao;

    public CategoryService(CategoryDao categoryDao) {
        this.categoryDao = categoryDao;
    }

    // Vsetky kategorie pouzivatela zoradene podla nazvu
    public List<Category> getCategories(Long userId) {
        return categoryDao.findAllByUserId(userId);
    }

    // Vytvori novu kategoriu pre pouzivatela
    public Category create(Long userId, String name) {
        validate(name);
        try {
            return categoryDao.save(new Category(null, userId, name.trim()));
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Kategória s týmto názvom už existuje!");
        }
    }

    // Premenuje kategoriu, iba ak patri tomuto pouzivatelovi a nie je predvolena
    public void rename(Long userId, Long categoryId, String newName) {
        validate(newName);

        // Najdeme kategoriu medzi kategoriami tohto pouzivatela
        Category category = null;
        for (Category c : categoryDao.findAllByUserId(userId)) {
            if (c.id().equals(categoryId)) {
                category = c;
            }
        }
        if (category == null) {
            throw new IllegalArgumentException("Vyberte kategóriu!");
        }
        if (Category.DEFAULTS.contains(category.name())) {
            throw new IllegalArgumentException("Predvolenú kategóriu „" + category.name() + "“ nie je možné premenovať.");
        }

        try {
            categoryDao.update(new Category(categoryId, userId, newName.trim()));
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Kategória s týmto názvom už existuje!");
        }
    }

    // Nazov kategorie nesmie byt prazdny
    private void validate(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Zadajte názov kategórie!");
        }
    }
}