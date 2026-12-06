package model;

import java.time.LocalDateTime;

/**
 * One assignment created by a teacher.
 * Fields are private; other classes use the getters and setters (information hiding).
 * This class only holds data - no validation, no saving, no screens.
 */
public class Assignment {
    private int id;
    private String title;
    private String description;
    private String courseName;
    private LocalDateTime deadline;
    private double totalMarks;
    private LatePolicy latePolicy;
    private boolean published;   // true = students can see it
    private String attachmentPath;   // file the teacher attached (null = none)

    public Assignment(int id, String title, String description, String courseName,
                      LocalDateTime deadline, double totalMarks, LatePolicy latePolicy, boolean published) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.courseName = courseName;
        this.deadline = deadline;
        this.totalMarks = totalMarks;
        this.latePolicy = latePolicy;
        this.published = published;
    }

    public int getId()                   { return id; }
    public void setId(int id)            { this.id = id; }
    public String getTitle()             { return title; }
    public void setTitle(String t)       { this.title = t; }
    public String getDescription()       { return description; }
    public void setDescription(String d) { this.description = d; }
    public String getCourseName()        { return courseName; }
    public void setCourseName(String c)  { this.courseName = c; }
    public LocalDateTime getDeadline()   { return deadline; }
    public void setDeadline(LocalDateTime d) { this.deadline = d; }
    public double getTotalMarks()        { return totalMarks; }
    public void setTotalMarks(double m)  { this.totalMarks = m; }
    public LatePolicy getLatePolicy()    { return latePolicy; }
    public void setLatePolicy(LatePolicy p) { this.latePolicy = p; }
    public boolean isPublished()         { return published; }
    public void setPublished(boolean p)  { this.published = p; }

    public String getAttachmentPath()    { return attachmentPath; }
    public void setAttachmentPath(String p) { this.attachmentPath = p; }

    /** Just the file name of the attachment, or null if there is none. */
    public String getAttachmentName() {
        if (attachmentPath == null) return null;
        return attachmentPath.substring(attachmentPath.lastIndexOf('/') + 1);
    }

    /** True if the deadline has already passed. */
    public boolean isPastDeadline() { return LocalDateTime.now().isAfter(deadline); }
}
