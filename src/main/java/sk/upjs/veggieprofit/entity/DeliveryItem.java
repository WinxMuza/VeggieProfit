package sk.upjs.veggieprofit.entity;
import java.math.BigDecimal;

public record DeliveryItem(Long id, Long deliveryId, Long productId, BigDecimal quantity, BigDecimal purchasePrice) {

    public DeliveryItem withId(Long id) {
        return new DeliveryItem(id, deliveryId, productId, quantity, purchasePrice);
    }
}