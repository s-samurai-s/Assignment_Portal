package model;

/** The result of comparing two students' submissions for the same assignment. Only holds data. */
public class PlagiarismMatch {
    /** How worrying a similarity score is. */
    public enum Level {
        HIGH("High"), MEDIUM("Medium"), LOW("Low");
        private final String label;
        Level(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public static final int HIGH_FROM = 70;     // 70% or more shared text = High
    public static final int MEDIUM_FROM = 40;   // 40% - 69% = Medium, below that = Low

    private final Submission first;
    private final Submission second;
    private final int percent;            // 0 - 100
    private final boolean identicalFile;  // the two files are byte-for-byte the same

    public PlagiarismMatch(Submission first, Submission second, int percent, boolean identicalFile) {
        this.first = first;
        this.second = second;
        this.percent = percent;
        this.identicalFile = identicalFile;
    }

    public Submission getFirst()      { return first; }
    public Submission getSecond()     { return second; }
    public int getPercent()           { return percent; }
    public boolean isIdenticalFile()  { return identicalFile; }

    public Level getLevel() {
        return percent >= HIGH_FROM ? Level.HIGH : percent >= MEDIUM_FROM ? Level.MEDIUM : Level.LOW;
    }
}
