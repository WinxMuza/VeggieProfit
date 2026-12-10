package sk.upjs.veggieprofit.dao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.mysql.MysqlAnalyticsDao;
import sk.upjs.veggieprofit.entity.AnalyticsCategoryExpense;
import sk.upjs.veggieprofit.entity.AnalyticsProductSales;
import sk.upjs.veggieprofit.entity.AnalyticsSalesSummary;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class MysqlAnalyticsDaoTest {

    private static final LocalDate FROM = LocalDate.of(2026, 12, 1);
    private static final LocalDate TO = LocalDate.of(2026, 12, 10);

    private JdbcTemplate jdbc;
    private AnalyticsDao analyticsDao;
    private Long userId;

    // pred kazdym testom pripravi pouzivatela, predaje a vydavky
    @BeforeEach
    void setUp() {
        jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        analyticsDao = new MysqlAnalyticsDao(jdbc);

        userId = insertUser();
        Long otherUserId = insertUser();

        Long categoryId = insert("INSERT INTO category (user_id, name) VALUES (?, ?)", userId, "Ovocie");
        Long apple = insertProduct(categoryId, "Jablko");
        Long pear = insertProduct(categoryId, "Hruška");
        Long plum = insertProduct(categoryId, "Slivka");

        Long sale1 = insertSale(userId, LocalDate.of(2026, 12, 5));
        insertSaleItem(sale1, apple, "10", "2.00", "1.20");
        insertSaleItem(sale1, pear, "3", "3.00", "2.00");

        Long sale2 = insertSale(userId, LocalDate.of(2026, 12, 8));
        insertSaleItem(sale2, apple, "5", "2.00", "1.20");
        insertSaleItem(sale2, plum, "7", "1.50", "1.00");

        Long oldSale = insertSale(userId, LocalDate.of(2026, 11, 20));
        insertSaleItem(oldSale, pear, "100", "3.00", "2.00");

        Long otherSale = insertSale(otherUserId, LocalDate.of(2026, 12, 5));
        insertSaleItem(otherSale, apple, "50", "2.00", "1.20");

        Long rent = insert("INSERT INTO expense_category (user_id, name) VALUES (?, ?)", userId, "Nájomné");
        Long energy = insert("INSERT INTO expense_category (user_id, name) VALUES (?, ?)", userId, "Energie");
        insertExpense(rent, LocalDate.of(2026, 12, 1), "300.00");
        insertExpense(energy, LocalDate.of(2026, 12, 3), "50.00");
        insertExpense(energy, LocalDate.of(2026, 12, 9), "70.00");
        insertExpense(energy, LocalDate.of(2026, 11, 15), "999.00");
    }

    // suhrn pocita len predaje pouzivatela v danom obdobi
    @Test
    void salesSummaryCountsOnlyOwnSalesInPeriod() {
        AnalyticsSalesSummary summary = analyticsDao.getSalesSummary(userId, FROM, TO);

        assertEquals(2, summary.saleCount());
        assertEquals(0, new BigDecimal("49.50").compareTo(summary.revenue()));
        assertEquals(0, new BigDecimal("31.00").compareTo(summary.cost()));
    }

    // obdobie bez predajov vrati nuly, nie null
    @Test
    void salesSummaryForEmptyPeriodReturnsZeros() {
        AnalyticsSalesSummary summary = analyticsDao.getSalesSummary(userId,
                LocalDate.of(2020, 1, 1), LocalDate.of(2020, 1, 31));

        assertEquals(0, summary.saleCount());
        assertEquals(0, BigDecimal.ZERO.compareTo(summary.revenue()));
        assertEquals(0, BigDecimal.ZERO.compareTo(summary.cost()));
    }

    // produkty su zoradene podla predaneho mnozstva a limit funguje
    @Test
    void topProductsSortedByQuantityWithLimit() {
        List<AnalyticsProductSales> all = analyticsDao.getTopProducts(userId, FROM, TO, 5);
        List<AnalyticsProductSales> top2 = analyticsDao.getTopProducts(userId, FROM, TO, 2);

        assertEquals(List.of("Jablko", "Slivka", "Hruška"),
                all.stream().map(AnalyticsProductSales::productName).toList());
        assertEquals(0, new BigDecimal("15").compareTo(all.get(0).quantity()));
        assertEquals(0, new BigDecimal("12.00").compareTo(all.get(0).profit()));
        assertEquals(2, top2.size());
    }

    // vydavky su spocitane po kategoriach, najvacsie prve
    @Test
    void expensesGroupedByCategory() {
        List<AnalyticsCategoryExpense> expenses = analyticsDao.getExpensesByCategory(userId, FROM, TO);

        assertEquals(2, expenses.size());
        assertEquals("Nájomné", expenses.get(0).categoryName());
        assertEquals(0, new BigDecimal("300.00").compareTo(expenses.get(0).amount()));
        assertEquals("Energie", expenses.get(1).categoryName());
        assertEquals(0, new BigDecimal("120.00").compareTo(expenses.get(1).amount()));
    }

    // vlozi noveho pouzivatela s nahodnym menom
    private Long insertUser() {
        return insert("INSERT INTO app_user (username, password_hash) VALUES (?, ?)",
                "test_" + UUID.randomUUID(), "hash");
    }

    // vlozi produkt do kategorie
    private Long insertProduct(Long categoryId, String name) {
        return insert("INSERT INTO product (category_id, name, sale_price, min_stock, stock, avg_cost, active) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)", categoryId, name, new BigDecimal("1.00"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, true);
    }

    // vlozi predaj
    private Long insertSale(Long userId, LocalDate date) {
        return insert("INSERT INTO sale (user_id, sale_date) VALUES (?, ?)", userId, Date.valueOf(date));
    }

    // vlozi polozku predaja
    private void insertSaleItem(Long saleId, Long productId, String quantity, String price, String cost) {
        insert("INSERT INTO sale_item (sale_id, product_id, quantity, unit_price, unit_cost) VALUES (?, ?, ?, ?, ?)",
                saleId, productId, new BigDecimal(quantity), new BigDecimal(price), new BigDecimal(cost));
    }

    // vlozi vydavok
    private void insertExpense(Long categoryId, LocalDate date, String amount) {
        insert("INSERT INTO expense (expense_category_id, expense_date, amount, description) VALUES (?, ?, ?, ?)",
                categoryId, Date.valueOf(date), new BigDecimal(amount), "test");
    }

    // vykona INSERT a vrati vygenerovane id
    private Long insert(String sql, Object... args) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }
}