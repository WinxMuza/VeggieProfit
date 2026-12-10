package sk.upjs.veggieprofit.entity;

import java.math.BigDecimal;
// vydavky jednej kategorie za obdobie
public record AnalyticsCategoryExpense(String categoryName, BigDecimal amount) {
}
