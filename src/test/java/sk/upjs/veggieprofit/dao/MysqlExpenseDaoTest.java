package sk.upjs.veggieprofit.dao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.mysql.MysqlExpenseCategoryDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlExpenseDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlUserDao;
import sk.upjs.veggieprofit.entity.Expense;
import sk.upjs.veggieprofit.entity.ExpenseCategory;
import sk.upjs.veggieprofit.entity.User;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MysqlExpenseDaoTest {

    private JdbcTemplate jdbc;
    private ExpenseDao expenseDao;
    private Long expenseCategoryId;
    private Long userId;

    @BeforeEach
    void setUp() {
        jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        expenseDao = new MysqlExpenseDao(jdbc);

        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        userId = new MysqlUserDao(jdbc).save(new User(null, name, "hash123", null)).id();
        expenseCategoryId = new MysqlExpenseCategoryDao(jdbc)
                .save(new ExpenseCategory(null, userId, "Nájomné")).id();
    }

    @Test
    void saveAssignsId() {
        Expense saved = expenseDao.save(new Expense(null, expenseCategoryId,
                LocalDate.of(2026, 12, 1), new BigDecimal("450.00"), "Nájom za december"));

        assertNotNull(saved.id());
        assertTrue(saved.id() > 0);
    }

    @Test
    void saveStoresAllValues() {
        Expense saved = expenseDao.save(new Expense(null, expenseCategoryId,
                LocalDate.of(2026, 12, 1), new BigDecimal("450.00"), "Nájom za december"));

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT expense_category_id, expense_date, amount, description FROM expense WHERE id = ?",
                saved.id());

        assertEquals(expenseCategoryId, ((Number) row.get("expense_category_id")).longValue());
        assertEquals(LocalDate.of(2026, 12, 1), ((java.sql.Date) row.get("expense_date")).toLocalDate());
        assertEquals(0, new BigDecimal("450.00").compareTo((BigDecimal) row.get("amount")));
        assertEquals("Nájom za december", row.get("description"));
    }

    @Test
    void saveZeroAmountFails() {
        assertThrows(Exception.class, () -> expenseDao.save(new Expense(null, expenseCategoryId,
                LocalDate.now(), BigDecimal.ZERO, "Nič")));
    }

    @Test
    void findAllByUserIdReturnsOnlyOwnExpenses() {
        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        Long otherUserId = new MysqlUserDao(jdbc)
                .save(new User(null, name, "hash123", null)).id();

        Long otherCategoryId = new MysqlExpenseCategoryDao(jdbc)
                .save(new ExpenseCategory(null, otherUserId, "Energie")).id();

        Expense saved = expenseDao.save(new Expense(null, expenseCategoryId,
                LocalDate.now(), new BigDecimal("450.00"), "Nájomné"));

        expenseDao.save(new Expense(null, otherCategoryId,
                LocalDate.now(), new BigDecimal("100.00"), "Energie"));

        List<Expense> expenses = expenseDao.findAllByUserId(userId);

        assertEquals(1, expenses.size());
        assertEquals(saved.id(), expenses.getFirst().id());
    }

    @Test
    void findAllByUserIdReturnsNewestFirst() {
        Expense newer = expenseDao.save(new Expense(null, expenseCategoryId,
                LocalDate.of(2026, 12, 5), new BigDecimal("200.00"), "December"));

        Expense older = expenseDao.save(new Expense(null, expenseCategoryId,
                LocalDate.of(2026, 11, 5), new BigDecimal("150.00"), "November"));

        List<Expense> expenses = expenseDao.findAllByUserId(userId);

        assertEquals(2, expenses.size());
        assertEquals(newer.id(), expenses.getFirst().id());
        assertEquals(older.id(), expenses.getLast().id());
    }
}