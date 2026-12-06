package repository;

import model.Assignment;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Keeps assignments in a list in memory only. Used by the tests. */
public class InMemoryAssignmentRepository implements AssignmentRepository {
    private final List<Assignment> assignments = new ArrayList<>();
    private int nextId = 1;

    @Override
    public Assignment save(Assignment a) {
        a.setId(nextId++);
        assignments.add(a);
        return a;
    }

    /** Adds an assignment that already has an id (used when loading from a file). */
    protected void addExisting(Assignment a) {
        assignments.add(a);
        nextId = Math.max(nextId, a.getId() + 1);
    }

    @Override
    public Optional<Assignment> findById(int id) {
        for (Assignment a : assignments) {
            if (a.getId() == id) return Optional.of(a);
        }
        return Optional.empty();
    }

    @Override
    public List<Assignment> findAll() { return new ArrayList<>(assignments); }

    @Override
    public boolean update(Assignment updated) {
        for (int i = 0; i < assignments.size(); i++) {
            if (assignments.get(i).getId() == updated.getId()) {
                assignments.set(i, updated);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean deleteById(int id) {
        return assignments.removeIf(a -> a.getId() == id);
    }
}
