package sk.upjs.veggieprofit.dao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.mysql.MysqlSaleDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlUserDao;
import sk.upjs.veggieprofit.entity.Sale;
import sk.upjs.veggieprofit.entity.User;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MysqlSaleDaoTest {

    private JdbcTemplate jdbc;
    private SaleDao saleDao;
    private Long userId;

    @BeforeEach
    void setUp() {
        jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        saleDao = new MysqlSaleDao(jdbc);

        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        userId = new MysqlUserDao(jdbc)
                .save(new User(null, name, "hash123", null)).id();
    }

    @Test
    void saveAssignsId() {
        Sale saved = saleDao.save(
                new Sale(null, userId, LocalDate.of(2026, 12, 1))
        );

        assertNotNull(saved.id());
        assertTrue(saved.id() > 0);
    }

    @Test
    void saveStoresDateAndUser() {
        LocalDate date = LocalDate.of(2026, 12, 1);
        Sale saved = saleDao.save(new Sale(null, userId, date));

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT user_id, sale_date FROM sale WHERE id = ?",
                saved.id()
        );

        assertEquals(userId, ((Number) row.get("user_id")).longValue());
        assertEquals(date, ((java.sql.Date) row.get("sale_date")).toLocalDate());
    }
}