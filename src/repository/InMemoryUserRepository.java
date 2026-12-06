package repository;

import model.User;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Keeps accounts in memory only. Used by the tests. */
public class InMemoryUserRepository implements UserRepository {
    private final List<User> users = new ArrayList<>();
    private final List<String> hashes = new ArrayList<>();

    @Override public boolean exists(String username) { return indexOf(username) >= 0; }
    @Override public int count() { return users.size(); }

    @Override
    public void add(User user, String passwordHash) {
        users.add(user);
        hashes.add(passwordHash);
    }

    @Override
    public Optional<User> find(String username) {
        int i = indexOf(username);
        return i < 0 ? Optional.empty() : Optional.of(users.get(i));
    }

    @Override
    public Optional<String> findHash(String username) {
        int i = indexOf(username);
        return i < 0 ? Optional.empty() : Optional.of(hashes.get(i));
    }

    private int indexOf(String username) {
        for (int i = 0; i < users.size(); i++) {
            if (users.get(i).getUsername().equalsIgnoreCase(username.trim())) return i;
        }
        return -1;
    }
}
