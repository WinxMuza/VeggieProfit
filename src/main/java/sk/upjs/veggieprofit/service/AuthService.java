package sk.upjs.veggieprofit.service;

import org.mindrot.jbcrypt.BCrypt;
import org.springframework.transaction.support.TransactionTemplate;
import sk.upjs.veggieprofit.Session;
import sk.upjs.veggieprofit.dao.CategoryDao;
import sk.upjs.veggieprofit.dao.ExpenseCategoryDao;
import sk.upjs.veggieprofit.dao.UserDao;
import sk.upjs.veggieprofit.entity.Category;
import sk.upjs.veggieprofit.entity.ExpenseCategory;
import sk.upjs.veggieprofit.entity.User;

import java.util.List;

public class AuthService {

    private static final List<String> DEFAULT_CATEGORIES = List.of("Ovocie", "Zelenina");
    private static final List<String> DEFAULT_EXPENSE_CATEGORY = List.of("Nájomné", "Energie", "Odpis tovaru", "Iné");
    private final UserDao userDao;
    private final CategoryDao categoryDao;
    private final ExpenseCategoryDao expenseCategoryDao;
    private final TransactionTemplate transactionTemplate;

    public AuthService(UserDao userDao, CategoryDao categoryDao, ExpenseCategoryDao expenseCategoryDao, TransactionTemplate transactionTemplate) {
        this.userDao = userDao;
        this.categoryDao = categoryDao;
        this.expenseCategoryDao = expenseCategoryDao;
        this.transactionTemplate = transactionTemplate;
    }

    public User register (String username, String password){
        if(username == null || username.isBlank()){
            throw new IllegalArgumentException("Zadajte pouzivatelske meno!");
        }
        if(password == null || password.length() < 8 ){
            throw new IllegalArgumentException("Heslo musi mat' aspon 8 znakov!");
        }
        if(userDao.findByUsername(username) != null){
            throw new IllegalArgumentException("Pouzivatelske meno uz existuje!");
        }
        String passwordHash = BCrypt.hashpw(password, BCrypt.gensalt());

        return transactionTemplate.execute(status -> {
            User saved = userDao.save(new User(null, username, passwordHash, null));

            for(String name: DEFAULT_CATEGORIES){
                categoryDao.save(new Category(null, saved.id(), name));
            }
            for (String name: DEFAULT_EXPENSE_CATEGORY){
                expenseCategoryDao.save(new ExpenseCategory(null, saved.id(), name));
            }
            return saved;
        });
    }

    public void login(String username, String password){
        User user = userDao.findByUsername(username);
        if(user == null || !BCrypt.checkpw(password, user.passwordHash())){
            throw new IllegalArgumentException("Nespravne meno alebo heslo!");
        }
        Session.INSTANCE.setCurrentUser(user);
    }
}
