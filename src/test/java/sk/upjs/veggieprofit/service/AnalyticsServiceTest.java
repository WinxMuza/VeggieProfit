package sk.upjs.veggieprofit.service;

import org.junit.jupiter.api.Test;
import sk.upjs.veggieprofit.dao.AnalyticsDao;
import sk.upjs.veggieprofit.entity.AnalyticsCategoryExpense;
import sk.upjs.veggieprofit.entity.AnalyticsOverview;
import sk.upjs.veggieprofit.entity.AnalyticsProductSales;
import sk.upjs.veggieprofit.entity.AnalyticsSalesSummary;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class AnalyticsServiceTest {

    private static final LocalDate FROM = LocalDate.of(2026, 12, 1);
    private static final LocalDate TO = LocalDate.of(2026, 12, 10);

    // vytvori falosne DAO, ktore vrati zadane trzby, nakup a vydavky
    private AnalyticsDao fakeDao(String revenue, String cost, String... expenses) {
        return new AnalyticsDao() {
            @Override
            public AnalyticsSalesSummary getSalesSummary(Long userId, LocalDate from, LocalDate to) {
                return new AnalyticsSalesSummary(3, new BigDecimal(revenue), new BigDecimal(cost));
            }

            @Override
            public List<AnalyticsProductSales> getTopProducts(Long userId, LocalDate from, LocalDate to, int limit) {
                return List.of();
            }

            @Override
            public List<AnalyticsCategoryExpense> getExpensesByCategory(Long userId, LocalDate from, LocalDate to) {
                return java.util.Arrays.stream(expenses)
                        .map(amount -> new AnalyticsCategoryExpense("test", new BigDecimal(amount)))
                        .toList();
            }
        };
    }

    // hruby a cisty zisk sa spocitaju spravne
    @Test
    void overviewCountsProfit() {
        AnalyticsService service = new AnalyticsService(fakeDao("1250.00", "770.00", "300.00", "125.00"));

        AnalyticsOverview overview = service.getOverview(1L, FROM, TO);

        assertEquals(0, new BigDecimal("480.00").compareTo(overview.grossProfit()));
        assertEquals(0, new BigDecimal("425.00").compareTo(overview.expenses()));
        assertEquals(0, new BigDecimal("55.00").compareTo(overview.netProfit()));
    }

    // ked su vydavky vacsie ako zisk, cisty zisk je zaporny
    @Test
    void overviewNetProfitCanBeNegative() {
        AnalyticsService service = new AnalyticsService(fakeDao("100.00", "80.00", "300.00"));

        AnalyticsOverview overview = service.getOverview(1L, FROM, TO);

        assertEquals(0, new BigDecimal("-280.00").compareTo(overview.netProfit()));
    }

    // datum od po datume do neprejde
    @Test
    void wrongPeriodFails() {
        AnalyticsService service = new AnalyticsService(fakeDao("0", "0"));

        assertThrows(IllegalArgumentException.class, () -> service.getOverview(1L, TO, FROM));
    }
}