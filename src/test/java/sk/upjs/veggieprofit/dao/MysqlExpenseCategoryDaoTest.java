package sk.upjs.veggieprofit.dao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.entity.ExpenseCategory;
import sk.upjs.veggieprofit.entity.User;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MysqlExpenseCategoryDaoTest {

    private ExpenseCategoryDao expenseCategoryDao;
    private UserDao userDao;
    private Long userId;

    @BeforeEach
    void setUp() {
        var jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        expenseCategoryDao = new MysqlExpenseCategoryDao(jdbc);
        userDao = new MysqlUserDao(jdbc);
        userId = createUser();
    }

    private Long createUser() {
        String name = "test" + UUID.randomUUID().toString().substring(0, 8);
        return userDao.save(new User(null, name, "hash123", null)).id();
    }

    @Test
    void saveAssignsId() {
        ExpenseCategory saved = expenseCategoryDao.save(new ExpenseCategory(null, userId, "Najomne"));

        assertNotNull(saved.id());
        assertEquals("Najomne", saved.name());
        assertEquals(userId, saved.userId());
    }

    @Test
    void findAllByUserIdReturnsOnlyOwnCategories() {
        Long otherUserId = createUser();
        expenseCategoryDao.save(new ExpenseCategory(null, userId, "Najomne"));
        expenseCategoryDao.save(new ExpenseCategory(null, otherUserId, "Cudzia"));

        List<ExpenseCategory> categories = expenseCategoryDao.findAllByUserId(userId);

        assertEquals(1, categories.size());
        assertEquals("Najomne", categories.getFirst().name());
    }

    @Test
    void findAllByUserIdIsSortedByName() {
        expenseCategoryDao.save(new ExpenseCategory(null, userId, "Najomne"));
        expenseCategoryDao.save(new ExpenseCategory(null, userId, "Doprava"));

        List<ExpenseCategory> categories = expenseCategoryDao.findAllByUserId(userId);

        assertEquals("Doprava", categories.get(0).name());
        assertEquals("Najomne", categories.get(1).name());
    }

    @Test
    void saveDuplicateNameForSameUserFails() {
        expenseCategoryDao.save(new ExpenseCategory(null, userId, "Najomne"));

        assertThrows(Exception.class,
                () -> expenseCategoryDao.save(new ExpenseCategory(null, userId, "Najomne")));
    }

    @Test
    void sameNameForDifferentUsersIsAllowed() {
        Long otherUserId = createUser();
        expenseCategoryDao.save(new ExpenseCategory(null, userId, "Najomne"));

        assertDoesNotThrow(
                () -> expenseCategoryDao.save(new ExpenseCategory(null, otherUserId, "Najomne")));
    }

    @Test
    void updateRenamesCategory() {
        ExpenseCategory saved = expenseCategoryDao.save(new ExpenseCategory(null, userId, "Najomne"));

        expenseCategoryDao.update(new ExpenseCategory(saved.id(), userId, "Prenajom"));

        List<ExpenseCategory> categories = expenseCategoryDao.findAllByUserId(userId);
        assertEquals("Prenajom", categories.getFirst().name());
    }

    @Test
    void deleteRemovesCategory() {
        ExpenseCategory saved = expenseCategoryDao.save(new ExpenseCategory(null, userId, "Najomne"));

        expenseCategoryDao.delete(saved.id());

        assertTrue(expenseCategoryDao.findAllByUserId(userId).isEmpty());
    }

    @Test
    void findByUserIdAndNameReturnsCategory() {
        ExpenseCategory saved = expenseCategoryDao.save(new ExpenseCategory(null, userId, "Odpis tovaru"));

        ExpenseCategory found = expenseCategoryDao.findByUserIdAndName(userId, "Odpis tovaru");

        assertNotNull(found);
        assertEquals(saved.id(), found.id());
        assertEquals("Odpis tovaru", found.name());
    }

    @Test
    void findByUserIdAndNameReturnsNullWhenNotExists() {
        assertNull(expenseCategoryDao.findByUserIdAndName(userId, "Neexistuje"));
    }

    @Test
    void findByUserIdAndNameIgnoresOtherUsers() {
        Long otherUserId = createUser();
        expenseCategoryDao.save(new ExpenseCategory(null, otherUserId, "Odpis tovaru"));

        assertNull(expenseCategoryDao.findByUserIdAndName(userId, "Odpis tovaru"));
    }
}