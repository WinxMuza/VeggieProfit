package sk.upjs.veggieprofit.dao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.mysql.MysqlUserDao;
import sk.upjs.veggieprofit.entity.User;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class MysqlUserDaoTest {
    private UserDao userDao;

    @BeforeEach
    void setUp() {
        userDao = new MysqlUserDao(TestFactory.INSTANCE.getJdbcTemplate());     //pred kazdym testom vytvori DAO nad testovacou databazou
    }

    private String uniqueName() {
        return "test" + UUID.randomUUID().toString().substring(0, 8);   //vrati nahodne meno pre testy
    }

    @Test
    void saveAssignsId() {
        User user = new User(null, uniqueName(), "hash123", null);
        User saved = userDao.save(user);
        assertNotNull(saved.id());              //overime ci po ulozeni ma pouzivatel id z databazy
        assertTrue(saved.id() > 0);
    }

    @Test
    void findByUsernameReturnsSavedUser() {
        String name = uniqueName();
        User saved = userDao.save(new User(null, name, "hash123", null));
        User found = userDao.findByUsername(name);

        assertNotNull(found);
        assertEquals(saved.id(), found.id());
        assertEquals(name, found.username());
        assertEquals("hash123", found.passwordHash());      //ulozeneho pouzivatela najdeme podla mena
        assertNotNull(found.createdAt());
    }

    @Test
    void findByUsernameReturnsNullIfNotExists() {
        User found = userDao.findByUsername(uniqueName());      //neexistujuce meno vrati null
        assertNull(found);
    }
}
