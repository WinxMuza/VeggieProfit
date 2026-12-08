package sk.upjs.veggieprofit.entity;
import java.time.LocalDate;

public record Delivery(Long id, Long supplierId, LocalDate deliveryDate) {

    public Delivery withId(Long id) {
        return new Delivery(id, supplierId, deliveryDate);
    }
}