package sk.upjs.veggieprofit.dao.mysql;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import sk.upjs.veggieprofit.dao.ExpenseDao;
import sk.upjs.veggieprofit.entity.Expense;
import sk.upjs.veggieprofit.entity.ExpenseCategory;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Objects;
import sk.upjs.veggieprofit.dao.mapper.ExpenseRowMapper;
import java.util.List;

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

    //zmeni vydavok, len ak patri pouzivatel'ovi a nejde o Odpis tovaru a vrati true, ak sa zmenil 1 riadok
    @Override
    public boolean updateManualExpense(Long userId, Expense expense) {
        String sql = "UPDATE expense e "
                + "JOIN expense_category old_cat ON old_cat.id = e.expense_category_id "
                + "JOIN expense_category new_cat ON new_cat.id = ? AND new_cat.user_id = old_cat.user_id "
                + "SET e.expense_category_id = new_cat.id, e.expense_date = ?, e.amount = ?, e.description = ? "
                + "WHERE e.id = ? AND old_cat.user_id = ? AND old_cat.name <> ? AND new_cat.name <> ?";
        return jdbcTemplate.update(sql, expense.expenseCategoryId(), Date.valueOf(expense.expenseDate()),
                expense.amount(), expense.description(), expense.id(), userId,
                ExpenseCategory.WRITE_OFF, ExpenseCategory.WRITE_OFF) == 1;
    }

    @Override
    public List<Expense> findAllByUserId(Long userId) {
        String sql = "SELECT e.id, e.expense_category_id, e.expense_date, "
                + "e.amount, e.description "
                + "FROM expense e "
                + "JOIN expense_category ec ON e.expense_category_id = ec.id "
                + "WHERE ec.user_id = ? "
                + "ORDER BY e.expense_date DESC, e.id DESC";

        return jdbcTemplate.query(sql, new ExpenseRowMapper(), userId);
    }
}