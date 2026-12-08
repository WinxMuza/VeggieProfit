package sk.upjs.veggieprofit.dao.mysql;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import sk.upjs.veggieprofit.dao.SaleItemDao;
import sk.upjs.veggieprofit.dao.mapper.SaleItemRowMapper;
import sk.upjs.veggieprofit.entity.SaleItem;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Objects;

public class MysqlSaleItemDao implements SaleItemDao {

    private final JdbcTemplate jdbcTemplate;
    private final SaleItemRowMapper rowMapper = new SaleItemRowMapper();

    public MysqlSaleItemDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public SaleItem save(SaleItem saleItem) {
        String sql = "INSERT INTO sale_item "
                + "(sale_id, product_id, quantity, unit_price, unit_cost) "
                + "VALUES (?, ?, ?, ?, ?)";
        var keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, saleItem.saleId());
            ps.setLong(2, saleItem.productId());
            ps.setBigDecimal(3, saleItem.quantity());
            ps.setBigDecimal(4, saleItem.unitPrice());
            ps.setBigDecimal(5, saleItem.unitCost());
            return ps;
        }, keyHolder);

        long id = Objects.requireNonNull(keyHolder.getKey()).longValue();
        return saleItem.withId(id);
    }

    @Override
    public List<SaleItem> findAllBySaleId(Long saleId) {
        String sql = "SELECT id, sale_id, product_id, quantity, unit_price, unit_cost "
                + "FROM sale_item WHERE sale_id = ? ORDER BY id";
        return jdbcTemplate.query(sql, rowMapper, saleId);
    }
}