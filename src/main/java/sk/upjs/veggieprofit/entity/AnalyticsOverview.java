package sk.upjs.veggieprofit.entity;

import java.math.BigDecimal;

// prehlad za obdobie: trzby, hruby zisk, vydavky a cisty zisk
public record AnalyticsOverview(int saleCount, BigDecimal revenue, BigDecimal grossProfit,
                                BigDecimal expenses, BigDecimal netProfit) {
}