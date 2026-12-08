package sk.upjs.veggieprofit.dao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.mysql.MysqlSupplierDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlUserDao;
import sk.upjs.veggieprofit.entity.Supplier;
import sk.upjs.veggieprofit.entity.User;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MysqlSupplierDaoTest {

    private SupplierDao supplierDao;
    private Long userId;

    // Pred kazdym testom: novy pouzivatel
    @BeforeEach
    void setUp() {
        var jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        supplierDao = new MysqlSupplierDao(jdbc);
        userId = createUser();
    }

    // Vytvori testovacieho pouzivatela a vrati jeho id
    private Long createUser() {
        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        return new MysqlUserDao(TestFactory.INSTANCE.getJdbcTemplate())
                .save(new User(null, name, "hash123", null)).id();
    }

    // Po ulozeni ma dodavatel id a vsetky udaje sa daju nacitat spat
    @Test
    void saveAndFindById() {
        Supplier saved = supplierDao.save(new Supplier(null, userId, "Farma Novák", "0905123456", "novak@farma.sk", true));

        Supplier found = supplierDao.findById(saved.id());

        assertNotNull(found);
        assertEquals("Farma Novák", found.name());
        assertEquals("0905123456", found.phone());
        assertEquals("novak@farma.sk", found.email());
        assertTrue(found.active());
    }

    // Telefon a email su nepovinne (null)
    @Test
    void saveWithoutPhoneAndEmail() {
        Supplier saved = supplierDao.save(new Supplier(null, userId, "Trh", null, null, true));

        Supplier found = supplierDao.findById(saved.id());
        assertNull(found.phone());
        assertNull(found.email());
    }

    // Pouzivatel vidi iba svojich dodavatelov
    @Test
    void findAllByUserIdReturnsOnlyOwnSuppliers() {
        Long otherUserId = createUser();
        supplierDao.save(new Supplier(null, userId, "Farma Novák", null, null, true));
        supplierDao.save(new Supplier(null, otherUserId, "Cudzí", null, null, true));

        List<Supplier> suppliers = supplierDao.findAllByUserId(userId);

        assertEquals(1, suppliers.size());
        assertEquals("Farma Novák", suppliers.getFirst().name());
    }

    // update zmeni meno, telefon a email
    @Test
    void updateChangesData() {
        Supplier saved = supplierDao.save(new Supplier(null, userId, "Farma", null, null, true));

        supplierDao.update(new Supplier(saved.id(), userId, "Farma Novák", "0905", "a@b.sk", true));

        Supplier found = supplierDao.findById(saved.id());
        assertEquals("Farma Novák", found.name());
        assertEquals("0905", found.phone());
        assertEquals("a@b.sk", found.email());
    }

    // Deaktivacia a aktivacia
    @Test
    void setActiveDeactivatesAndActivates() {
        Supplier saved = supplierDao.save(new Supplier(null, userId, "Farma", null, null, true));

        supplierDao.setActive(saved.id(), false);
        assertFalse(supplierDao.findById(saved.id()).active());

        supplierDao.setActive(saved.id(), true);
        assertTrue(supplierDao.findById(saved.id()).active());
    }
}