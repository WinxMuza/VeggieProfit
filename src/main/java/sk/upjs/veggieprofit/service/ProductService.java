package sk.upjs.veggieprofit.service;

import org.springframework.dao.DuplicateKeyException;
import sk.upjs.veggieprofit.dao.CategoryDao;
import sk.upjs.veggieprofit.dao.ProductDao;
import sk.upjs.veggieprofit.entity.Product;

import java.math.BigDecimal;
import java.util.List;

public class ProductService {
    private final ProductDao productDao;
    private final CategoryDao categoryDao;

    public ProductService(ProductDao productDao, CategoryDao categoryDao) {
        this.productDao = productDao;
        this.categoryDao = categoryDao;
    }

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

    private void checkCategoryOwner(Long userId, Long categoryId) {
        boolean own = categoryDao.findAllByUserId(userId).stream().anyMatch(c -> c.id().equals(categoryId));
        if (!own) {
            throw new IllegalArgumentException("Vyberte kategóriu!");
        }
    }

    private Product getOwnProduct(Long userId, Long productId) {
        Product product = productDao.findById(productId);
        if (product == null) {
            throw new IllegalArgumentException("Produkt neexistuje!");
        }
        checkCategoryOwner(userId, product.categoryId());
        return product;
    }

    public List<Product> getProducts(Long userId) {
        return productDao.findAllByUserId(userId);
    }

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

    public void deactivate(Long userId, Long productId) {
        getOwnProduct(userId, productId);
        productDao.setActive(productId, false);
    }

    public void activate(Long userId, Long productId) {
        getOwnProduct(userId, productId);
        productDao.setActive(productId, true);
    }

    public List<Product> getLowStockProducts(Long userId) {
        return productDao.findAllByUserId(userId).stream()
                .filter(Product::active)
                .filter(p -> p.stock().compareTo(p.minStock()) < 0)
                .toList();
    }
}
