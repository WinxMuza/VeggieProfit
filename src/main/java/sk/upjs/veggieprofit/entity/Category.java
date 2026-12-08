package sk.upjs.veggieprofit.entity;

import java.util.List;

public record Category(Long id, Long userId, String name) {
    public static final List<String> DEFAULTS = List.of("Ovocie", "Zelenina");
    public Category withId(Long id){
        return new Category(id,userId, name);
    }
}
