package sk.upjs.veggieprofit.dao.mysql;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import sk.upjs.veggieprofit.dao.DeliveryDao;
import sk.upjs.veggieprofit.entity.Delivery;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Objects;

public class MysqlDeliveryDao implements DeliveryDao {

    private final JdbcTemplate jdbcTemplate;

    public MysqlDeliveryDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Ulozi dodavku a vrati ju s id z databazy
    @Override
    public Delivery save(Delivery delivery) {
        String sql = "INSERT INTO delivery (supplier_id, delivery_date) VALUES (?, ?)";
        var keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, delivery.supplierId());
            ps.setDate(2, Date.valueOf(delivery.deliveryDate()));   // LocalDate -> SQL DATE
            return ps;
        }, keyHolder);

        long id = Objects.requireNonNull(keyHolder.getKey()).longValue();
        return delivery.withId(id);
    }
}