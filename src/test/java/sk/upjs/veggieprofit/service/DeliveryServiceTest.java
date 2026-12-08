package sk.upjs.veggieprofit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.*;
import sk.upjs.veggieprofit.dao.mysql.*;
import sk.upjs.veggieprofit.entity.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DeliveryServiceTest {

    private JdbcTemplate jdbc;
    private DeliveryService deliveryService;
    private ProductDao productDao;
    private SupplierDao supplierDao;
    private DeliveryItemDao deliveryItemDao;
    private CategoryDao categoryDao;

    private Long userId;
    private Long supplierId;
    private Long categoryId;
    private Product apple;   // zasoba 10, priemerna cena 0.80

    // Pred kazdym testom: pouzivatel, dodavatel, kategoria a produkt so zasobou
    @BeforeEach
    void setUp() {
        jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        productDao = new MysqlProductDao(jdbc);
        supplierDao = new MysqlSupplierDao(jdbc);
        deliveryItemDao = new MysqlDeliveryItemDao(jdbc);
        categoryDao = new MysqlCategoryDao(jdbc);
        deliveryService = createService(deliveryItemDao);

        userId = createUser();
        supplierId = supplierDao.save(new Supplier(null, userId, "Farma", null, null, true)).id();
        categoryId = categoryDao.save(new Category(null, userId, "Ovocie")).id();
        apple = productDao.save(new Product(null, categoryId, "Jablko", num("1.49"), num("5"),
                num("10"), num("0.80"), true));
    }

    // Vytvori sluzbu s danym DeliveryItemDao (v teste rollbacku podstrcime pokazene)
    private DeliveryService createService(DeliveryItemDao itemDao) {
        var productService = new ProductService(productDao, categoryDao, new MysqlExpenseCategoryDao(jdbc),
                new MysqlExpenseDao(jdbc), TestFactory.INSTANCE.getTransactionTemplate());
        return new DeliveryService(new MysqlDeliveryDao(jdbc), itemDao, productDao, productService,
                supplierDao, TestFactory.INSTANCE.getTransactionTemplate());
    }

    // Vytvori testovacieho pouzivatela a vrati jeho id
    private Long createUser() {
        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        return new MysqlUserDao(jdbc).save(new User(null, name, "hash123", null)).id();
    }

    private BigDecimal num(String value) {
        return new BigDecimal(value);
    }

    // Vazeny priemer: 10 kg po 0.80 + 20 kg po 1.00 = 28 / 30 = 0.9333
    @Test
    void newAverageCostIsWeightedAverage() {
        BigDecimal result = DeliveryService.newAverageCost(num("10"), num("0.80"), num("20"), num("1.00"));
        assertEquals(0, num("0.9333").compareTo(result));
    }

    // Dodavka zvysi zasobu, prepocita priemernu cenu a ulozi polozky
    @Test
    void createDeliveryIncreasesStockAndRecalculatesAvgCost() {
        Delivery delivery = deliveryService.createDelivery(userId, supplierId, LocalDate.now(),
                List.of(new DeliveryLine(apple, num("20"), num("1.00"))));

        Product found = productDao.findById(apple.id());
        assertEquals(0, num("30").compareTo(found.stock()));
        assertEquals(0, num("0.9333").compareTo(found.avgCost()));
        assertEquals(1, deliveryItemDao.findAllByDeliveryId(delivery.id()).size());
    }

    // Prva dodavka produktu so zasobou 0: priemerna cena = cena dodavky
    @Test
    void firstDeliverySetsAvgCostToPrice() {
        Product pear = productDao.save(new Product(null, categoryId, "Hruška", num("1.99"), num("5"),
                BigDecimal.ZERO, BigDecimal.ZERO, true));

        deliveryService.createDelivery(userId, supplierId, LocalDate.now(),
                List.of(new DeliveryLine(pear, num("5"), num("1.20"))));

        Product found = productDao.findById(pear.id());
        assertEquals(0, num("5").compareTo(found.stock()));
        assertEquals(0, num("1.20").compareTo(found.avgCost()));
    }

    // Cudzi dodavatel nejde
    @Test
    void foreignSupplierFails() {
        Long otherUserId = createUser();
        Long foreignSupplierId = supplierDao.save(new Supplier(null, otherUserId, "Cudzí", null, null, true)).id();

        assertThrows(IllegalArgumentException.class, () -> deliveryService.createDelivery(userId,
                foreignSupplierId, LocalDate.now(), List.of(new DeliveryLine(apple, num("5"), num("1.00")))));
    }

    // Neaktivny dodavatel nejde
    @Test
    void inactiveSupplierFails() {
        supplierDao.setActive(supplierId, false);

        assertThrows(IllegalArgumentException.class, () -> deliveryService.createDelivery(userId,
                supplierId, LocalDate.now(), List.of(new DeliveryLine(apple, num("5"), num("1.00")))));
    }

    // Neaktivny produkt sa objednat neda
    @Test
    void inactiveProductFails() {
        productDao.setActive(apple.id(), false);

        assertThrows(IllegalArgumentException.class, () -> deliveryService.createDelivery(userId,
                supplierId, LocalDate.now(), List.of(new DeliveryLine(apple, num("5"), num("1.00")))));
    }

    // Ten isty produkt dvakrat v jednej dodavke nejde
    @Test
    void sameProductTwiceFails() {
        assertThrows(IllegalArgumentException.class, () -> deliveryService.createDelivery(userId,
                supplierId, LocalDate.now(), List.of(
                        new DeliveryLine(apple, num("5"), num("1.00")),
                        new DeliveryLine(apple, num("3"), num("0.90")))));
    }

    // Prazdna dodavka, nulove mnozstvo a datum v buducnosti nejdu
    @Test
    void invalidInputFails() {
        assertThrows(IllegalArgumentException.class, () -> deliveryService.createDelivery(userId,
                supplierId, LocalDate.now(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> deliveryService.createDelivery(userId,
                supplierId, LocalDate.now(), List.of(new DeliveryLine(apple, num("0"), num("1.00")))));
        assertThrows(IllegalArgumentException.class, () -> deliveryService.createDelivery(userId,
                supplierId, LocalDate.now().plusDays(1), List.of(new DeliveryLine(apple, num("5"), num("1.00")))));
    }

    // TRANSAKCIA: ak zlyha ulozenie polozky, zasoba ani priemerna cena sa nezmenia
    @Test
    void failureRollsBackEverything() {
        // Falosne DAO, ktore pri ukladani polozky vzdy spadne
        DeliveryItemDao failingItemDao = new DeliveryItemDao() {
            @Override
            public DeliveryItem save(DeliveryItem item) {
                throw new RuntimeException("Simulovaná chyba databázy");
            }

            @Override
            public List<DeliveryItem> findAllByDeliveryId(Long deliveryId) {
                return List.of();
            }
        };
        DeliveryService failingService = createService(failingItemDao);

        assertThrows(RuntimeException.class, () -> failingService.createDelivery(userId, supplierId,
                LocalDate.now(), List.of(new DeliveryLine(apple, num("20"), num("1.00")))));

        // Zasoba a cena ostali povodne a dodavka sa neulozila
        Product found = productDao.findById(apple.id());
        assertEquals(0, num("10").compareTo(found.stock()));
        assertEquals(0, num("0.80").compareTo(found.avgCost()));
        Integer deliveries = jdbc.queryForObject(
                "SELECT COUNT(*) FROM delivery WHERE supplier_id = ?", Integer.class, supplierId);
        assertEquals(0, deliveries);
    }
}