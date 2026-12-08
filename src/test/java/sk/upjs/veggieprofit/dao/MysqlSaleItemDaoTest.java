package sk.upjs.veggieprofit.dao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.mysql.MysqlCategoryDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlProductDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlSaleDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlSaleItemDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlUserDao;
import sk.upjs.veggieprofit.entity.Category;
import sk.upjs.veggieprofit.entity.Product;
import sk.upjs.veggieprofit.entity.Sale;
import sk.upjs.veggieprofit.entity.SaleItem;
import sk.upjs.veggieprofit.entity.User;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MysqlSaleItemDaoTest {

    private SaleDao saleDao;
    private SaleItemDao saleItemDao;
    private ProductDao productDao;
    private Long userId;
    private Long categoryId;
    private Long productId;
    private Long saleId;

    @BeforeEach
    void setUp() {
        var jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        saleDao = new MysqlSaleDao(jdbc);
        saleItemDao = new MysqlSaleItemDao(jdbc);
        productDao = new MysqlProductDao(jdbc);

        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        userId = new MysqlUserDao(jdbc)
                .save(new User(null, name, "hash123", null)).id();

        categoryId = new MysqlCategoryDao(jdbc)
                .save(new Category(null, userId, "Ovocie")).id();

        productId = createProduct("Jablko");
        saleId = saleDao.save(
                new Sale(null, userId, LocalDate.of(2026, 12, 1))
        ).id();
    }

    private Long createProduct(String name) {
        return productDao.save(new Product(
                null, categoryId, name,
                new BigDecimal("1.50"), new BigDecimal("5"),
                new BigDecimal("10"), new BigDecimal("0.80"), true
        )).id();
    }

    private void assertSameItem(SaleItem expected, SaleItem actual) {
        assertEquals(expected.id(), actual.id());
        assertEquals(expected.saleId(), actual.saleId());
        assertEquals(expected.productId(), actual.productId());
        assertEquals(0, expected.quantity().compareTo(actual.quantity()));
        assertEquals(0, expected.unitPrice().compareTo(actual.unitPrice()));
        assertEquals(0, expected.unitCost().compareTo(actual.unitCost()));
    }

    @Test
    void saveAssignsId() {
        SaleItem saved = saleItemDao.save(new SaleItem(
                null, saleId, productId,
                new BigDecimal("2.5"),
                new BigDecimal("1.50"),
                new BigDecimal("0.80")
        ));

        assertNotNull(saved.id());
        assertTrue(saved.id() > 0);
    }

    @Test
    void findAllBySaleIdReturnsItems() {
        Long secondProductId = createProduct("Hruška");
        Long otherSaleId = saleDao.save(
                new Sale(null, userId, LocalDate.of(2026, 12, 2))
        ).id();

        SaleItem first = saleItemDao.save(new SaleItem(
                null, saleId, productId,
                new BigDecimal("2.5"),
                new BigDecimal("1.50"),
                new BigDecimal("0.80")
        ));

        SaleItem second = saleItemDao.save(new SaleItem(
                null, saleId, secondProductId,
                new BigDecimal("1"),
                new BigDecimal("2.20"),
                new BigDecimal("0.80")
        ));

        saleItemDao.save(new SaleItem(
                null, otherSaleId, productId,
                new BigDecimal("3"),
                new BigDecimal("1.50"),
                new BigDecimal("0.80")
        ));

        List<SaleItem> items = saleItemDao.findAllBySaleId(saleId);

        assertEquals(2, items.size());
        assertSameItem(first, items.get(0));
        assertSameItem(second, items.get(1));
    }

    @Test
    void sameProductTwiceInSaleFails() {
        SaleItem item = new SaleItem(
                null, saleId, productId,
                new BigDecimal("2"),
                new BigDecimal("1.50"),
                new BigDecimal("0.80")
        );

        saleItemDao.save(item);

        assertThrows(DuplicateKeyException.class,
                () -> saleItemDao.save(item));
    }
}