package sk.upjs.veggieprofit.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;
import sk.upjs.veggieprofit.Session;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.*;
import sk.upjs.veggieprofit.dao.mysql.MysqlCategoryDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlExpenseCategoryDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlUserDao;
import sk.upjs.veggieprofit.entity.Category;
import sk.upjs.veggieprofit.entity.ExpenseCategory;
import sk.upjs.veggieprofit.entity.User;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class AuthServiceTest {

    // silne heslo, ktore prejde kontrolou
    private static final String PASSWORD = "Heslo123!";

    private UserDao userDao;
    private CategoryDao categoryDao;
    private ExpenseCategoryDao expenseCategoryDao;
    private AuthService authService;

    // pred kazdym testom vytvori DAO a sluzbu nad testovacou databazou
    @BeforeEach
    void setUp() {
        var jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        userDao = new MysqlUserDao(jdbc);
        categoryDao = new MysqlCategoryDao(jdbc);
        expenseCategoryDao = new MysqlExpenseCategoryDao(jdbc);
        authService = new AuthService(userDao, categoryDao, expenseCategoryDao,
                TestFactory.INSTANCE.getTransactionTemplate());
    }

    // po kazdom teste odhlasi pouzivatela
    @AfterEach
    void tearDown() {
        Session.INSTANCE.logout();
    }

    // vrati nahodne meno, aby sa testy nebili
    private String uniqueName() {
        return "test" + UUID.randomUUID().toString().substring(0, 8);
    }

    // registracia vytvori pouzivatela aj predvolene kategorie
    @Test
    void registerCreatesUserWithDefaultCategories() {
        User user = authService.register(uniqueName(), PASSWORD);

        List<String> categories = categoryDao.findAllByUserId(user.id()).stream()
                .map(Category::name).toList();
        List<String> expenseCategories = expenseCategoryDao.findAllByUserId(user.id()).stream()
                .map(ExpenseCategory::name).toList();

        assertEquals(Category.DEFAULTS.size(), categories.size());
        assertTrue(categories.containsAll(Category.DEFAULTS));

        assertEquals(ExpenseCategory.DEFAULTS.size(), expenseCategories.size());
        assertTrue(expenseCategories.containsAll(ExpenseCategory.DEFAULTS));
    }

    // heslo sa uklada ako hash, nie ako text
    @Test
    void registerStoresPasswordAsHash() {
        String name = uniqueName();
        authService.register(name, PASSWORD);

        User found = userDao.findByUsername(name);

        assertNotEquals(PASSWORD, found.passwordHash());
        assertTrue(BCrypt.checkpw(PASSWORD, found.passwordHash()));
    }

    // prazdne meno neprejde
    @Test
    void registerBlankUsernameFails() {
        assertThrows(IllegalArgumentException.class, () -> authService.register("   ", PASSWORD));
    }

    // slabe heslo neprejde
    @Test
    void registerWeakPasswordFails() {
        assertThrows(IllegalArgumentException.class, () -> authService.register(uniqueName(), "heslo1234"));
    }

    // rovnake meno sa neda zaregistrovat dvakrat
    @Test
    void registerDuplicateUsernameFails() {
        String name = uniqueName();
        authService.register(name, PASSWORD);

        assertThrows(IllegalArgumentException.class, () -> authService.register(name, PASSWORD));
    }

    // pri chybe v kategoriach sa vrati cela registracia spat
    @Test
    void registerRollsBackWhenCategorySaveFails() {
        CategoryDao failingCategoryDao = new CategoryDao() {
            @Override
            public List<Category> findAllByUserId(Long userId) {
                return List.of();
            }

            @Override
            public Category save(Category category) {
                throw new RuntimeException("simulovana chyba databazy");
            }

            @Override
            public void update(Category category) {
            }
        };
        AuthService failingService = new AuthService(userDao, failingCategoryDao, expenseCategoryDao,
                TestFactory.INSTANCE.getTransactionTemplate());
        String name = uniqueName();

        assertThrows(RuntimeException.class, () -> failingService.register(name, PASSWORD));
        assertNull(userDao.findByUsername(name));
    }

    // spravne heslo prihlasi pouzivatela do Session
    @Test
    void loginWithCorrectPasswordSetsSession() {
        String name = uniqueName();
        authService.register(name, PASSWORD);
        authService.login(name, PASSWORD);

        assertNotNull(Session.INSTANCE.getCurrentUser());
        assertEquals(name, Session.INSTANCE.getCurrentUser().username());
    }

    // zle heslo neprihlasi
    @Test
    void loginWithWrongPasswordFails() {
        String name = uniqueName();
        authService.register(name, PASSWORD);

        assertThrows(IllegalArgumentException.class, () -> authService.login(name, "Zle12345!"));
        assertNull(Session.INSTANCE.getCurrentUser());
    }

    // neexistujuci pouzivatel sa neprihlasi
    @Test
    void loginUnknownUserFails() {
        assertThrows(IllegalArgumentException.class, () -> authService.login(uniqueName(), PASSWORD));
    }
}