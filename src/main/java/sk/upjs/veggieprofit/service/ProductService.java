package sk.upjs.veggieprofit.service;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.support.TransactionTemplate;
import sk.upjs.veggieprofit.dao.CategoryDao;
import sk.upjs.veggieprofit.dao.ExpenseCategoryDao;
import sk.upjs.veggieprofit.dao.ExpenseDao;
import sk.upjs.veggieprofit.dao.ProductDao;
import sk.upjs.veggieprofit.entity.Expense;
import sk.upjs.veggieprofit.entity.ExpenseCategory;
import sk.upjs.veggieprofit.entity.Product;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

public class ProductService {
    private final ProductDao productDao;
    private final CategoryDao categoryDao;
    private final ExpenseCategoryDao expenseCategoryDao;
    private final ExpenseDao expenseDao;
    private final TransactionTemplate transactionTemplate;

    // Sluzba dostane vsetky DAO a transakcie zvonka (z Factory alebo z testu)
    public ProductService(ProductDao productDao, CategoryDao categoryDao, ExpenseCategoryDao expenseCategoryDao, ExpenseDao expenseDao, TransactionTemplate transactionTemplate) {
        this.productDao = productDao;
        this.categoryDao = categoryDao;
        this.expenseCategoryDao = expenseCategoryDao;
        this.expenseDao = expenseDao;
        this.transactionTemplate = transactionTemplate;
    }

    // Kontrola udajov z formulara: nazov nesmie byt prazdny, cena a minimum nesmu byt zaporne
    private void validate(String name, BigDecimal salePrice, BigDecimal minStock) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Zadajte názov produktu!");
        }
        if (salePrice == null || salePrice.signum() < 0) {
            throw new IllegalArgumentException("Predajná cena nesmie byť záporná!");
        }
        if (minStock == null || minStock.signum() < 0) {
            throw new IllegalArgumentException("Minimálna zásoba nesmie byť záporná!");
        }
    }

    // Kategoria musi patrit tomuto pouzivatelovi
    private void checkCategoryOwner(Long userId, Long categoryId) {
        boolean own = categoryDao.findAllByUserId(userId).stream().anyMatch(c -> c.id().equals(categoryId));
        if (!own) {
            throw new IllegalArgumentException("Vyberte kategóriu!");
        }
    }

    // Vrati produkt, iba ak existuje a patri tomuto pouzivatelovi
    private Product getOwnProduct(Long userId, Long productId) {
        Product product = productDao.findById(productId);
        if (product == null) {
            throw new IllegalArgumentException("Produkt neexistuje!");
        }
        checkCategoryOwner(userId, product.categoryId());
        return product;
    }

    // Vsetky produkty pouzivatela (aktivne aj neaktivne)
    public List<Product> getProducts(Long userId) {
        return productDao.findAllByUserId(userId);
    }

    // Vytvori novy produkt - zasoba a priemerna nakupna cena zacinaju na 0
    public Product create(Long userId, Long categoryId, String name, BigDecimal salePrice, BigDecimal minStock) {
        validate(name, salePrice, minStock);
        checkCategoryOwner(userId, categoryId);

        Product product = new Product(null, categoryId, name.trim(), salePrice, minStock, BigDecimal.ZERO, BigDecimal.ZERO, true);
        try {
            return productDao.save(product);
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Produkt s týmto názvom už v kategórii existuje!");
        }
    }

    // Upravi kategoriu, nazov, cenu a minimum; zasoba a priemerna cena ostavaju povodne
    public void update(Long userId, Long productId, Long categoryId, String name, BigDecimal salePrice, BigDecimal minStock) {
        validate(name, salePrice, minStock);
        Product old = getOwnProduct(userId, productId);
        checkCategoryOwner(userId, categoryId);

        Product changed = new Product(old.id(), categoryId, name.trim(), salePrice, minStock, old.stock(), old.avgCost(), old.active());
        try {
            productDao.update(changed);
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Produkt s týmto názvom už v kategórii existuje!");
        }
    }

    // Deaktivuje produkt (nemazeme ho, lebo moze byt v historii dodavok a predajov)
    public void deactivate(Long userId, Long productId) {
        getOwnProduct(userId, productId);
        productDao.setActive(productId, false);
    }

    // Znova aktivuje deaktivovany produkt
    public void activate(Long userId, Long productId) {
        getOwnProduct(userId, productId);
        productDao.setActive(productId, true);
    }

    // Aktivne produkty, ktorych zasoba klesla pod minimum (treba ich doobjednat)
    public List<Product> getLowStockProducts(Long userId) {
        return productDao.findAllByUserId(userId).stream()
                .filter(Product::active)
                .filter(p -> p.stock().compareTo(p.minStock()) < 0)
                .toList();
    }

    // Odpis pokazeneho tovaru: odpise celu zasobu a vytvori vydavok "Odpis tovaru"
    // v hodnote zasoba x priemerna nakupna cena - oboje v jednej transakcii
    public void writeOff(Long userId, Long productId) {
        Product product = getOwnProduct(userId, productId);
        BigDecimal quantity = product.stock();

        if (quantity.signum() <= 0) {
            throw new IllegalArgumentException("Produkt nemá žiadnu zásobu na odpísanie!");
        }

        ExpenseCategory category = expenseCategoryDao.findByUserIdAndName(userId, ExpenseCategory.WRITE_OFF);
        if (category == null) {
            throw new IllegalArgumentException("Chýba kategória výdavkov „" + ExpenseCategory.WRITE_OFF + "“!");
        }

        // Hodnota odpisaneho tovaru, zaokruhlena na centy
        BigDecimal amount = quantity.multiply(product.avgCost()).setScale(2, RoundingMode.HALF_UP);
        String description = "Odpis: " + product.name() + ", "
                + quantity.stripTrailingZeros().toPlainString();

        transactionTemplate.executeWithoutResult(status -> {
            productDao.decreaseStock(productId, quantity);
            // Vydavok s nulovou sumou databaza nedovoli (CHECK amount > 0)
            if (amount.signum() > 0) {
                expenseDao.save(new Expense(null, category.id(), LocalDate.now(), amount, description));
            }
        });
    }
}