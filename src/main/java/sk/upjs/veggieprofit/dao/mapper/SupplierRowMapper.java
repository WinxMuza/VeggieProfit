package sk.upjs.veggieprofit.dao.mapper;

import org.springframework.jdbc.core.RowMapper;
import sk.upjs.veggieprofit.entity.Supplier;

import java.sql.ResultSet;
import java.sql.SQLException;

public class SupplierRowMapper implements RowMapper<Supplier> {

    @Override
    public Supplier mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Supplier(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("name"),
                rs.getString("phone"),
                rs.getString("email"),
                rs.getBoolean("active")
        );
    }
}