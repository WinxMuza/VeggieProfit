package sk.upjs.veggieprofit;

import com.mysql.cj.jdbc.MysqlDataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.MountableFile;

import javax.sql.DataSource;

public enum TestFactory {
    INSTANCE;
    private final Object lock = new Object();

    private MySQLContainer mysql;
    private JdbcTemplate jdbcTemplate;
    private DataSource dataSource;
    private TransactionTemplate transactionTemplate;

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

    public DataSource getDataSource(){
        if(dataSource == null){
            var db = getMysql();
            var ds = new MysqlDataSource();
            ds.setUser(db.getUsername());
            ds.setPassword(db.getPassword());
            ds.setUrl(db.getJdbcUrl());
            dataSource = ds;
        }
        return dataSource;
    }

    public JdbcTemplate getJdbcTemplate() {
        if (jdbcTemplate == null) {
            jdbcTemplate = new JdbcTemplate(getDataSource());
        }
        return jdbcTemplate;
    }

    public TransactionTemplate getTransactionTemplate() {
        if(transactionTemplate == null){
            var manager = new DataSourceTransactionManager(getDataSource());
            transactionTemplate = new TransactionTemplate(manager);
        }
        return transactionTemplate;
    }
}
