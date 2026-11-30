package sk.upjs.veggieprofit.dao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.entity.Category;
import sk.upjs.veggieprofit.entity.User;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class MysqlCategoryDaoTest {
    private CategoryDao categoryDao;
    private UserDao userDao;
    private Long userId;

    @BeforeEach
    void setUp(){
        var jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        categoryDao = new MysqlCategoryDao(jdbc);
        userDao = new MysqlUserDao(jdbc);
        userId = createUser();
    }

    private Long createUser(){
        String name = "test" + UUID.randomUUID().toString().substring(0,8);
        return userDao.save(new User(null, name, "hash123", null)).id();
    }

    @Test
    void saveAssignsId(){
        Category saved = categoryDao.save(new Category(null, userId, "Ovocie"));
        assertNotNull(saved.id());
        assertEquals("Ovocie", saved.name());
        assertEquals(userId,saved.userId());

    }

    @Test
    void findAllByUserIdReturnsOnlyOwnCategories(){
        Long otherUserId = createUser();
        categoryDao.save(new Category(null, userId, "Ovocie"));
        categoryDao.save(new Category(null, otherUserId, "Zelenina"));
        List<Category> categoryList = categoryDao.findAllByUserId(userId);
        assertEquals(1, categoryList.size());
        assertEquals("Ovocie", categoryList.getFirst().name());
    }

    @Test
    void findAllByUserIdIsSortedByName(){
        categoryDao.save(new Category(null, userId , "Zelenina"));
        categoryDao.save(new Category(null, userId , "Ovocie"));
        List<Category> categoryList = categoryDao.findAllByUserId(userId);
        assertEquals("Ovocie", categoryList.getFirst().name());
        assertEquals("Zelenina", categoryList.get(1).name());
    }

    @Test
    void saveDuplicateNameForSameUserFail() {
        categoryDao.save(new Category(null, userId, "Ovocie"));
        assertThrows(Exception.class, () -> categoryDao.save(new Category(null, userId, "Ovocie")));

    }

    @Test
    void sameNameForDifferentUsersIsAllowed() {
        Long otherUserId = createUser();
        categoryDao.save(new Category(null, userId, "Ovocie"));
        assertDoesNotThrow(() -> categoryDao.save(new Category(null, otherUserId, "Ovocie")));

    }

    @Test
    void updateRenamesCategory(){
        Category saved = categoryDao.save(new Category(null, userId, "Ovocia"));
        categoryDao.update(new Category(saved.id(), userId, "Ovociaaa"));
        List<Category> categoryList = categoryDao.findAllByUserId(userId);
        assertEquals("Ovociaaa", categoryList.getFirst().name());
    }

    @Test
    void deleteRemovesCategory() {
        Category saved = categoryDao.save(new Category(null,userId, "Ovocie"));
        categoryDao.delete(saved.id());
        assertTrue(categoryDao.findAllByUserId(userId).isEmpty());
    }
}
