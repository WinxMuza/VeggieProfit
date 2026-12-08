package sk.upjs.veggieprofit.entity;

import java.time.LocalDate;

public record Sale(Long id, Long userId, LocalDate saleDate) {

    public Sale withId(Long id) {
        return new Sale(id, userId, saleDate);
    }
}