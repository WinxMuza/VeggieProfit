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

public class AuthService {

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

    public User register(String username, String password) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Zadajte používateľské meno!");
        }
        String cleanUsername = username.trim();
        if (cleanUsername.length() > 50) {
            throw new IllegalArgumentException("Meno môže mať najviac 50 znakov!");
        }
        validatePassword(password);
        if (userDao.findByUsername(cleanUsername) != null) {
            throw new IllegalArgumentException("Používateľské meno už existuje!");
        }
        String passwordHash = BCrypt.hashpw(password, BCrypt.gensalt());
        //ulozi noveho pouzivatel'a a prida predvolene kategorie produktov a vydavkov
        return transactionTemplate.execute(status -> {
            User saved = userDao.save(new User(null, cleanUsername, passwordHash, null));

            for (String name : Category.DEFAULTS) {
                categoryDao.save(new Category(null, saved.id(), name));
            }
            for (String name : ExpenseCategory.DEFAULTS) {
                expenseCategoryDao.save(new ExpenseCategory(null, saved.id(), name));
            }
            return saved;
        });
    }

    public void login(String username, String password) {
        if (username == null || password == null) {
            throw new IllegalArgumentException("Nesprávne meno alebo heslo!");
        }
        User user = userDao.findByUsername(username.trim());
        if (user == null || !BCrypt.checkpw(password, user.passwordHash())) {
            throw new IllegalArgumentException("Nesprávne meno alebo heslo!");
        }
        Session.INSTANCE.setCurrentUser(user);
    }

    private void validatePassword(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Zadajte heslo!");
        }
        int length = password.length();
        boolean upper = password.chars().anyMatch(Character::isUpperCase);
        boolean lower = password.chars().anyMatch(Character::isLowerCase);
        boolean digit = password.chars().anyMatch(Character::isDigit);
        boolean special = password.chars().anyMatch(c -> !Character.isLetterOrDigit(c));

        boolean strong = (length >= 8 && upper && lower && digit && special);

        if (!strong) {
            throw new IllegalArgumentException("Heslo je príliš slabé! Použite aspoň 8 znakov: veľké a malé písmeno, číslo a špeciálny znak.");
        }
    }
}