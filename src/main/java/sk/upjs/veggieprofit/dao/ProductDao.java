package sk.upjs.veggieprofit.dao;

import sk.upjs.veggieprofit.entity.Product;

import java.math.BigDecimal;
import java.util.List;

public interface ProductDao {
    List<Product> findAllByUserId(Long userId);
    Product findById(Long id);
    Product save(Product product);
    void update(Product product);
    void setActive(Long id, boolean active);
    void decreaseStock(Long id, BigDecimal quantity);
    void updateStockAndAvgCost(Long id, BigDecimal stock, BigDecimal avgCost);
}
