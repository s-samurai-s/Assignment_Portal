package repository;

import model.Assignment;
import java.util.List;
import java.util.Optional;

/**
 * The "contract" for storing assignments (Dependency Inversion Principle).
 * The service only knows about this interface, so we can store data in a file,
 * in memory, or in a database without changing the service.
 */
public interface AssignmentRepository {
    Assignment save(Assignment assignment);   // Create (gives it a new id)
    Optional<Assignment> findById(int id);    // Read one
    List<Assignment> findAll();               // Read all
    boolean update(Assignment assignment);    // Update
    boolean deleteById(int id);               // Delete
}
