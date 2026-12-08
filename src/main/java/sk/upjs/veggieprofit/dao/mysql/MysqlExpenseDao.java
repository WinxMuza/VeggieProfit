package sk.upjs.veggieprofit.dao.mysql;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import sk.upjs.veggieprofit.dao.ExpenseDao;
import sk.upjs.veggieprofit.entity.Expense;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Objects;

public class MysqlExpenseDao implements ExpenseDao {

    private final JdbcTemplate jdbcTemplate;

    public MysqlExpenseDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Expense save(Expense expense) {
        String sql = "INSERT INTO expense (expense_category_id, expense_date, amount, description) "
                + "VALUES (?, ?, ?, ?)";
        var keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, expense.expenseCategoryId());
            ps.setDate(2, Date.valueOf(expense.expenseDate()));
            ps.setBigDecimal(3, expense.amount());
            ps.setString(4, expense.description());
            return ps;
        }, keyHolder);

        long id = Objects.requireNonNull(keyHolder.getKey()).longValue();
        return expense.withId(id);
    }
}