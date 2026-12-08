package sk.upjs.veggieprofit.dao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.mysql.MysqlCategoryDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlProductDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlUserDao;
import sk.upjs.veggieprofit.entity.Category;
import sk.upjs.veggieprofit.entity.Product;
import sk.upjs.veggieprofit.entity.User;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class MysqlProductDaoTest {
    private ProductDao productDao;
    private CategoryDao categoryDao;
    private UserDao userDao;

    private Long userId;
    private Long categoryId;

    @BeforeEach
    void setUp() {
        var jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        productDao = new MysqlProductDao(jdbc);
        categoryDao = new MysqlCategoryDao(jdbc);
        userDao = new MysqlUserDao(jdbc);

        userId = createUser();
        categoryId = createCategory(userId, "Ovocie");
    }

    private Long createUser() {
        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        return userDao.save(new User(null, name, "hash123", null)).id();
    }

    private Long createCategory(Long ownerId, String name) {
        return categoryDao.save(new Category(null, ownerId, name)).id();
    }

    private Product newProduct(Long catId, String name, String price) {
        return new Product(null, catId, name, new BigDecimal(price),
                new BigDecimal("5"), BigDecimal.ZERO, BigDecimal.ZERO, true);
    }

    private void assertSameNumber(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "Očakávané " + expected + ", ale bolo " + actual);
    }

    @Test
    void saveAssignsId() {
        Product saved = productDao.save(newProduct(categoryId, "Jablko", "1.49"));

        assertNotNull(saved.id());
        assertTrue(saved.id() > 0);
    }

    @Test
    void findByIdReturnsSavedProduct() {
        Product saved = productDao.save(newProduct(categoryId, "Jablko", "1.49"));
        Product found = productDao.findById(saved.id());

        assertNotNull(found);
        assertEquals("Jablko", found.name());
        assertEquals(categoryId, found.categoryId());
        assertSameNumber("1.49", found.salePrice());
        assertSameNumber("5", found.minStock());
        assertSameNumber("0", found.stock());
        assertTrue(found.active());
    }

    @Test
    void findByIdReturnsNullWhenNotExists() {
        assertNull(productDao.findById(-1L));
    }

    @Test
    void findAllByUserIdReturnsOnlyOwnProducts() {
        Long otherUserId = createUser();
        Long otherCategoryId = createCategory(otherUserId, "Ovocie");
        productDao.save(newProduct(categoryId, "Jablko", "1.49"));
        productDao.save(newProduct(otherCategoryId, "Cudzí banán", "0.99"));
        List<Product> products = productDao.findAllByUserId(userId);

        assertEquals(1, products.size());
        assertEquals("Jablko", products.getFirst().name());
    }

    @Test
    void updateChangesDataButNotStock() {
        Product saved = productDao.save(new Product(null, categoryId, "Jablko",
                new BigDecimal("1.49"), new BigDecimal("5"),
                new BigDecimal("10"), new BigDecimal("0.80"), true));

        productDao.update(new Product(saved.id(), categoryId, "Jablko červené",
                new BigDecimal("1.99"), new BigDecimal("3"),
                new BigDecimal("999"), new BigDecimal("999"), true));

        Product found = productDao.findById(saved.id());
        assertEquals("Jablko červené", found.name());
        assertSameNumber("1.99", found.salePrice());
        assertSameNumber("3", found.minStock());
        assertSameNumber("10", found.stock());
        assertSameNumber("0.80", found.avgCost());
    }

    @Test
    void setActiveDeactivatesAndActivatesProduct() {
        Product saved = productDao.save(newProduct(categoryId, "Jablko", "1.49"));

        productDao.setActive(saved.id(), false);
        assertFalse(productDao.findById(saved.id()).active());

        productDao.setActive(saved.id(), true);
        assertTrue(productDao.findById(saved.id()).active());
    }

    @Test
    void updateStockAndAvgCostChangesBoth() {
        Product saved = productDao.save(newProduct(categoryId, "Jablko", "1.49"));

        productDao.updateStockAndAvgCost(saved.id(), new BigDecimal("30"), new BigDecimal("0.9333"));

        Product found = productDao.findById(saved.id());
        assertSameNumber("30", found.stock());
        assertSameNumber("0.9333", found.avgCost());
    }
}
