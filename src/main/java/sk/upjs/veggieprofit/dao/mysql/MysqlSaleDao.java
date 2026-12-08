package sk.upjs.veggieprofit.dao.mysql;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import sk.upjs.veggieprofit.dao.SaleDao;
import sk.upjs.veggieprofit.entity.Sale;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Objects;

public class MysqlSaleDao implements SaleDao {

    private final JdbcTemplate jdbcTemplate;

    public MysqlSaleDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Sale save(Sale sale) {
        String sql = "INSERT INTO sale (user_id, sale_date) VALUES (?, ?)";
        var keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, sale.userId());
            ps.setDate(2, Date.valueOf(sale.saleDate()));
            return ps;
        }, keyHolder);

        long id = Objects.requireNonNull(keyHolder.getKey()).longValue();
        return sale.withId(id);
    }
}