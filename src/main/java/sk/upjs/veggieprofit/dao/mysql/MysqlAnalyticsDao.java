package sk.upjs.veggieprofit.dao.mysql;

import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.veggieprofit.dao.AnalyticsDao;
import sk.upjs.veggieprofit.entity.AnalyticsCategoryExpense;
import sk.upjs.veggieprofit.entity.AnalyticsProductSales;
import sk.upjs.veggieprofit.entity.AnalyticsSalesSummary;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

public class MysqlAnalyticsDao implements AnalyticsDao {

    private final JdbcTemplate jdbcTemplate;

    public MysqlAnalyticsDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // spocita pocet predajov, trzby a nakupnu cenu predaneho tovaru za obdobie
    @Override
    public AnalyticsSalesSummary getSalesSummary(Long userId, LocalDate from, LocalDate to) {
        String sql = "SELECT COUNT(DISTINCT s.id) AS sale_count, " +
                "COALESCE(ROUND(SUM(si.quantity * si.unit_price), 2), 0) AS revenue, " +
                "COALESCE(ROUND(SUM(si.quantity * si.unit_cost), 2), 0) AS cost " +
                "FROM sale s " +
                "JOIN sale_item si ON si.sale_id = s.id " +
                "WHERE s.user_id = ? AND s.sale_date BETWEEN ? AND ?";
        return jdbcTemplate.queryForObject(sql,
                (rs, rowNum) -> new AnalyticsSalesSummary(
                        rs.getInt("sale_count"),
                        rs.getBigDecimal("revenue"),
                        rs.getBigDecimal("cost")),
                userId, Date.valueOf(from), Date.valueOf(to));
    }

    // vrati produkty s najvacsim predanym mnozstvom a ich zisk
    @Override
    public List<AnalyticsProductSales> getTopProducts(Long userId, LocalDate from, LocalDate to, int limit) {
        String sql = "SELECT p.name AS product_name, " +
                "SUM(si.quantity) AS quantity, " +
                "ROUND(SUM(si.quantity * (si.unit_price - si.unit_cost)), 2) AS profit " +
                "FROM sale s " +
                "JOIN sale_item si ON si.sale_id = s.id " +
                "JOIN product p ON p.id = si.product_id " +
                "WHERE s.user_id = ? AND s.sale_date BETWEEN ? AND ? " +
                "GROUP BY p.id, p.name " +
                "ORDER BY quantity DESC " +
                "LIMIT ?";
        return jdbcTemplate.query(sql,
                (rs, rowNum) -> new AnalyticsProductSales(
                        rs.getString("product_name"),
                        rs.getBigDecimal("quantity"),
                        rs.getBigDecimal("profit")),
                userId, Date.valueOf(from), Date.valueOf(to), limit);
    }

    // vrati sucet vydavkov pre kazdu kategoriu za obdobie
    @Override
    public List<AnalyticsCategoryExpense> getExpensesByCategory(Long userId, LocalDate from, LocalDate to) {
        String sql = "SELECT ec.name AS category_name, SUM(e.amount) AS amount " +
                "FROM expense e " +
                "JOIN expense_category ec ON ec.id = e.expense_category_id " +
                "WHERE ec.user_id = ? AND e.expense_date BETWEEN ? AND ? " +
                "GROUP BY ec.id, ec.name " +
                "ORDER BY amount DESC";
        return jdbcTemplate.query(sql,
                (rs, rowNum) -> new AnalyticsCategoryExpense(
                        rs.getString("category_name"),
                        rs.getBigDecimal("amount")),
                userId, Date.valueOf(from), Date.valueOf(to));
    }
}