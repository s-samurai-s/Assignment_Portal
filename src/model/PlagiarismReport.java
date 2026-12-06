package model;

import java.util.List;

/** Everything one plagiarism check produced. Only holds data. */
public class PlagiarismReport {
    private final int filesCompared;          // how many submissions were actually compared
    private final List<PlagiarismMatch> matches;   // every pair, highest similarity first
    private final List<String> skipped;       // submissions that could not be read, with the reason

    public PlagiarismReport(int filesCompared, List<PlagiarismMatch> matches, List<String> skipped) {
        this.filesCompared = filesCompared;
        this.matches = matches;
        this.skipped = skipped;
    }

    public int getFilesCompared()          { return filesCompared; }
    public List<PlagiarismMatch> getMatches() { return matches; }
    public List<String> getSkipped()       { return skipped; }
}
