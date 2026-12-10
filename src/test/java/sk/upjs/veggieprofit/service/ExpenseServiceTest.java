package sk.upjs.veggieprofit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.ExpenseCategoryDao;
import sk.upjs.veggieprofit.dao.ExpenseDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlExpenseCategoryDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlExpenseDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlUserDao;
import sk.upjs.veggieprofit.entity.Expense;
import sk.upjs.veggieprofit.entity.ExpenseCategory;
import sk.upjs.veggieprofit.entity.User;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ExpenseServiceTest {

    private ExpenseService expenseService;
    private ExpenseCategoryDao expenseCategoryDao;
    private ExpenseDao expenseDao;
    private Long userId;
    private Long categoryId;

    @BeforeEach
    void setUp() {
        var jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        expenseDao = new MysqlExpenseDao(jdbc);
        expenseCategoryDao = new MysqlExpenseCategoryDao(jdbc);
        expenseService = new ExpenseService(expenseDao, expenseCategoryDao);

        userId = createUser();
        categoryId = expenseCategoryDao.save(
                new ExpenseCategory(null, userId, "Energie")).id();
    }

    private Long createUser() {
        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        return new MysqlUserDao(TestFactory.INSTANCE.getJdbcTemplate())
                .save(new User(null, name, "hash123", null)).id();
    }

    @Test
    void createSavesExpense() {
        Expense saved = expenseService.create(userId, categoryId,
                LocalDate.now(), new BigDecimal("150.00"), "Elektrina");

        assertNotNull(saved.id());

        List<Expense> expenses = expenseService.getExpenses(userId);

        assertEquals(1, expenses.size());
        assertEquals(categoryId, expenses.getFirst().expenseCategoryId());
        assertEquals(0, new BigDecimal("150.00")
                .compareTo(expenses.getFirst().amount()));
        assertEquals("Elektrina", expenses.getFirst().description());
    }

    @Test
    void zeroAmountFails() {
        assertThrows(IllegalArgumentException.class,
                () -> expenseService.create(userId, categoryId,
                        LocalDate.now(), BigDecimal.ZERO, "Elektrina"));
    }

    @Test
    void negativeAmountFails() {
        assertThrows(IllegalArgumentException.class,
                () -> expenseService.create(userId, categoryId,
                        LocalDate.now(), new BigDecimal("-10.00"), "Elektrina"));
    }

    @Test
    void futureDateFails() {
        assertThrows(IllegalArgumentException.class,
                () -> expenseService.create(userId, categoryId,
                        LocalDate.now().plusDays(1),
                        new BigDecimal("100.00"), "Elektrina"));
    }

    @Test
    void missingCategoryFails() {
        assertThrows(IllegalArgumentException.class,
                () -> expenseService.create(userId, null,
                        LocalDate.now(), new BigDecimal("100.00"), "Elektrina"));
    }

    @Test
    void foreignCategoryFails() {
        Long otherUserId = createUser();

        assertThrows(IllegalArgumentException.class,
                () -> expenseService.create(otherUserId, categoryId,
                        LocalDate.now(), new BigDecimal("100.00"), "Elektrina"));

        assertTrue(expenseService.getExpenses(userId).isEmpty());
    }

    @Test
    void manualWriteOffFails() {
        ExpenseCategory writeOff = expenseCategoryDao.save(
                new ExpenseCategory(null, userId, ExpenseCategory.WRITE_OFF));

        assertThrows(IllegalArgumentException.class,
                () -> expenseService.create(userId, writeOff.id(),
                        LocalDate.now(), new BigDecimal("50.00"), "Odpis"));
    }

    @Test
    void availableCategoriesExcludeWriteOff() {
        expenseCategoryDao.save(
                new ExpenseCategory(null, userId, ExpenseCategory.WRITE_OFF));

        List<ExpenseCategory> categories =
                expenseService.getAvailableCategories(userId);

        assertEquals(1, categories.size());
        assertEquals("Energie", categories.getFirst().name());
    }

    @Test
    void writeOffIsVisibleInExpenses() {
        ExpenseCategory writeOff = expenseCategoryDao.save(
                new ExpenseCategory(null, userId, ExpenseCategory.WRITE_OFF));

        expenseDao.save(new Expense(null, writeOff.id(),
                LocalDate.now(), new BigDecimal("50.00"), "Odpis: Mrkva"));

        List<Expense> expenses = expenseService.getExpenses(userId);

        assertEquals(1, expenses.size());
        assertEquals(writeOff.id(), expenses.getFirst().expenseCategoryId());
    }

    @Test
    void updateChangesSelectedExpense() {
        Expense saved = expenseService.create(userId, categoryId, LocalDate.now(), new BigDecimal("10.00"), null);
        ExpenseCategory rent = expenseCategoryDao.save(new ExpenseCategory(null, userId, "Nájomné"));
        LocalDate date = LocalDate.now().minusDays(1);

        expenseService.update(userId, saved.id(), rent.id(), date, new BigDecimal("12.50"), " Nájom ");

        assertEquals(List.of(new Expense(saved.id(), rent.id(), date, new BigDecimal("12.50"), "Nájom")),
                expenseService.getExpenses(userId));
    }

    @Test
    void updateRejectsWriteOffAndForeignExpense() {
        ExpenseCategory writeOff = expenseCategoryDao.save(new ExpenseCategory(null, userId, ExpenseCategory.WRITE_OFF));
        Expense automatic = expenseDao.save(new Expense(null, writeOff.id(), LocalDate.now(), new BigDecimal("4.00"), null));
        Long otherUser = createUser();
        ExpenseCategory foreignCategory = expenseCategoryDao.save(new ExpenseCategory(null, otherUser, "Energie"));
        Expense foreign = expenseService.create(otherUser, foreignCategory.id(), LocalDate.now(), new BigDecimal("6.00"), null);

        for (Expense expense : List.of(automatic, foreign)) {
            assertThrows(IllegalArgumentException.class, () -> expenseService.update(
                    userId, expense.id(), categoryId, LocalDate.now(), BigDecimal.ONE, "Zmena"));
        }

        assertEquals(List.of(automatic), expenseService.getExpenses(userId));
        assertEquals(List.of(foreign), expenseService.getExpenses(otherUser));
    }
}
