package sk.upjs.veggieprofit.dao.mysql;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import sk.upjs.veggieprofit.dao.ProductDao;
import sk.upjs.veggieprofit.dao.mapper.ProductRowMapper;
import sk.upjs.veggieprofit.entity.Product;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Objects;

public class MysqlProductDao implements ProductDao {
    private final JdbcTemplate jdbcTemplate;
    private final ProductRowMapper rowMapper = new ProductRowMapper();

    public MysqlProductDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<Product> findAllByUserId(Long userId) {
        String sql = "SELECT p.id, p.category_id, p.name, p.sale_price, p.min_stock, p.stock, p.avg_cost, p.active FROM product p " +
                "JOIN category c ON c.id = p.category_id " +
                "WHERE c.user_id = ? " +
                "ORDER BY p.name";
        return jdbcTemplate.query(sql, rowMapper, userId);
    }

    @Override
    public Product findById(Long id) {
        String sql = "SELECT p.id, p.category_id, p.name, p.sale_price, p.min_stock, p.stock, p.avg_cost, p.active FROM product p " +
                "WHERE p.id = ?";
        List<Product> products = jdbcTemplate.query(sql, rowMapper, id);
        if(products.isEmpty()) return null;
        else return products.getFirst();
    }

    @Override
    public Product save(Product product) {
        String sql = "INSERT INTO product (category_id, name, sale_price, min_stock, stock, avg_cost, active) VALUES (?, ?, ?, ?, ?, ?, ?)";
        var keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, product.categoryId());
            ps.setString(2, product.name());
            ps.setBigDecimal(3, product.salePrice());
            ps.setBigDecimal(4, product.minStock());
            ps.setBigDecimal(5, product.stock());
            ps.setBigDecimal(6, product.avgCost());
            ps.setBoolean(7, product.active());
            return ps;
        }, keyHolder);
        long id = Objects.requireNonNull(keyHolder.getKey()).longValue();
        return product.withId(id);
    }

    @Override
    public void update(Product product) {
        String sql = "UPDATE product SET category_id = ?, name = ?, sale_price = ?, min_stock = ? WHERE id = ?";
        jdbcTemplate.update(sql, product.categoryId(), product.name(), product.salePrice(), product.minStock(), product.id());
    }

    @Override
    public void setActive(Long id, boolean active) {
        jdbcTemplate.update("UPDATE product SET active = ? WHERE id = ?", active, id);
    }

    @Override
    public void decreaseStock(Long id, BigDecimal quantity) {
        jdbcTemplate.update("UPDATE product SET stock = stock - ? WHERE id = ?", quantity, id);
    }

    @Override
    public void updateStockAndAvgCost(Long id, BigDecimal stock, BigDecimal avgCost) {
        jdbcTemplate.update("UPDATE product SET stock = ?, avg_cost = ? WHERE id = ?", stock, avgCost, id);
    }
}
