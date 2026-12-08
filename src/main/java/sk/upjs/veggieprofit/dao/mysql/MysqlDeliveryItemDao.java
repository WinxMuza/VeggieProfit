package sk.upjs.veggieprofit.dao.mysql;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import sk.upjs.veggieprofit.dao.DeliveryItemDao;
import sk.upjs.veggieprofit.dao.mapper.DeliveryItemRowMapper;
import sk.upjs.veggieprofit.entity.DeliveryItem;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Objects;

public class MysqlDeliveryItemDao implements DeliveryItemDao {

    private final JdbcTemplate jdbcTemplate;
    private final DeliveryItemRowMapper rowMapper = new DeliveryItemRowMapper();

    public MysqlDeliveryItemDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Ulozi polozku dodavky a vrati ju s id z databazy
    @Override
    public DeliveryItem save(DeliveryItem item) {
        String sql = "INSERT INTO delivery_item (delivery_id, product_id, quantity, purchase_price) "
                + "VALUES (?, ?, ?, ?)";
        var keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, item.deliveryId());
            ps.setLong(2, item.productId());
            ps.setBigDecimal(3, item.quantity());
            ps.setBigDecimal(4, item.purchasePrice());
            return ps;
        }, keyHolder);

        long id = Objects.requireNonNull(keyHolder.getKey()).longValue();
        return item.withId(id);
    }

    // Vsetky polozky jednej dodavky
    @Override
    public List<DeliveryItem> findAllByDeliveryId(Long deliveryId) {
        String sql = "SELECT id, delivery_id, product_id, quantity, purchase_price "
                + "FROM delivery_item WHERE delivery_id = ? ORDER BY id";
        return jdbcTemplate.query(sql, rowMapper, deliveryId);
    }
}