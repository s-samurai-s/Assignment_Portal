package service;

import java.util.List;

/** Thrown when the user's input breaks a rule. Carries ALL the error messages. */
public class ValidationException extends Exception {
    private final List<String> errors;

    public ValidationException(List<String> errors) {
        super(String.join("\n", errors));
        this.errors = errors;
    }

    public List<String> getErrors() { return errors; }
}
