package sk.upjs.veggieprofit.dao.mysql;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import sk.upjs.veggieprofit.dao.UserDao;
import sk.upjs.veggieprofit.dao.mapper.UserRowMapper;
import sk.upjs.veggieprofit.entity.User;

import java.sql.Statement;
import java.util.Objects;

public class MysqlUserDao implements UserDao {

    private final JdbcTemplate jdbc;

    public MysqlUserDao(JdbcTemplate jdbcTemplate) {
        this.jdbc = jdbcTemplate;
    }

    @Override
    public User findByUsername(String username) {
        String sql = "SELECT id, username, password_hash, created_at FROM app_user WHERE username = ?";
        try {
            return jdbc.queryForObject(sql, new UserRowMapper(), username);     //najde pouzivatel'a podl'a mena, alebo vrati null
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public User save(User user) {
        String sql = "INSERT INTO app_user (username, password_hash) VALUES (?,?)";
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, user.username());
            ps.setString(2, user.passwordHash());
            return ps;
        }, keyHolder);
        long id = Objects.requireNonNull(keyHolder.getKey()).longValue();
        return user.withId(id);
    }
}
