package sk.upjs.veggieprofit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.*;
import sk.upjs.veggieprofit.dao.mysql.*;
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

class SaleServiceTest {

    private JdbcTemplate jdbc;
    private SaleService saleService;
    private SaleItemDao saleItemDao;
    private ProductDao productDao;
    private CategoryDao categoryDao;
    private UserDao userDao;

    private Long userId;
    private Long categoryId;
    private Product product;

    @BeforeEach
    void setUp() {
        jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        productDao = new MysqlProductDao(jdbc);
        categoryDao = new MysqlCategoryDao(jdbc);
        userDao = new MysqlUserDao(jdbc);
        saleItemDao = new MysqlSaleItemDao(jdbc);

        var transactionTemplate = TestFactory.INSTANCE.getTransactionTemplate();

        ProductService productService = new ProductService(productDao, categoryDao, new MysqlExpenseCategoryDao(jdbc), new MysqlExpenseDao(jdbc), transactionTemplate);
        saleService = new SaleService(new MysqlSaleDao(jdbc), saleItemDao, productDao, productService, transactionTemplate);

        userId = createUser();
        categoryId = categoryDao.save(new Category(null, userId, "Ovocie")).id();

        product = createProduct(categoryId, "Jablko", "10", true);
    }

    private Long createUser() {
        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        return userDao.save(new User(null, name, "hash123", null)).id();
    }

    private BigDecimal num(String value) {
        return new BigDecimal(value);
    }

    private Product createProduct(Long catId, String name, String stock, boolean active) {
        return productDao.save(new Product(null, catId, name, num("1.50"), num("5"), num(stock), num("0.80"), active));
    }

    //overi ze pouzivatel' nema v databaze ziadny predaj pri chybe sa nic neulozilo
    private void assertNoSales() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM sale WHERE user_id = ?", Integer.class, userId);
        assertEquals(0, count.intValue());
    }

    @Test
    void createSaleDecreasesStockAndStoresUnitCost() {
        Sale sale = saleService.createSale(userId, LocalDate.now(), List.of(new SaleLine(product, num("2.5"), num("1.50"))));

        Product updated = productDao.findById(product.id());
        assertEquals(0, num("7.5").compareTo(updated.stock()));

        List<SaleItem> items = saleItemDao.findAllBySaleId(sale.id());
        assertEquals(1, items.size());

        SaleItem item = items.getFirst();
        assertEquals(product.id(), item.productId());
        assertEquals(0, num("2.5").compareTo(item.quantity()));
        assertEquals(0, num("1.50").compareTo(item.unitPrice()));
        assertEquals(0, num("0.80").compareTo(item.unitCost()));
    }

    @Test
    void moreThanStockFailsAndSavesNothing() {
        assertThrows(IllegalArgumentException.class, () -> saleService.createSale(userId, LocalDate.now(),
                        List.of(new SaleLine(product, num("15"), num("1.50")))));

        Product unchanged = productDao.findById(product.id());
        assertEquals(0, num("10").compareTo(unchanged.stock()));
        assertNoSales();
    }

    @Test
    void sameProductTwiceIsMerged() {
        Sale sale = saleService.createSale(userId, LocalDate.now(),
                List.of(new SaleLine(product, num("2"), num("1.50")), new SaleLine(product, num("3"), num("1.50"))));

        List<SaleItem> items = saleItemDao.findAllBySaleId(sale.id());
        assertEquals(1, items.size());
        assertEquals(0, num("5").compareTo(items.getFirst().quantity()));

        Product updated = productDao.findById(product.id());
        assertEquals(0, num("5").compareTo(updated.stock()));
    }

    @Test
    void foreignProductFails() {
        Long otherUserId = createUser();
        Long otherCategoryId = categoryDao.save(new Category(null, otherUserId, "Ovocie")).id();

        Product foreign = createProduct(otherCategoryId, "Cudzie jablko", "10", true);

        assertThrows(IllegalArgumentException.class, () -> saleService.createSale(userId, LocalDate.now(),
                        List.of(new SaleLine(foreign, num("2"), num("1.50")))));

        assertEquals(0, num("10").compareTo(productDao.findById(foreign.id()).stock()));
        assertNoSales();
    }

    @Test
    void inactiveProductFails() {
        productDao.setActive(product.id(), false);

        assertThrows(IllegalArgumentException.class, () -> saleService.createSale(userId, LocalDate.now(),
                        List.of(new SaleLine(product, num("2"), num("1.50")))));

        assertEquals(0, num("10").compareTo(productDao.findById(product.id()).stock()));
        assertNoSales();
    }

    @Test
    void emptyCartFails() {
        assertThrows(IllegalArgumentException.class, () -> saleService.createSale(userId, LocalDate.now(), List.of()));

        assertNoSales();
    }

    @Test
    void futureDateFails() {
        assertThrows(IllegalArgumentException.class, () -> saleService.createSale(userId, LocalDate.now().plusDays(1),
                        List.of(new SaleLine(product, num("2"), num("1.50")))));
        assertNoSales();
    }

    @Test
    void sellableProductsExcludeInactiveAndEmpty() {
        createProduct(categoryId, "Hruška", "0", true);
        createProduct(categoryId, "Slivka", "10", false);

        Long otherUserId = createUser();
        Long otherCategoryId = categoryDao.save(new Category(null, otherUserId, "Ovocie")).id();

        createProduct(otherCategoryId, "Cudzí banán", "10", true);

        List<Product> products = saleService.getSellableProducts(userId);

        assertEquals(1, products.size());
        assertEquals(product.id(), products.getFirst().id());
    }

    @Test
    void differentPriceFromCatalogFailsAndSavesNothing() {
        SaleLine line = new SaleLine(product, num("2"), num("0.50"));
        assertThrows(IllegalArgumentException.class, () -> saleService.createSale(userId, LocalDate.now(), List.of(line)));
        assertNoSales();
        assertEquals(0, num("10").compareTo(productDao.findById(product.id()).stock()));
    }

    //ked ulozenie polozky zlyha, rollback zrusi cely predaj a zasoba sa nezmeni
    @Test
    void failureRollsBackEverything() {
        //DAO, ktore pri ulozeni polozky vzdy vyhodi chybu (simulacia chyby databazy)
        SaleItemDao failingItemDao = new SaleItemDao() {
            @Override
            public SaleItem save(SaleItem saleItem) {
                throw new RuntimeException("Simulovaná chyba databázy");
            }

            @Override
            public List<SaleItem> findAllBySaleId(Long saleId) {
                return List.of();
            }
        };
        var transactionTemplate = TestFactory.INSTANCE.getTransactionTemplate();
        ProductService productService = new ProductService(productDao, categoryDao, new MysqlExpenseCategoryDao(jdbc), new MysqlExpenseDao(jdbc), transactionTemplate);
        SaleService failingService = new SaleService(new MysqlSaleDao(jdbc), failingItemDao, productDao, productService, transactionTemplate);

        assertThrows(RuntimeException.class, () -> failingService.createSale(userId, LocalDate.now(),
                List.of(new SaleLine(product, num("2"), num("1.50")))));

        //zasoba ostala 10 a predaj sa uz stihol ulozit', ale rollback ho zrusil
        assertEquals(0, num("10").compareTo(productDao.findById(product.id()).stock()));
        assertNoSales();
    }
}
