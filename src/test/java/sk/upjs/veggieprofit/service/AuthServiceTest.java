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
    private UserDao userDao;
    private CategoryDao categoryDao;
    private ExpenseCategoryDao expenseCategoryDao;
    private AuthService authService;

    @BeforeEach
    void setUp(){
        var jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        userDao = new MysqlUserDao(jdbc);
        categoryDao = new MysqlCategoryDao(jdbc);
        expenseCategoryDao = new MysqlExpenseCategoryDao(jdbc);
        authService = new AuthService(userDao, categoryDao, expenseCategoryDao, TestFactory.INSTANCE.getTransactionTemplate());
    }

    @AfterEach
    void tearDown(){
        Session.INSTANCE.logout();
    }

    private String uniqueName(){
        return "test" + UUID.randomUUID().toString().substring(0,8);
    }

    @Test
    void registerCreatesUserWithDefaultCategories() {
        User user = authService.register(uniqueName(), "heslo1234");

        List<String> categories = categoryDao.findAllByUserId(user.id()).stream().map(Category::name).toList();
        List<String> expenseCategories = expenseCategoryDao.findAllByUserId(user.id()).stream().map(ExpenseCategory::name).toList();

        assertEquals(2, categories.size());
        assertTrue(categories.containsAll(List.of("Ovocie", "Zelenina")));

        assertEquals(4, expenseCategories.size());
        assertTrue(expenseCategories.containsAll(List.of("Nájomné", "Energie", "Odpis tovaru", "Iné")));
    }

    @Test
    void registerStoresPasswordAsHash() {
        String name = uniqueName();
        authService.register(name, "heslo1234");

        User found = userDao.findByUsername(name);

        assertNotEquals("heslo1234", found.passwordHash());
        assertTrue(BCrypt.checkpw("heslo1234", found.passwordHash()));
    }

    @Test
    void registerBlankUsernameFails(){
        assertThrows(IllegalArgumentException.class,() -> authService.register("   ", "heslo1234"));
    }

    @Test
    void registerShortPasswordFails() {
        assertThrows(IllegalArgumentException.class, () -> authService.register(uniqueName(), "1234"));
    }

    @Test
    void registerDuplicateUsernameFails() {
        String name = uniqueName();
        authService.register(name, "heslo1234");

        assertThrows(IllegalArgumentException.class, () -> authService.register(name, "heslo123456"));
    }

    @Test
    void registerRollsBackWhenCategorySaveFails(){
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
        AuthService failingService = new AuthService(userDao, failingCategoryDao, expenseCategoryDao, TestFactory.INSTANCE.getTransactionTemplate());
        String name = uniqueName();
        assertThrows(RuntimeException.class, () -> failingService.register(name , "heslo1234"));
        assertNull(userDao.findByUsername(name));
    }

    @Test
    void loginWithCorrectPasswordSetsSession() {
        String name = uniqueName();
        authService.register(name, "heslo1234");
        authService.login(name, "heslo1234");

        assertNotNull(Session.INSTANCE.getCurrentUser());
        assertEquals(name, Session.INSTANCE.getCurrentUser().username());
    }

    @Test
    void loginWithWrongPasswordFails() {
        String name = uniqueName();
        authService.register(name, "heslo1234");
        assertThrows(IllegalArgumentException.class, () -> authService.login(name, "zle12345"));
        assertNull(Session.INSTANCE.getCurrentUser());
    }

    @Test
    void loginUnknownUserFails() {
        assertThrows(IllegalArgumentException.class, () -> authService.login(uniqueName(), "heslo1234"));
    }
}
