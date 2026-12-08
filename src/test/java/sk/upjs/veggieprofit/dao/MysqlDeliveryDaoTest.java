package sk.upjs.veggieprofit.dao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.mysql.MysqlDeliveryDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlSupplierDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlUserDao;
import sk.upjs.veggieprofit.entity.Delivery;
import sk.upjs.veggieprofit.entity.Supplier;
import sk.upjs.veggieprofit.entity.User;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MysqlDeliveryDaoTest {

    private JdbcTemplate jdbc;
    private DeliveryDao deliveryDao;
    private Long supplierId;

    // Pred kazdym testom: novy pouzivatel a jeho dodavatel
    @BeforeEach
    void setUp() {
        jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        deliveryDao = new MysqlDeliveryDao(jdbc);

        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        Long userId = new MysqlUserDao(jdbc).save(new User(null, name, "hash123", null)).id();
        supplierId = new MysqlSupplierDao(jdbc)
                .save(new Supplier(null, userId, "Farma", null, null, true)).id();
    }

    // Po ulozeni ma dodavka id
    @Test
    void saveAssignsId() {
        Delivery saved = deliveryDao.save(new Delivery(null, supplierId, LocalDate.of(2026, 12, 8)));

        assertNotNull(saved.id());
        assertTrue(saved.id() > 0);
    }

    // Do databazy sa ulozi spravny dodavatel a datum
    @Test
    void saveStoresSupplierAndDate() {
        Delivery saved = deliveryDao.save(new Delivery(null, supplierId, LocalDate.of(2026, 12, 8)));

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT supplier_id, delivery_date FROM delivery WHERE id = ?", saved.id());

        assertEquals(supplierId, ((Number) row.get("supplier_id")).longValue());
        assertEquals(LocalDate.of(2026, 12, 8), ((java.sql.Date) row.get("delivery_date")).toLocalDate());
    }
}