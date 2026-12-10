package sk.upjs.veggieprofit;

import com.mysql.cj.jdbc.MysqlDataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import sk.upjs.veggieprofit.dao.*;
import sk.upjs.veggieprofit.dao.mysql.*;
import sk.upjs.veggieprofit.service.*;

import javax.sql.DataSource;

public enum Factory {
    INSTANCE;

    private JdbcTemplate jdbcTemplate;
    private DataSource dataSource;
    private TransactionTemplate transactionTemplate;
    private UserDao userDao;
    private AuthService authService;
    private CategoryDao categoryDao;
    private ExpenseCategoryDao expenseCategoryDao;
    private ProductDao productDao;
    private ProductService productService;
    private ExpenseDao expenseDao;
    private CategoryService categoryService;
    private ExpenseCategoryService expenseCategoryService;
    private ExpenseService expenseService;
    private SupplierDao supplierDao;
    private SupplierService supplierService;
    private DeliveryDao deliveryDao;
    private DeliveryItemDao deliveryItemDao;
    private DeliveryService deliveryService;
    private SaleDao saleDao;
    private SaleItemDao saleItemDao;
    private SaleService saleService;
    private AnalyticsDao analyticsDao;
    private AnalyticsService analyticsService;

    public DataSource getDataSource() {
        if (dataSource == null) {
            var ds = new MysqlDataSource();
            ds.setUser(System.getProperty("DB_USER", "veggie"));
            ds.setPassword(System.getProperty("DB_PASSWORD", "veggie"));
            ds.setUrl(System.getProperty("DB_JDBC", "jdbc:mysql://localhost:3307/veggieprofit"));
            dataSource = ds;
        }
        return dataSource;
    }

    public JdbcTemplate getJdbcTemplate(){
        if(jdbcTemplate == null){
            jdbcTemplate = new JdbcTemplate(getDataSource());
        }
        return jdbcTemplate;
    }

    public TransactionTemplate getTransactionTemplate(){
        if(transactionTemplate == null){
            var manager = new DataSourceTransactionManager(getDataSource());
            transactionTemplate = new TransactionTemplate(manager);
        }
        return transactionTemplate;
    }

    public UserDao getUserDao() {
        if (userDao == null) {
            userDao = new MysqlUserDao(getJdbcTemplate());
        }
        return userDao;
    }

    public AuthService getAuthService() {
        if (authService == null) {
            authService = new AuthService(
                    getUserDao(),
                    getCategoryDao(),
                    getExpenseCategoryDao(),
                    getTransactionTemplate());
        }
        return authService;
    }

    public CategoryDao getCategoryDao() {
        if(categoryDao == null){
            categoryDao = new MysqlCategoryDao(getJdbcTemplate());
        }
        return categoryDao;
    }

    public ExpenseCategoryDao getExpenseCategoryDao(){
        if(expenseCategoryDao == null){
            expenseCategoryDao = new MysqlExpenseCategoryDao(getJdbcTemplate());
        }
        return expenseCategoryDao;
    }

    public ExpenseService getExpenseService() {
        if (expenseService == null) {
            expenseService = new ExpenseService(getExpenseDao(), getExpenseCategoryDao());
        }
        return expenseService;
    }

    public ProductDao getProductDao(){
        if (productDao == null){
           productDao = new MysqlProductDao(getJdbcTemplate());
        }
        return productDao;
    }

    public ProductService getProductService() {
        if (productService == null) {
            productService = new ProductService(getProductDao(), getCategoryDao(), getExpenseCategoryDao(), getExpenseDao(), getTransactionTemplate());
        }
        return productService;
    }
    public ExpenseDao getExpenseDao() {
        if (expenseDao == null) {
            expenseDao = new MysqlExpenseDao(getJdbcTemplate());
        }
        return expenseDao;
    }

    public CategoryService getCategoryService() {
        if (categoryService == null) {
            categoryService = new CategoryService(getCategoryDao());
        }
        return categoryService;
    }

    public ExpenseCategoryService getExpenseCategoryService() {
        if (expenseCategoryService == null) {
            expenseCategoryService = new ExpenseCategoryService(getExpenseCategoryDao());
        }
        return expenseCategoryService;
    }

    public SupplierDao getSupplierDao() {
        if (supplierDao == null) {
            supplierDao = new MysqlSupplierDao(getJdbcTemplate());
        }
        return supplierDao;
    }

    public SupplierService getSupplierService() {
        if (supplierService == null) {
            supplierService = new SupplierService(getSupplierDao());
        }
        return supplierService;
    }

    public DeliveryDao getDeliveryDao() {
        if (deliveryDao == null) {
            deliveryDao = new MysqlDeliveryDao(getJdbcTemplate());
        }
        return deliveryDao;
    }

    public DeliveryItemDao getDeliveryItemDao() {
        if (deliveryItemDao == null) {
            deliveryItemDao = new MysqlDeliveryItemDao(getJdbcTemplate());
        }
        return deliveryItemDao;
    }

    public DeliveryService getDeliveryService() {
        if (deliveryService == null) {
            deliveryService = new DeliveryService(getDeliveryDao(), getDeliveryItemDao(), getProductDao(),
                    getProductService(), getSupplierDao(), getTransactionTemplate());
        }
        return deliveryService;
    }

    public SaleDao getSaleDao() {
        if (saleDao == null) {
            saleDao = new MysqlSaleDao(getJdbcTemplate());
        }
        return saleDao;
    }

    public SaleItemDao getSaleItemDao() {
        if (saleItemDao == null) {
            saleItemDao = new MysqlSaleItemDao(getJdbcTemplate());
        }
        return saleItemDao;
    }

    public SaleService getSaleService() {
        if (saleService == null) {
            saleService = new SaleService(
                    getSaleDao(),
                    getSaleItemDao(),
                    getProductDao(),
                    getProductService(),
                    getTransactionTemplate()
            );
        }
        return saleService;
    }

    public AnalyticsDao getAnalyticsDao() {
        if (analyticsDao == null) {
            analyticsDao = new MysqlAnalyticsDao(getJdbcTemplate());
        }
        return analyticsDao;
    }

    public AnalyticsService getAnalyticsService() {
        if (analyticsService == null) {
            analyticsService = new AnalyticsService(getAnalyticsDao());
        }
        return analyticsService;
    }
}
