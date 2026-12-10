package sk.upjs.veggieprofit.entity;

import java.math.BigDecimal;

// predaje za obdobie: pocet predajov, trzby a nakupna cena predaneho tovaru
public record AnalyticsSalesSummary(int saleCount, BigDecimal revenue, BigDecimal cost) {
}