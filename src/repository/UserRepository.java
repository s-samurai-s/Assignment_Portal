package repository;

import model.User;
import java.util.Optional;

/** The contract for storing user accounts. Passwords are only ever stored as hashes. */
public interface UserRepository {
    boolean exists(String username);                      // not case-sensitive
    void add(User user, String passwordHash);
    Optional<User> find(String username);                 // the returned User has an empty password
    Optional<String> findHash(String username);
    int count();
}
