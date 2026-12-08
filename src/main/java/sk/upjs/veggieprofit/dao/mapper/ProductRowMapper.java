package sk.upjs.veggieprofit.dao.mapper;

import org.springframework.jdbc.core.RowMapper;
import sk.upjs.veggieprofit.entity.Product;

import java.sql.ResultSet;
import java.sql.SQLException;

public class ProductRowMapper implements RowMapper<Product> {

    @Override
    public Product mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Product(
                rs.getLong("id"),
                rs.getLong("category_id"),
                rs.getString("name"),
                rs.getBigDecimal("sale_price"),
                rs.getBigDecimal("min_stock"),
                rs.getBigDecimal("stock"),
                rs.getBigDecimal("avg_cost"),
                rs.getBoolean("active")
        );
    }
}
