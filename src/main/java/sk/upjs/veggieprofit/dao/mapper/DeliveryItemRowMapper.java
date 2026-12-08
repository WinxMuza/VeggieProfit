package sk.upjs.veggieprofit.dao.mapper;

import org.springframework.jdbc.core.RowMapper;
import sk.upjs.veggieprofit.entity.DeliveryItem;

import java.sql.ResultSet;
import java.sql.SQLException;

public class DeliveryItemRowMapper implements RowMapper<DeliveryItem> {

    @Override
    public DeliveryItem mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new DeliveryItem(
                rs.getLong("id"),
                rs.getLong("delivery_id"),
                rs.getLong("product_id"),
                rs.getBigDecimal("quantity"),
                rs.getBigDecimal("purchase_price")
        );
    }
}