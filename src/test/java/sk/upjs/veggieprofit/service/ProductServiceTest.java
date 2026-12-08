package sk.upjs.veggieprofit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.*;
import sk.upjs.veggieprofit.dao.mysql.*;
import sk.upjs.veggieprofit.entity.Category;
import sk.upjs.veggieprofit.entity.ExpenseCategory;
import sk.upjs.veggieprofit.entity.Product;
import sk.upjs.veggieprofit.entity.User;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ProductServiceTest {

    private JdbcTemplate jdbc;
    private ProductService productService;
    private ProductDao productDao;
    private CategoryDao categoryDao;
    private UserDao userDao;
    private ExpenseCategoryDao expenseCategoryDao;

    private Long userId;
    private Long categoryId;

    // Pred kazdym testom: novy pouzivatel, jeho kategoria a kategoria vydavkov "Odpis tovaru"
    @BeforeEach
    void setUp() {
        jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        productDao = new MysqlProductDao(jdbc);
        categoryDao = new MysqlCategoryDao(jdbc);
        userDao = new MysqlUserDao(jdbc);
        expenseCategoryDao = new MysqlExpenseCategoryDao(jdbc);
        productService = new ProductService(productDao, categoryDao, expenseCategoryDao,
                new MysqlExpenseDao(jdbc), TestFactory.INSTANCE.getTransactionTemplate());

        userId = createUser();
        categoryId = categoryDao.save(new Category(null, userId, "Ovocie")).id();
        expenseCategoryDao.save(new ExpenseCategory(null, userId, "Odpis tovaru"));
    }

    // Vytvori testovacieho pouzivatela s unikatnym menom a vrati jeho id
    private Long createUser() {
        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        return userDao.save(new User(null, name, "hash123", null)).id();
    }

    // Skratka na vytvorenie cisla BigDecimal z textu
    private BigDecimal num(String value) {
        return new BigDecimal(value);
    }

    // Novy produkt sa ulozi so zasobou 0, je aktivny a nazov sa oreze o medzery
    @Test
    void createSavesProductWithZeroStock() {
        Product created = productService.create(userId, categoryId, "  Jablko  ", num("1.49"), num("5"));

        Product found = productDao.findById(created.id());
        assertEquals("Jablko", found.name());
        assertEquals(0, found.stock().signum());
        assertTrue(found.active());
    }

    // Prazdny nazov sa neulozi
    @Test
    void createBlankNameFails() {
        assertThrows(IllegalArgumentException.class,
                () -> productService.create(userId, categoryId, "   ", num("1.49"), num("5")));
    }

    // Do cudzej kategorie nemozem pridat produkt
    @Test
    void createInForeignCategoryFails() {
        Long otherUserId = createUser();
        Long foreignCategoryId = categoryDao.save(new Category(null, otherUserId, "Ovocie")).id();

        assertThrows(IllegalArgumentException.class,
                () -> productService.create(userId, foreignCategoryId, "Jablko", num("1.49"), num("5")));
    }

    // Chyba databazy (UNIQUE) sa zmeni na zrozumitelnu spravu pre pouzivatela
    @Test
    void createDuplicateNameGivesFriendlyMessage() {
        productService.create(userId, categoryId, "Jablko", num("1.49"), num("5"));

        var e = assertThrows(IllegalArgumentException.class,
                () -> productService.create(userId, categoryId, "Jablko", num("2.00"), num("5")));
        assertEquals("Produkt s týmto názvom už v kategórii existuje!", e.getMessage());
    }

    // Cudzi pouzivatel nemoze upravit moj produkt
    @Test
    void updateForeignProductFails() {
        Product mine = productService.create(userId, categoryId, "Jablko", num("1.49"), num("5"));
        Long otherUserId = createUser();
        Long otherCategoryId = categoryDao.save(new Category(null, otherUserId, "Ovocie")).id();

        assertThrows(IllegalArgumentException.class,
                () -> productService.update(otherUserId, mine.id(), otherCategoryId,
                        "Hack", num("0.01"), num("0")));

        // Produkt ostal nezmeneny
        assertEquals("Jablko", productDao.findById(mine.id()).name());
    }

    // Deaktivovany produkt ma active = false
    @Test
    void deactivateSetsProductInactive() {
        Product created = productService.create(userId, categoryId, "Jablko", num("1.49"), num("5"));

        productService.deactivate(userId, created.id());

        assertFalse(productDao.findById(created.id()).active());
    }

    // Do zoznamu "treba doobjednat" patria iba aktivne produkty so zasobou pod minimom
    @Test
    void getLowStockProductsReturnsOnlyActiveBelowMinimum() {
        // Zasoba noveho produktu je 0
        Product low = productService.create(userId, categoryId, "Jablko", num("1.49"), num("5"));   // 0 < 5 -> nizka
        productService.create(userId, categoryId, "Hruška", num("1.99"), num("0"));                // 0 < 0 nie -> OK
        Product inactive = productService.create(userId, categoryId, "Slivka", num("2.49"), num("5"));
        productService.deactivate(userId, inactive.id());                                          // neaktivny -> nezobrazit

        List<Product> result = productService.getLowStockProducts(userId);

        assertEquals(1, result.size());
        assertEquals(low.id(), result.getFirst().id());
    }

    // Odpis vynuluje zasobu a vytvori vydavok = zasoba x priemerna nakupna cena
    @Test
    void writeOffClearsStockAndCreatesExpense() {
        Product product = productDao.save(new Product(null, categoryId, "Hruška",
                num("1.99"), num("5"), num("2.5"), num("0.80"), true));

        productService.writeOff(userId, product.id());

        assertEquals(0, productDao.findById(product.id()).stock().signum());
        BigDecimal amount = jdbc.queryForObject(
                "SELECT e.amount FROM expense e "
                        + "JOIN expense_category c ON c.id = e.expense_category_id "
                        + "WHERE c.user_id = ?", BigDecimal.class, userId);
        assertEquals(0, num("2.00").compareTo(amount));   // 2.5 x 0.80
    }

    // Produkt bez zasoby sa odpisat neda
    @Test
    void writeOffWithoutStockFails() {
        Product product = productService.create(userId, categoryId, "Hruška", num("1.99"), num("5"));

        assertThrows(IllegalArgumentException.class,
                () -> productService.writeOff(userId, product.id()));
    }
}