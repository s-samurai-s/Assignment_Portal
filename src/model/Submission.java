package model;

import java.time.LocalDateTime;

/** One file handed in by one student for one assignment. Only holds data. */
public class Submission {
    private final int assignmentId;
    private final String studentUsername;
    private final String studentName;
    private final String filePath;          // relative path inside the data folder
    private final LocalDateTime submittedAt;
    private final boolean late;             // true if handed in after the deadline

    public Submission(int assignmentId, String studentUsername, String studentName,
                      String filePath, LocalDateTime submittedAt, boolean late) {
        this.assignmentId = assignmentId;
        this.studentUsername = studentUsername;
        this.studentName = studentName;
        this.filePath = filePath;
        this.submittedAt = submittedAt;
        this.late = late;
    }

    public int getAssignmentId()          { return assignmentId; }
    public String getStudentUsername()    { return studentUsername; }
    public String getStudentName()        { return studentName; }
    public String getFilePath()           { return filePath; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public boolean isLate()               { return late; }

    // grading (set by the teacher; students only see it once it is released)
    private Double marks;          // null = not graded yet
    private String feedback = "";
    private boolean released;      // true = the student may see marks + feedback

    public Double getMarks()            { return marks; }
    public String getFeedback()         { return feedback; }
    public boolean isReleased()         { return released; }
    public boolean isGraded()           { return marks != null; }
    public void setGrade(Double marks, String feedback, boolean released) {
        this.marks = marks;
        this.feedback = feedback == null ? "" : feedback;
        this.released = released;
    }

    public String getFileName() {
        return filePath.substring(filePath.lastIndexOf('/') + 1);
    }
}
