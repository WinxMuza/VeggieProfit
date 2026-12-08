package sk.upjs.veggieprofit.dao.mapper;

import org.springframework.jdbc.core.RowMapper;
import sk.upjs.veggieprofit.entity.SaleItem;

import java.sql.ResultSet;
import java.sql.SQLException;

public class SaleItemRowMapper implements RowMapper<SaleItem> {

    @Override
    public SaleItem mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new SaleItem(
                rs.getLong("id"),
                rs.getLong("sale_id"),
                rs.getLong("product_id"),
                rs.getBigDecimal("quantity"),
                rs.getBigDecimal("unit_price"),
                rs.getBigDecimal("unit_cost")
        );
    }
}