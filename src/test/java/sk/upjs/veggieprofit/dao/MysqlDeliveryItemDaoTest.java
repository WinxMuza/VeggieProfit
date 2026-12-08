package sk.upjs.veggieprofit.dao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.mysql.*;
import sk.upjs.veggieprofit.entity.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MysqlDeliveryItemDaoTest {

    private DeliveryItemDao deliveryItemDao;
    private Long deliveryId;
    private Long productId;
    private Long product2Id;

    // Pred kazdym testom: pouzivatel, dodavatel, dodavka a dva produkty
    @BeforeEach
    void setUp() {
        JdbcTemplate jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        deliveryItemDao = new MysqlDeliveryItemDao(jdbc);

        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        Long userId = new MysqlUserDao(jdbc).save(new User(null, name, "hash123", null)).id();
        Long supplierId = new MysqlSupplierDao(jdbc)
                .save(new Supplier(null, userId, "Farma", null, null, true)).id();
        deliveryId = new MysqlDeliveryDao(jdbc)
                .save(new Delivery(null, supplierId, LocalDate.now())).id();

        Long categoryId = new MysqlCategoryDao(jdbc).save(new Category(null, userId, "Ovocie")).id();
        var productDao = new MysqlProductDao(jdbc);
        productId = productDao.save(new Product(null, categoryId, "Jablko", new BigDecimal("1.49"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, true)).id();
        product2Id = productDao.save(new Product(null, categoryId, "Hruška", new BigDecimal("1.99"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, true)).id();
    }

    // Po ulozeni ma polozka id
    @Test
    void saveAssignsId() {
        DeliveryItem saved = deliveryItemDao.save(new DeliveryItem(null, deliveryId, productId,
                new BigDecimal("20"), new BigDecimal("0.80")));

        assertNotNull(saved.id());
    }

    // findAllByDeliveryId vrati polozky tejto dodavky so vsetkymi hodnotami
    @Test
    void findAllByDeliveryIdReturnsItems() {
        deliveryItemDao.save(new DeliveryItem(null, deliveryId, productId,
                new BigDecimal("20"), new BigDecimal("0.80")));
        deliveryItemDao.save(new DeliveryItem(null, deliveryId, product2Id,
                new BigDecimal("2.5"), new BigDecimal("1.20")));

        List<DeliveryItem> items = deliveryItemDao.findAllByDeliveryId(deliveryId);

        assertEquals(2, items.size());
        assertEquals(productId, items.get(0).productId());
        assertEquals(0, new BigDecimal("20").compareTo(items.get(0).quantity()));
        assertEquals(0, new BigDecimal("0.80").compareTo(items.get(0).purchasePrice()));
    }

    // Ten isty produkt dvakrat v jednej dodavke databaza nedovoli (UNIQUE)
    @Test
    void sameProductTwiceInDeliveryFails() {
        deliveryItemDao.save(new DeliveryItem(null, deliveryId, productId,
                new BigDecimal("20"), new BigDecimal("0.80")));

        assertThrows(Exception.class, () -> deliveryItemDao.save(new DeliveryItem(null, deliveryId, productId,
                new BigDecimal("5"), new BigDecimal("0.90"))));
    }
}