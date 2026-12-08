package sk.upjs.veggieprofit.entity;

import java.math.BigDecimal;

public record SaleItem(
        Long id,
        Long saleId,
        Long productId,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal unitCost
) {

    public SaleItem withId(Long id) {
        return new SaleItem(
                id, saleId, productId,
                quantity, unitPrice, unitCost
        );
    }
}