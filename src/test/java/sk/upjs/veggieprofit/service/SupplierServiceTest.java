package sk.upjs.veggieprofit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.veggieprofit.TestFactory;
import sk.upjs.veggieprofit.dao.SupplierDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlSupplierDao;
import sk.upjs.veggieprofit.dao.mysql.MysqlUserDao;
import sk.upjs.veggieprofit.entity.Supplier;
import sk.upjs.veggieprofit.entity.User;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SupplierServiceTest {

    private SupplierService supplierService;
    private SupplierDao supplierDao;
    private Long userId;

    @BeforeEach
    void setUp() {
        supplierDao = new MysqlSupplierDao(TestFactory.INSTANCE.getJdbcTemplate());
        supplierService = new SupplierService(supplierDao);
        userId = createUser();
    }

    private Long createUser() {
        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        return new MysqlUserDao(TestFactory.INSTANCE.getJdbcTemplate())
                .save(new User(null, name, "hash123", null)).id();
    }

    @Test
    void createTrimsNameAndStoresEmptyAsNull() {
        Supplier created = supplierService.create(userId, "  Farma Novák  ", "", "  ");

        Supplier found = supplierDao.findById(created.id());
        assertEquals("Farma Novák", found.name());
        assertNull(found.phone());
        assertNull(found.email());
        assertTrue(found.active());
    }

    @Test
    void createBlankNameFails() {
        assertThrows(IllegalArgumentException.class, () -> supplierService.create(userId, "  ", null, null));
    }

    @Test
    void createDuplicateNameFails() {
        supplierService.create(userId, "Farma Novák", null, null);

        assertThrows(IllegalArgumentException.class, () -> supplierService.create(userId, "farma novák", null, null));
    }

    @Test
    void updateKeepingSameNameWorks() {
        Supplier created = supplierService.create(userId, "Farma Novák", null, null);

        supplierService.update(userId, created.id(), "Farma Novák", "0905123456", null);

        assertEquals("0905123456", supplierDao.findById(created.id()).phone());
    }

    @Test
    void updateForeignSupplierFails() {
        Supplier mine = supplierService.create(userId, "Farma Novák", null, null);
        Long otherUserId = createUser();

        assertThrows(IllegalArgumentException.class, () -> supplierService.update(otherUserId, mine.id(), "Hack", null, null));
        assertEquals("Farma Novák", supplierDao.findById(mine.id()).name());
    }

    @Test
    void deactivatedSupplierIsNotActive() {
        Supplier created = supplierService.create(userId, "Farma Novák", null, null);

        supplierService.deactivate(userId, created.id());

        assertTrue(supplierService.getActiveSuppliers(userId).isEmpty());
        assertEquals(1, supplierService.getSuppliers(userId).size());
    }
}