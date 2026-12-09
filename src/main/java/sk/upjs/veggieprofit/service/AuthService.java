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

    // Sluzba dostane vsetky DAO a transakcie zvonka (z Factory alebo z testu)
    public AuthService(UserDao userDao, CategoryDao categoryDao, ExpenseCategoryDao expenseCategoryDao, TransactionTemplate transactionTemplate) {
        this.userDao = userDao;
        this.categoryDao = categoryDao;
        this.expenseCategoryDao = expenseCategoryDao;
        this.transactionTemplate = transactionTemplate;
    }

    // Zaregistruje noveho pouzivatela: skontroluje udaje, zahesuje heslo a v jednej transakcii ulozi pouzivatela aj jeho predvolene kategorie
    public User register(String username, String password) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Zadajte používateľské meno!");
        }
        String cleanUsername = username.trim();
        validatePassword(password);
        if (userDao.findByUsername(cleanUsername) != null) {
            throw new IllegalArgumentException("Používateľské meno už existuje!");
        }
        String passwordHash = BCrypt.hashpw(password, BCrypt.gensalt());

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

    // Prihlasi pouzivatela a ulozi ho do Session, pri chybe nehovorime, ci je zle meno alebo heslo (bezpecnost)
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

    // Skontroluje silu hesla podla pravidiel z prednasky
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