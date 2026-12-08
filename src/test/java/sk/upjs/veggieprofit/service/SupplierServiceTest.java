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

    // Pred kazdym testom: novy pouzivatel bez dodavatelov
    @BeforeEach
    void setUp() {
        supplierDao = new MysqlSupplierDao(TestFactory.INSTANCE.getJdbcTemplate());
        supplierService = new SupplierService(supplierDao);
        userId = createUser();
    }

    // Vytvori testovacieho pouzivatela a vrati jeho id
    private Long createUser() {
        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        return new MysqlUserDao(TestFactory.INSTANCE.getJdbcTemplate())
                .save(new User(null, name, "hash123", null)).id();
    }

    // Prazdny telefon a email sa ulozia ako null, meno sa oreze
    @Test
    void createTrimsNameAndStoresEmptyAsNull() {
        Supplier created = supplierService.create(userId, "  Farma Novák  ", "", "  ");

        Supplier found = supplierDao.findById(created.id());
        assertEquals("Farma Novák", found.name());
        assertNull(found.phone());
        assertNull(found.email());
        assertTrue(found.active());
    }

    // Prazdne meno sa neulozi
    @Test
    void createBlankNameFails() {
        assertThrows(IllegalArgumentException.class,
                () -> supplierService.create(userId, "  ", null, null));
    }

    // Dvaja dodavatelia s rovnakym menom (aj inymi velkymi pismenami) nejdu
    @Test
    void createDuplicateNameFails() {
        supplierService.create(userId, "Farma Novák", null, null);

        assertThrows(IllegalArgumentException.class,
                () -> supplierService.create(userId, "farma novák", null, null));
    }

    // Uprava bez zmeny mena nesmie hlasit duplicitu sama so sebou
    @Test
    void updateKeepingSameNameWorks() {
        Supplier created = supplierService.create(userId, "Farma Novák", null, null);

        supplierService.update(userId, created.id(), "Farma Novák", "0905123456", null);

        assertEquals("0905123456", supplierDao.findById(created.id()).phone());
    }

    // Cudzi pouzivatel nemoze upravit mojho dodavatela
    @Test
    void updateForeignSupplierFails() {
        Supplier mine = supplierService.create(userId, "Farma Novák", null, null);
        Long otherUserId = createUser();

        assertThrows(IllegalArgumentException.class,
                () -> supplierService.update(otherUserId, mine.id(), "Hack", null, null));
        assertEquals("Farma Novák", supplierDao.findById(mine.id()).name());
    }

    // Deaktivovany dodavatel nie je v zozname aktivnych
    @Test
    void deactivatedSupplierIsNotActive() {
        Supplier created = supplierService.create(userId, "Farma Novák", null, null);

        supplierService.deactivate(userId, created.id());

        assertTrue(supplierService.getActiveSuppliers(userId).isEmpty());
        assertEquals(1, supplierService.getSuppliers(userId).size());
    }
}