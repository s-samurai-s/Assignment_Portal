package repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * The SQL database (SQLite: one file, no server to install).
 * Creates the tables the first time the program starts.
 * Needs the sqlite-jdbc jar in the "lib" folder (see README).
 */
public class Database {
    private final String url;

    public Database(String dbFile) {
        Path file = Paths.get(dbFile).toAbsolutePath();
        try {
            Files.createDirectories(file.getParent());
        } catch (IOException e) {
            throw new IllegalStateException("Could not create the data folder: " + e.getMessage(), e);
        }
        this.url = "jdbc:sqlite:" + file;
        createTables();
    }

    /** A new connection. Callers close it with try-with-resources. */
    public Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    private void createTables() {
        try (Connection c = connect(); Statement st = c.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS users ("
                    + " username TEXT PRIMARY KEY COLLATE NOCASE,"
                    + " password_hash TEXT NOT NULL,"
                    + " full_name TEXT NOT NULL,"
                    + " role TEXT NOT NULL)");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS assignments ("
                    + " id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " title TEXT NOT NULL,"
                    + " description TEXT NOT NULL,"
                    + " course_name TEXT NOT NULL,"
                    + " deadline TEXT NOT NULL,"
                    + " total_marks REAL NOT NULL,"
                    + " late_policy TEXT NOT NULL,"
                    + " published INTEGER NOT NULL,"
                    + " attachment_path TEXT)");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS submissions ("
                    + " assignment_id INTEGER NOT NULL,"
                    + " student_username TEXT NOT NULL,"
                    + " student_name TEXT NOT NULL,"
                    + " file_path TEXT NOT NULL,"
                    + " submitted_at TEXT NOT NULL,"
                    + " late INTEGER NOT NULL,"
                    + " marks REAL,"
                    + " feedback TEXT NOT NULL DEFAULT '',"
                    + " released INTEGER NOT NULL DEFAULT 0,"
                    + " PRIMARY KEY (assignment_id, student_username))");
        } catch (SQLException e) {
            throw new IllegalStateException("Could not open the database: " + e.getMessage()
                    + "\nIs lib/sqlite-jdbc.jar present?", e);
        }
    }
}
