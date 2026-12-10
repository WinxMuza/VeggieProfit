package sk.upjs.veggieprofit.entity;

import java.math.BigDecimal;

// jeden produkt v tabulke najpredavanejsich: nazov, predane mnozstvo a zisk
public record AnalyticsProductSales(String productName, BigDecimal quantity, BigDecimal profit) {
}
