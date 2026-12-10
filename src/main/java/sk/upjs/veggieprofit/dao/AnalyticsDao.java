package sk.upjs.veggieprofit.dao;

import sk.upjs.veggieprofit.entity.AnalyticsCategoryExpense;
import sk.upjs.veggieprofit.entity.AnalyticsProductSales;
import sk.upjs.veggieprofit.entity.AnalyticsSalesSummary;

import java.time.LocalDate;
import java.util.List;

public interface AnalyticsDao {

    AnalyticsSalesSummary getSalesSummary(Long userId, LocalDate from, LocalDate to);

    List<AnalyticsProductSales> getTopProducts(Long userId, LocalDate from, LocalDate to, int limit);

    List<AnalyticsCategoryExpense> getExpensesByCategory(Long userId, LocalDate from, LocalDate to);
}