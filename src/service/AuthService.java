package service;

import model.Role;
import model.User;
import repository.InMemoryUserRepository;
import repository.UserRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Handles creating accounts and logging in. Accounts live in the UserRepository (the SQL "users" table);
 * passwords are stored as salted hashes. On the very first start two demo accounts are created.
 */
public class AuthService {
    /** Anyone creating a TEACHER account must type this code. Change it before handing the program out. */
    public static final String TEACHER_CODE = "SDA-TEACHER";

    private final UserRepository users;

    public AuthService() { this(new InMemoryUserRepository()); }

    public AuthService(UserRepository users) {
        this.users = users;
        if (users.count() == 0) {    // first start: create the demo accounts shown in the README
            users.add(new User("teacher", "", "Teacher Account", Role.TEACHER), PasswordHasher.hash("teacher123"));
            users.add(new User("student", "", "Student Account", Role.STUDENT), PasswordHasher.hash("student123"));
        }
    }

    /** Creates a new account. Throws ValidationException listing every problem found. */
    public synchronized User register(String fullName, String username, String password, String confirm,
                                      Role role, String teacherCode) throws ValidationException {
        List<String> errors = new ArrayList<>();
        fullName = fullName == null ? "" : fullName.trim();
        username = username == null ? "" : username.trim();
        password = password == null ? "" : password;

        if (fullName.length() < 2 || fullName.length() > 50) errors.add("Full name must be 2-50 characters.");
        if (!username.matches("[A-Za-z0-9_.]{3,20}")) {
            errors.add("Username must be 3-20 letters, digits, '_' or '.'.");
        } else if (users.exists(username)) {
            errors.add("That username is already taken.");
        }
        if (password.length() < 6) errors.add("Password must be at least 6 characters.");
        else if (!password.equals(confirm)) errors.add("The two passwords do not match.");
        if (role == Role.TEACHER && !TEACHER_CODE.equals(teacherCode)) errors.add("Wrong teacher code.");
        if (!errors.isEmpty()) throw new ValidationException(errors);

        User user = new User(username, "", fullName, role);
        users.add(user, PasswordHasher.hash(password));
        return user;
    }

    /**
     * Checks the username and password.
     * @return the User if correct, or an empty Optional if wrong
     */
    public Optional<User> login(String username, String password) {
        if (username == null || password == null) return Optional.empty();
        Optional<String> hash = users.findHash(username);
        if (hash.isEmpty() || !PasswordHasher.matches(password, hash.get())) return Optional.empty();
        return users.find(username);
    }
}
