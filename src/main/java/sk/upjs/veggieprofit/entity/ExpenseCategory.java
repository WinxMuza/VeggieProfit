package sk.upjs.veggieprofit.entity;

import java.util.List;

public record ExpenseCategory(Long id, Long userId, String name) {
    public static final String WRITE_OFF = "Odpis tovaru";
    public static final List<String> DEFAULTS = List.of("Nájomné", "Energie", WRITE_OFF, "Iné");
    public ExpenseCategory withId(Long id){
        return new ExpenseCategory(id, userId, name);
    }

    @Override
    public String toString() {
        return name;
    }
}
