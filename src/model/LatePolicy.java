package model;

/** What happens when a student submits after the deadline. */
public enum LatePolicy {
    BLOCK("Block late submissions"),
    FLAG("Accept but flag as late");

    private final String label;

    LatePolicy(String label) { this.label = label; }

    /** The text shown in the drop-down box. */
    @Override public String toString() { return label; }
}
