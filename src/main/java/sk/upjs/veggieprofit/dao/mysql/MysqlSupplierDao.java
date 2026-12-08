package sk.upjs.veggieprofit.dao.mysql;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import sk.upjs.veggieprofit.dao.SupplierDao;
import sk.upjs.veggieprofit.dao.mapper.SupplierRowMapper;
import sk.upjs.veggieprofit.entity.Supplier;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Objects;

public class MysqlSupplierDao implements SupplierDao {

    private final JdbcTemplate jdbcTemplate;
    private final SupplierRowMapper rowMapper = new SupplierRowMapper();

    public MysqlSupplierDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Vsetci dodavatelia pouzivatela zoradeni podla mena
    @Override
    public List<Supplier> findAllByUserId(Long userId) {
        String sql = "SELECT id, user_id, name, phone, email, active FROM supplier "
                + "WHERE user_id = ? ORDER BY name";
        return jdbcTemplate.query(sql, rowMapper, userId);
    }

    // Jeden dodavatel podla id, alebo null
    @Override
    public Supplier findById(Long id) {
        String sql = "SELECT id, user_id, name, phone, email, active FROM supplier WHERE id = ?";
        List<Supplier> suppliers = jdbcTemplate.query(sql, rowMapper, id);
        return suppliers.isEmpty() ? null : suppliers.getFirst();
    }

    // Ulozi dodavatela a vrati ho s id z databazy
    @Override
    public Supplier save(Supplier supplier) {
        String sql = "INSERT INTO supplier (user_id, name, phone, email, active) VALUES (?, ?, ?, ?, ?)";
        var keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, supplier.userId());
            ps.setString(2, supplier.name());
            ps.setString(3, supplier.phone());
            ps.setString(4, supplier.email());
            ps.setBoolean(5, supplier.active());
            return ps;
        }, keyHolder);

        long id = Objects.requireNonNull(keyHolder.getKey()).longValue();
        return supplier.withId(id);
    }

    // Zmeni meno, telefon a email (aktivitu meni setActive)
    @Override
    public void update(Supplier supplier) {
        String sql = "UPDATE supplier SET name = ?, phone = ?, email = ? WHERE id = ?";
        jdbcTemplate.update(sql, supplier.name(), supplier.phone(), supplier.email(), supplier.id());
    }

    // Aktivuje alebo deaktivuje dodavatela
    @Override
    public void setActive(Long id, boolean active) {
        jdbcTemplate.update("UPDATE supplier SET active = ? WHERE id = ?", active, id);
    }
}