package sk.upjs.veggieprofit.service;

import sk.upjs.veggieprofit.dao.AnalyticsDao;
import sk.upjs.veggieprofit.entity.AnalyticsCategoryExpense;
import sk.upjs.veggieprofit.entity.AnalyticsOverview;
import sk.upjs.veggieprofit.entity.AnalyticsProductSales;
import sk.upjs.veggieprofit.entity.AnalyticsSalesSummary;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class AnalyticsService {

    // pocet produktov v tabulke najpredavanejsich
    public static final int TOP_LIMIT = 10;

    private final AnalyticsDao analyticsDao;

    public AnalyticsService(AnalyticsDao analyticsDao) {
        this.analyticsDao = analyticsDao;
    }

    // spocita prehlad za obdobie: trzby, hruby zisk, vydavky a cisty zisk
    public AnalyticsOverview getOverview(Long userId, LocalDate from, LocalDate to) {
        validatePeriod(from, to);
        AnalyticsSalesSummary sales = analyticsDao.getSalesSummary(userId, from, to);
        BigDecimal expenses = analyticsDao.getExpensesByCategory(userId, from, to).stream()
                .map(AnalyticsCategoryExpense::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal grossProfit = sales.revenue().subtract(sales.cost());
        BigDecimal netProfit = grossProfit.subtract(expenses);

        return new AnalyticsOverview(sales.saleCount(), sales.revenue(), grossProfit, expenses, netProfit);
    }

    // vrati 10 najpredavanejsich produktov za obdobie
    public List<AnalyticsProductSales> getTopProducts(Long userId, LocalDate from, LocalDate to) {
        validatePeriod(from, to);
        return analyticsDao.getTopProducts(userId, from, to, TOP_LIMIT);
    }

    // vrati vydavky po kategoriach za obdobie
    public List<AnalyticsCategoryExpense> getExpensesByCategory(Long userId, LocalDate from, LocalDate to) {
        validatePeriod(from, to);
        return analyticsDao.getExpensesByCategory(userId, from, to);
    }

    // skontroluje, ze obdobie je zadane a datum od nie je po datume do
    private void validatePeriod(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Zadajte obdobie!");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Dátum od musí byť pred dátumom do!");
        }
    }
}