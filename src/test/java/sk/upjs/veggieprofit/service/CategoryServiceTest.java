package sk.upjs.veggieprofit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.CategoryDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlCategoryDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlUserDao;
import sk.upjs.veggieprofit.entity.Category;
import sk.upjs.veggieprofit.entity.User;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CategoryServiceTest {

    private CategoryService categoryService;
    private CategoryDao categoryDao;
    private Long userId;

    // Pred kazdym testom: novy pouzivatel bez kategorii
    @BeforeEach
    void setUp() {
        var jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        categoryDao = new MysqlCategoryDao(jdbc);
        categoryService = new CategoryService(categoryDao);
        userId = createUser();
    }

    // Vytvori testovacieho pouzivatela a vrati jeho id
    private Long createUser() {
        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        return new MysqlUserDao(TestFactory.INSTANCE.getJdbcTemplate())
                .save(new User(null, name, "hash123", null)).id();
    }

    // Nova kategoria sa ulozi a nazov sa oreze o medzery
    @Test
    void createSavesTrimmedName() {
        categoryService.create(userId, "  Bylinky  ");

        assertEquals("Bylinky", categoryService.getCategories(userId).getFirst().name());
    }

    // Prazdny nazov sa neulozi
    @Test
    void createBlankNameFails() {
        assertThrows(IllegalArgumentException.class, () -> categoryService.create(userId, "  "));
    }

    // Duplicitny nazov dostane zrozumitelnu spravu
    @Test
    void createDuplicateGivesFriendlyMessage() {
        categoryService.create(userId, "Bylinky");

        var e = assertThrows(IllegalArgumentException.class,
                () -> categoryService.create(userId, "Bylinky"));
        assertEquals("Kategória s týmto názvom už existuje!", e.getMessage());
    }

    // Premenovanie vlastnej kategorie sa ulozi do databazy
    @Test
    void renameChangesName() {
        Category created = categoryService.create(userId, "Bylinky");

        categoryService.rename(userId, created.id(), "Čerstvé bylinky");

        assertEquals("Čerstvé bylinky", categoryService.getCategories(userId).getFirst().name());
    }

    // Predvolenu kategoriu premenovat nejde
    @Test
    void renameDefaultCategoryFails() {
        Category ovocie = categoryDao.save(new Category(null, userId, "Ovocie"));

        assertThrows(IllegalArgumentException.class,
                () -> categoryService.rename(userId, ovocie.id(), "Fruit"));
        assertEquals("Ovocie", categoryService.getCategories(userId).getFirst().name());
    }

    // Cudzi pouzivatel nemoze premenovat moju kategoriu
    @Test
    void renameForeignCategoryFails() {
        Category mine = categoryService.create(userId, "Bylinky");
        Long otherUserId = createUser();

        assertThrows(IllegalArgumentException.class,
                () -> categoryService.rename(otherUserId, mine.id(), "Hack"));
        assertEquals("Bylinky", categoryService.getCategories(userId).getFirst().name());
    }
}