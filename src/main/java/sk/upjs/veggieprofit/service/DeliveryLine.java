package sk.upjs.veggieprofit.service;

import sk.upjs.veggieprofit.entity.Product;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record DeliveryLine(Product product, BigDecimal quantity, BigDecimal purchasePrice) {
    public BigDecimal total() {
        return quantity.multiply(purchasePrice).setScale(2, RoundingMode.HALF_UP);
    }
}