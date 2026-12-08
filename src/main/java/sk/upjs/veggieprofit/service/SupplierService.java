package sk.upjs.veggieprofit.service;

import sk.upjs.veggieprofit.dao.SupplierDao;
import sk.upjs.veggieprofit.entity.Supplier;

import java.util.List;

public class SupplierService {

    private final SupplierDao supplierDao;

    public SupplierService(SupplierDao supplierDao) {
        this.supplierDao = supplierDao;
    }

    // Vsetci dodavatelia pouzivatela (aktivni aj neaktivni)
    public List<Supplier> getSuppliers(Long userId) {
        return supplierDao.findAllByUserId(userId);
    }

    // Iba aktivni dodavatelia - z nich sa vybera pri novej dodavke
    public List<Supplier> getActiveSuppliers(Long userId) {
        return supplierDao.findAllByUserId(userId).stream().filter(Supplier::active).toList();
    }

    // Vytvori noveho aktivneho dodavatela
    public Supplier create(Long userId, String name, String phone, String email) {
        String cleanName = validateName(name);
        checkDuplicateName(userId, null, cleanName);
        return supplierDao.save(new Supplier(null, userId, cleanName, clean(phone), clean(email), true));
    }

    // Upravi meno, telefon a email vlastneho dodavatela
    public void update(Long userId, Long supplierId, String name, String phone, String email) {
        Supplier old = getOwnSupplier(userId, supplierId);
        String cleanName = validateName(name);
        checkDuplicateName(userId, supplierId, cleanName);
        supplierDao.update(new Supplier(old.id(), userId, cleanName, clean(phone), clean(email), old.active()));
    }

    // Deaktivuje dodavatela (ostava v historii dodavok)
    public void deactivate(Long userId, Long supplierId) {
        getOwnSupplier(userId, supplierId);
        supplierDao.setActive(supplierId, false);
    }

    // Znova aktivuje dodavatela
    public void activate(Long userId, Long supplierId) {
        getOwnSupplier(userId, supplierId);
        supplierDao.setActive(supplierId, true);
    }

    // Vrati dodavatela, iba ak existuje a patri tomuto pouzivatelovi
    private Supplier getOwnSupplier(Long userId, Long supplierId) {
        Supplier supplier = supplierDao.findById(supplierId);
        if (supplier == null || !supplier.userId().equals(userId)) {
            throw new IllegalArgumentException("Dodávateľ neexistuje!");
        }
        return supplier;
    }

    // Meno je povinne; vrati ho bez medzier na okrajoch
    private String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Zadajte názov dodávateľa!");
        }
        return name.trim();
    }

    // Pouzivatel nemoze mat dvoch dodavatelov s rovnakym menom (velke/male pismena nerozhoduju)
    private void checkDuplicateName(Long userId, Long ignoreId, String name) {
        boolean exists = supplierDao.findAllByUserId(userId).stream().anyMatch(s -> !s.id().equals(ignoreId) && s.name().equalsIgnoreCase(name));
        if (exists) {
            throw new IllegalArgumentException("Dodávateľ s týmto názvom už existuje!");
        }
    }

    // Prazdne policko ulozime ako null
    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}