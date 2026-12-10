package sk.upjs.veggieprofit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.ExpenseCategoryDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlExpenseCategoryDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlUserDao;
import sk.upjs.veggieprofit.entity.ExpenseCategory;
import sk.upjs.veggieprofit.entity.User;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ExpenseCategoryServiceTest {

    private ExpenseCategoryService expenseCategoryService;
    private ExpenseCategoryDao expenseCategoryDao;
    private Long userId;

    // Pred kazdym testom vytvori noveho pouzivatela
    @BeforeEach
    void setUp() {
        var jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        expenseCategoryDao = new MysqlExpenseCategoryDao(jdbc);
        expenseCategoryService = new ExpenseCategoryService(expenseCategoryDao);
        userId = createUser();
    }

    // Vytvori testovacieho pouzivatela a vrati jeho id
    private Long createUser() {
        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        return new MysqlUserDao(TestFactory.INSTANCE.getJdbcTemplate())
                .save(new User(null, name, "hash123", null)).id();
    }

    // Nova kategoria sa ulozi bez medzier na okrajoch
    @Test
    void createSavesTrimmedName() {
        expenseCategoryService.create(userId, "  Reklama  ");

        assertEquals("Reklama",
                expenseCategoryService.getCategories(userId).getFirst().name());
    }

    // Prazdny nazov sa neulozi
    @Test
    void createBlankNameFails() {
        assertThrows(IllegalArgumentException.class,
                () -> expenseCategoryService.create(userId, "  "));
    }

    // Duplicitny nazov dostane zrozumitelnu spravu
    @Test
    void createDuplicateGivesFriendlyMessage() {
        expenseCategoryService.create(userId, "Reklama");

        var e = assertThrows(IllegalArgumentException.class,
                () -> expenseCategoryService.create(userId, "Reklama"));

        assertEquals("Kategória s týmto názvom už existuje!", e.getMessage());
    }

    // Premenovanie vlastnej kategorie sa ulozi do databazy
    @Test
    void renameChangesName() {
        ExpenseCategory created = expenseCategoryService.create(userId, "Reklama");

        expenseCategoryService.rename(userId, created.id(), "Marketing");

        assertEquals("Marketing",
                expenseCategoryService.getCategories(userId).getFirst().name());
    }

    // Predvolene kategorie nie je mozne premenovat
    @Test
    void renameDefaultCategoryFails() {
        for (String name : ExpenseCategory.DEFAULTS) {
            ExpenseCategory category = expenseCategoryDao.save(
                    new ExpenseCategory(null, userId, name));

            assertThrows(IllegalArgumentException.class,
                    () -> expenseCategoryService.rename(userId, category.id(), "Nova"));

            assertNotNull(expenseCategoryDao.findByUserIdAndName(userId, name));
        }
    }

    // Cudzi pouzivatel nemoze premenovat moju kategoriu
    @Test
    void renameForeignCategoryFails() {
        ExpenseCategory mine = expenseCategoryService.create(userId, "Reklama");
        Long otherUserId = createUser();

        assertThrows(IllegalArgumentException.class,
                () -> expenseCategoryService.rename(otherUserId, mine.id(), "Hack"));

        assertEquals("Reklama",
                expenseCategoryService.getCategories(userId).getFirst().name());
    }
}