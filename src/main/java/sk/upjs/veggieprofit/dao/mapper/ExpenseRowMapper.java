package sk.upjs.veggieprofit.dao.mapper;

import org.springframework.jdbc.core.RowMapper;
import sk.upjs.veggieprofit.entity.Expense;

import java.sql.ResultSet;
import java.sql.SQLException;

public class ExpenseRowMapper implements RowMapper<Expense> {

    @Override
    public Expense mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Expense(
                rs.getLong("id"),
                rs.getLong("expense_category_id"),
                rs.getDate("expense_date").toLocalDate(),
                rs.getBigDecimal("amount"),
                rs.getString("description")
        );
    }
}