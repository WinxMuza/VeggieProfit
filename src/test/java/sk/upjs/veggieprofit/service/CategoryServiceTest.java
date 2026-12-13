package sk.upjs.veggieprofit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.CategoryDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlCategoryDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlUserDao;
import sk.upjs.veggieprofit.entity.Category;
import sk.upjs.veggieprofit.entity.User;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CategoryServiceTest {

    private CategoryService categoryService;
    private CategoryDao categoryDao;
    private Long userId;

    @BeforeEach
    void setUp() {
        var jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        categoryDao = new MysqlCategoryDao(jdbc);
        categoryService = new CategoryService(categoryDao);
        userId = createUser();
    }

    private Long createUser() {
        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        return new MysqlUserDao(TestFactory.INSTANCE.getJdbcTemplate()).save(new User(null, name, "hash123", null)).id();
    }

    @Test
    void createSavesTrimmedName() {
        categoryService.create(userId, "  Bylinky  ");
        assertEquals("Bylinky", categoryService.getCategories(userId).getFirst().name());
    }

    @Test
    void createBlankNameFails() {
        assertThrows(IllegalArgumentException.class, () -> categoryService.create(userId, "  "));
    }

    @Test
    void createDuplicateGivesFriendlyMessage() {
        categoryService.create(userId, "Bylinky");

        var e = assertThrows(IllegalArgumentException.class, () -> categoryService.create(userId, "Bylinky"));
        assertEquals("Kategória s týmto názvom už existuje!", e.getMessage());
    }

    @Test
    void renameChangesName() {
        Category created = categoryService.create(userId, "Bylinky");
        categoryService.rename(userId, created.id(), "Čerstvé bylinky");

        assertEquals("Čerstvé bylinky", categoryService.getCategories(userId).getFirst().name());
    }

    @Test
    void renameDefaultCategoryFails() {
        Category ovocie = categoryDao.save(new Category(null, userId, "Ovocie"));

        assertThrows(IllegalArgumentException.class, () -> categoryService.rename(userId, ovocie.id(), "Fruit"));
        assertEquals("Ovocie", categoryService.getCategories(userId).getFirst().name());
    }

    @Test
    void renameForeignCategoryFails() {
        Category mine = categoryService.create(userId, "Bylinky");
        Long otherUserId = createUser();

        assertThrows(IllegalArgumentException.class, () -> categoryService.rename(otherUserId, mine.id(), "Hack"));
        assertEquals("Bylinky", categoryService.getCategories(userId).getFirst().name());
    }
}