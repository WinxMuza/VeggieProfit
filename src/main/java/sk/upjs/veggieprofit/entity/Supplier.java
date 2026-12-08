package sk.upjs.veggieprofit.entity;

public record Supplier(Long id, Long userId, String name, String phone, String email, boolean active) {

    public Supplier withId(Long id) {
        return new Supplier(id, userId, name, phone, email, active);
    }
}
