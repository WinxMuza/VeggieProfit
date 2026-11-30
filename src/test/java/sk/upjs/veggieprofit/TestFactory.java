package sk.upjs.veggieprofit;

import com.mysql.cj.jdbc.MysqlDataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.MountableFile;

public enum TestFactory {
    INSTANCE;
    private final Object lock = new Object();

    private MySQLContainer mysql;
    private JdbcTemplate jdbcTemplate;

    public MySQLContainer getMysql() {
        if (mysql == null) {
            synchronized (lock) {
                if (mysql == null) {
                    var container = new MySQLContainer("mysql:8.4").withDatabaseName("veggieprofit")
                            .withCopyFileToContainer(MountableFile.forHostPath("./init.sql"), "/docker-entrypoint-initdb.d/init.sql");
                    container.start();
                    mysql = container;
                }
            }
        }
        return mysql;
    }

    public JdbcTemplate getJdbcTemplate() {
        if (jdbcTemplate == null) {
            var db = getMysql();
            var dataSource = new MysqlDataSource();
            dataSource.setUser(db.getUsername());
            dataSource.setPassword(db.getPassword());
            dataSource.setUrl(db.getJdbcUrl());
            jdbcTemplate = new JdbcTemplate(dataSource);
        }
        return jdbcTemplate;
    }
}
