package sk.upjs.veggieprofit.service;

import sk.upjs.veggieprofit.entity.Product;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record SaleLine(
        Product product,
        BigDecimal quantity,
        BigDecimal unitPrice
) {

    public BigDecimal total() {
        return quantity.multiply(unitPrice)
                .setScale(2, RoundingMode.HALF_UP);
    }
}