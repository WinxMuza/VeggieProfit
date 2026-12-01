package sk.upjs.veggieprofit.entity;

import java.math.BigDecimal;

public record Product(Long id, Long categoryId, String name, BigDecimal salePrice, BigDecimal minStock, BigDecimal stock, BigDecimal avgCost, boolean active) {
    public Product withId(Long id){
        return new Product(id, categoryId, name, salePrice, minStock,stock, avgCost, active);
    }
}
