import model.LatePolicy;
import model.Role;
import repository.*;
import service.*;
import repository.FileStore;

import java.io.File;
import java.nio.file.Files;
import model.User;

/** Simple console tests (no JUnit needed). Uses the in-memory repo => shows DIP in action. */
public class TestRunner {
    static int pass = 0, fail = 0;
    static void check(String name, boolean ok) { System.out.println((ok ? "PASS  " : "FAIL  ") + name); if (ok) pass++; else fail++; }

    interface Action { void run() throws Exception; }
    static boolean throwsValidation(Action action) {
        try { action.run(); return false; } catch (ValidationException e) { return true; } catch (Exception e) { return false; }
    }

    public static void main(String[] a) throws Exception {
        AssignmentValidator v = new AssignmentValidator();
        check("45 February rejected", v.parseDeadline("2027-02-45 10:00") == null);
        check("30 February rejected", v.parseDeadline("2027-02-30 10:00") == null);
        check("Month 13 rejected", v.parseDeadline("2027-13-01 10:00") == null);
        check("Hour 25 rejected", v.parseDeadline("2027-01-01 25:00") == null);
        check("29 Feb non-leap rejected", v.parseDeadline("2027-02-29 10:00") == null);
        check("29 Feb leap year accepted", v.parseDeadline("2028-02-29 10:00") != null);
        check("Garbage date rejected", v.parseDeadline("tomorrow") == null);
        check("Valid input -> no errors", v.validate("Lab 1", "Solve questions", "SDA", "2099-01-01 10:00", "10", true).isEmpty());
        check("Empty form -> 5 errors", v.validate("", "", "", "", "", true).size() == 5);
        check("Negative marks rejected", !v.validate("Lab 1", "Desc", "SDA", "2099-01-01 10:00", "-5", true).isEmpty());
        check("Marks 101 rejected", !v.validate("Lab 1", "Desc", "SDA", "2099-01-01 10:00", "101", true).isEmpty());
        check("Marks 'abc' rejected", !v.validate("Lab 1", "Desc", "SDA", "2099-01-01 10:00", "abc", true).isEmpty());
        check("Past deadline rejected on create", !v.validate("Lab 1", "Desc", "SDA", "2000-01-01 10:00", "10", true).isEmpty());
        check("Past deadline allowed on update", v.validate("Lab 1", "Desc", "SDA", "2000-01-01 10:00", "10", false).isEmpty());

        AssignmentService s = new AssignmentService(new InMemoryAssignmentRepository(), v);
        var created = s.createAssignment("Lab 1", "Solve it", "SDA", "2099-01-01 10:00", "10", LatePolicy.BLOCK, true);
        check("Create assigns id 1", created.getId() == 1);
        check("Read returns 1 record", s.getAllAssignments().size() == 1);
        s.updateAssignment(1, "Lab 1 v2", "Solve it again", "SDA", "2099-02-01 10:00", "20", LatePolicy.FLAG, false);
        check("Update changes title", s.getAssignment(1).getTitle().equals("Lab 1 v2"));
        check("Update changes marks", s.getAssignment(1).getTotalMarks() == 20);
        boolean threw = false;
        try { s.createAssignment("", "", "", "bad", "x", LatePolicy.BLOCK, false); } catch (ValidationException e) { threw = true; }
        check("Invalid create throws ValidationException", threw);
        check("Invalid create saved nothing", s.getAllAssignments().size() == 1);
        s.deleteAssignment(1);
        check("Delete removes record", s.getAllAssignments().isEmpty());
        threw = false;
        try { s.deleteAssignment(99); } catch (java.util.NoSuchElementException e) { threw = true; }
        check("Deleting missing id throws", threw);

        File f = File.createTempFile("assign", ".txt"); f.delete();
        AssignmentService fs = new AssignmentService(new FileAssignmentRepository(f.getPath()), v);
        fs.createAssignment("Persist\tme", "Line1\nLine2", "BCS-3B", "2099-05-05 12:30", "15.5", LatePolicy.FLAG, true);
        AssignmentService reload = new AssignmentService(new FileAssignmentRepository(f.getPath()), v);
        var r = reload.getAssignment(1);
        check("File persistence reload (tabs/newlines survive)", r.getTitle().equals("Persist\tme") && r.getDescription().equals("Line1\nLine2") && r.getTotalMarks() == 15.5);
        // ids must stay the same after a reload, even when an earlier record was deleted
        fs.createAssignment("Second", "Desc", "SDA", "2099-06-06 12:30", "5", LatePolicy.BLOCK, true);
        fs.deleteAssignment(1);
        AssignmentService reload2 = new AssignmentService(new FileAssignmentRepository(f.getPath()), v);
        check("Ids are kept after delete + reload", reload2.getAssignment(2).getTitle().equals("Second"));
        var third = reload2.createAssignment("Third", "Desc", "SDA", "2099-07-07 12:30", "5", LatePolicy.BLOCK, true);
        check("New id continues after reload", third.getId() == 3);
        f.delete();

        // ---------- login tests ----------
        AuthService auth = new AuthService();
        check("Teacher login works", auth.login("teacher", "teacher123").map(u -> u.getRole() == Role.TEACHER).orElse(false));
        check("Student login works", auth.login("student", "student123").map(u -> u.getRole() == Role.STUDENT).orElse(false));
        check("Username is not case-sensitive", auth.login("TEACHER", "teacher123").isPresent());
        check("Wrong password rejected", auth.login("teacher", "wrong").isEmpty());
        check("Password is case-sensitive", auth.login("teacher", "TEACHER123").isEmpty());
        check("Unknown user rejected", auth.login("nobody", "teacher123").isEmpty());
        check("Null input rejected", auth.login(null, null).isEmpty());

        // ---------- student only sees published ----------
        AssignmentService vis = new AssignmentService(new InMemoryAssignmentRepository(), v);
        vis.createAssignment("Public one", "Desc", "SDA", "2099-01-01 10:00", "10", LatePolicy.BLOCK, true);
        vis.createAssignment("Draft one", "Desc", "SDA", "2099-01-01 10:00", "10", LatePolicy.BLOCK, false);
        check("Students only see published", vis.getPublishedAssignments().size() == 1);
        check("Teachers see all", vis.getAllAssignments().size() == 2);

        // ---------- create account ----------
        AuthService reg = new AuthService();
        check("New student account can log in", regOk(reg, "Ali Khan", "ali_k", "secret1", "secret1", Role.STUDENT, "")
                && reg.login("ALI_K", "secret1").isPresent());
        check("Wrong password still rejected", reg.login("ali_k", "nope").isEmpty());
        check("Duplicate username rejected", !regOk(reg, "Ali Two", "Ali_K", "secret1", "secret1", Role.STUDENT, ""));
        check("Short password rejected", !regOk(reg, "Bob", "bob1", "123", "123", Role.STUDENT, ""));
        check("Password mismatch rejected", !regOk(reg, "Bob", "bob1", "secret1", "secret2", Role.STUDENT, ""));
        check("Bad username rejected", !regOk(reg, "Bob", "b o b!", "secret1", "secret1", Role.STUDENT, ""));
        check("Teacher needs the code", !regOk(reg, "Sir T", "sirt", "secret1", "secret1", Role.TEACHER, "wrong")
                && regOk(reg, "Sir T", "sirt", "secret1", "secret1", Role.TEACHER, AuthService.TEACHER_CODE)
                && reg.login("sirt", "secret1").get().getRole() == Role.TEACHER);

        // ---------- attachments + submissions (use a temporary folder) ----------
        File tmp = Files.createTempDirectory("portal").toFile();
        FileStore store = new FileStore(new File(tmp, "data").getPath());
        AssignmentService as = new AssignmentService(new InMemoryAssignmentRepository(), v, store);
        SubmissionService subs = new SubmissionService(new FileSubmissionRepository(new File(tmp, "subs.txt").getPath()), as, store);
        File doc = new File(tmp, "brief.txt");   Files.writeString(doc.toPath(), "hello");
        File work = new File(tmp, "answer.txt"); Files.writeString(work.toPath(), "my answer");
        File empty = new File(tmp, "empty.txt"); empty.createNewFile();

        var open = as.createAssignment("Open one", "Desc", "SDA", "2099-01-01 10:00", "10", LatePolicy.BLOCK, true);
        var draft = as.createAssignment("Draft", "Desc", "SDA", "2099-01-01 10:00", "10", LatePolicy.BLOCK, false);
        var lateBlock = as.createAssignment("Late blocked", "Desc", "SDA", "2099-01-01 10:00", "10", LatePolicy.BLOCK, true);
        var lateFlag = as.createAssignment("Late flagged", "Desc", "SDA", "2099-01-01 10:00", "10", LatePolicy.FLAG, true);
        lateBlock.setDeadline(java.time.LocalDateTime.now().minusDays(1));   // pretend the deadline passed
        lateFlag.setDeadline(java.time.LocalDateTime.now().minusDays(1));

        as.attachFile(open.getId(), doc);
        check("Teacher can attach a file", open.getAttachmentName().equals("brief.txt") && Files.exists(as.getAttachmentFile(open)));
        check("Empty attachment rejected", as.checkAttachment(empty) != null);
        as.removeAttachment(open.getId());
        check("Attachment can be removed", open.getAttachmentPath() == null);

        User stu = auth.login("student", "student123").get();
        User teach = auth.login("teacher", "teacher123").get();
        var sub = subs.submit(stu, open.getId(), work);
        check("Student can submit", !sub.isLate() && subs.findSubmission(open.getId(), "student").isPresent());
        subs.submit(stu, open.getId(), doc);
        check("Re-submit replaces (still 1 submission)", subs.getSubmissions(open.getId()).size() == 1
                && subs.getSubmissions(open.getId()).get(0).getFileName().equals("brief.txt"));
        check("Teacher cannot submit", throwsValidation(() -> subs.submit(teach, open.getId(), work)));
        check("Draft cannot be submitted", throwsValidation(() -> subs.submit(stu, draft.getId(), work)));
        check("Empty file cannot be submitted", throwsValidation(() -> subs.submit(stu, open.getId(), empty)));
        check("Late + BLOCK refused", throwsValidation(() -> subs.submit(stu, lateBlock.getId(), work)));
        check("Late + FLAG accepted and flagged", subs.submit(stu, lateFlag.getId(), work).isLate());

        // ---------- separate folders + who can see which submissions ----------
        as.attachFile(open.getId(), doc);
        check("Teacher file goes in data/assignments/files", open.getAttachmentPath().startsWith("assignments/files/")
                && Files.exists(new File(tmp, "data/assignments/files/" + open.getId() + "/brief.txt").toPath()));
        check("Student file goes in data/submissions/files", subs.findSubmission(open.getId(), "student").get().getFilePath()
                .startsWith("submissions/files/" + open.getId() + "/student/"));
        check("Student file is stored on disk", Files.exists(subs.getFile(subs.findSubmission(open.getId(), "student").get())));

        User other = new User("other", "x", "Other Student", Role.STUDENT);
        subs.submit(other, open.getId(), work);
        check("Teacher sees every submission", subs.getVisibleSubmissions(teach).size() == 3);   // open x2 + lateFlag x1
        check("Student sees only their own", subs.getVisibleSubmissions(stu).size() == 2
                && subs.getVisibleSubmissions(stu).stream().allMatch(x -> x.getStudentUsername().equals("student")));
        check("Other student sees only theirs", subs.getVisibleSubmissions(other).size() == 1);
        check("Newest submission is listed first", subs.getVisibleSubmissions(teach).get(0).getSubmittedAt()
                .compareTo(subs.getVisibleSubmissions(teach).get(2).getSubmittedAt()) >= 0);

        // the list files are created inside their own folders
        // ---------- grading, file types, access ----------
        File exe = new File(tmp, "virus.exe"); Files.writeString(exe.toPath(), "x");
        check("Unsafe file type is rejected", subs.checkFile(exe) != null && subs.checkFile(work) == null);
        var mine = subs.findSubmission(open.getId(), "student").get();
        check("Teacher can grade", gradeOk(subs, teach, mine, "8", "Good", true) && mine.getMarks() == 8.0 && mine.isReleased());
        check("Marks above total rejected", throwsValidation(() -> subs.grade(teach, mine, "11", "", false)));
        check("Student cannot grade", throwsValidation(() -> subs.grade(stu, mine, "5", "", true)));
        check("Cannot release without marks", throwsValidation(() -> subs.grade(teach, mine, "", "", true)));
        check("Grade is saved to the list file", new FileSubmissionRepository(new File(tmp, "subs.txt").getPath())
                .find(open.getId(), "student").get().getFeedback().equals("Good"));
        check("Student can get own file", subs.getFileFor(stu, mine) != null);
        check("Other student cannot get the file", throwsSecurity(() -> subs.getFileFor(other, mine)));

        File listFile = new File(tmp, "data/submissions/submissions.txt");
        SubmissionService persisted = new SubmissionService(new FileSubmissionRepository(listFile.getPath()), as, store);
        persisted.submit(stu, open.getId(), work);
        check("Submission list file is created in its own folder", listFile.exists());
        check("Submission list survives a reload", new FileSubmissionRepository(listFile.getPath()).findAll().size() == 1);
        File assignList = new File(tmp, "data/assignments/assignments.txt");
        new AssignmentService(new FileAssignmentRepository(assignList.getPath()), v, store)
                .createAssignment("Saved", "Desc", "SDA", "2099-01-01 10:00", "10", LatePolicy.BLOCK, true);
        check("Assignment list file is created in its own folder", assignList.exists());

        subs.deleteForAssignment(open.getId());
        check("Deleting submissions removes them", subs.getSubmissions(open.getId()).isEmpty());
        check("Deleting submissions removes their folder", !Files.exists(new File(tmp, "data/submissions/files/" + open.getId()).toPath()));

        // ---------- plagiarism checker ----------
        String essay = "The layered architecture separates the user interface from the business rules and the storage code "
                + "so that each layer can change without breaking the others and the system stays easy to test.";
        check("Identical text = 100%", SimilarityCalculator.percentSimilar(essay, essay) == 100);
        check("Capitals, spacing and punctuation do not hide copying",
                SimilarityCalculator.percentSimilar(essay, essay.toUpperCase().replace(" ", "   ").replace(",", ";!")) == 100);
        check("Completely different text = 0%", SimilarityCalculator.percentSimilar(essay,
                "Bananas grow in warm climates where rainfall is plentiful and the soil drains quickly after storms.") == 0);
        String copiedPart = "Introduction to my own work which is original. " + essay + " Conclusion that I wrote myself today.";
        int part = SimilarityCalculator.percentSimilar(essay, copiedPart);
        check("A copied paragraph inside other text is caught (" + part + "%)", part == 100);
        String reworded = essay.replace("separates", "splits").replace("easy to test", "simple to verify");
        int rw = SimilarityCalculator.percentSimilar(essay, reworded);
        check("Light rewording scores between 20% and 99% (" + rw + "%)", rw > 20 && rw < 100);
        check("Empty text = 0%", SimilarityCalculator.percentSimilar("", essay) == 0 && SimilarityCalculator.percentSimilar("!!!", "???") == 0);
        check("Very short texts can still match", SimilarityCalculator.percentSimilar("hello world", "Hello, world!") == 100);

        PlagiarismService plag = new PlagiarismService(subs);
        var pa = as.createAssignment("Essay", "Write", "SDA", "2099-01-01 10:00", "10", LatePolicy.BLOCK, true);
        User s1 = new User("s1", "x", "Alice", Role.STUDENT), s2 = new User("s2", "x", "Bob", Role.STUDENT),
             s3 = new User("s3", "x", "Carol", Role.STUDENT), s4 = new User("s4", "x", "Dan", Role.STUDENT);
        File f1 = new File(tmp, "alice.txt"); Files.writeString(f1.toPath(), essay);
        File f2 = new File(tmp, "bob.txt");   Files.writeString(f2.toPath(), "Intro words here. " + essay + " My own ending.");
        File f3 = new File(tmp, "carol.txt"); Files.writeString(f3.toPath(), "Bananas grow in warm climates where rainfall is plentiful and the soil drains quickly after storms.");
        File f4 = new File(tmp, "dan.pdf");   Files.write(f4.toPath(), new byte[]{'%', 'P', 'D', 'F', 0, 1, 2, 3});
        subs.submit(s1, pa.getId(), f1); subs.submit(s2, pa.getId(), f2); subs.submit(s3, pa.getId(), f3); subs.submit(s4, pa.getId(), f4);

        var report = plag.check(teach, pa.getId());
        check("Loads 4 files, compares 3 pairs by text (the pdf has no readable text)", report.getFilesCompared() == 4 && report.getMatches().size() == 3);
        var top = report.getMatches().get(0);
        check("Highest pair is Alice + Bob at 100% / HIGH", top.getPercent() == 100 && top.getLevel() == model.PlagiarismMatch.Level.HIGH
                && java.util.Set.of(top.getFirst().getStudentName(), top.getSecond().getStudentName()).equals(java.util.Set.of("Alice", "Bob")));
        check("Unrelated pairs are LOW", report.getMatches().get(2).getPercent() == 0 && report.getMatches().get(2).getLevel() == model.PlagiarismMatch.Level.LOW);
        check("Results are sorted highest first", report.getMatches().get(0).getPercent() >= report.getMatches().get(1).getPercent()
                && report.getMatches().get(1).getPercent() >= report.getMatches().get(2).getPercent());
        check("Unreadable PDF is reported as skipped", report.getSkipped().size() == 1 && report.getSkipped().get(0).contains("Dan"));
        check("Student cannot run the check", throwsValidation(() -> plag.check(s1, pa.getId())));

        // an exact copy of a file we cannot read (a pdf) is still caught
        File f5 = new File(tmp, "erin.pdf"); Files.copy(f4.toPath(), f5.toPath());
        User s5 = new User("s5", "x", "Erin", Role.STUDENT);
        subs.submit(s5, pa.getId(), f5);
        var withCopy = plag.check(teach, pa.getId());
        check("Identical PDFs are flagged 100% (identical file)", withCopy.getMatches().stream()
                .anyMatch(m -> m.isIdenticalFile() && m.getPercent() == 100));

        // a real .docx (a zip with word/document.xml) is read too
        File docx1 = new File(tmp, "w1.docx"), docx2 = new File(tmp, "w2.docx");
        for (File d : new File[]{docx1, docx2}) {
            try (java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(d))) {
                z.putNextEntry(new java.util.zip.ZipEntry("word/document.xml"));
                String body = d == docx1 ? essay : "Different heading. " + essay;   // not byte-identical
                z.write(("<w:document><w:body><w:p><w:r><w:t>" + body + "</w:t></w:r></w:p></w:body></w:document>").getBytes("UTF-8"));
                z.closeEntry();
            }
        }
        check("Word text is extracted", TextExtractor.extract(docx1.toPath()).contains("layered architecture"));
        var pb = as.createAssignment("Word essay", "Write", "SDA", "2099-01-01 10:00", "10", LatePolicy.BLOCK, true);
        subs.submit(s1, pb.getId(), docx1); subs.submit(s2, pb.getId(), docx2);
        var wordReport = plag.check(teach, pb.getId());
        check("Copied Word documents are caught", wordReport.getMatches().size() == 1 && wordReport.getMatches().get(0).getPercent() == 100);
        var lonely = as.createAssignment("Lonely", "Write", "SDA", "2099-01-01 10:00", "10", LatePolicy.BLOCK, true);
        check("Fewer than 2 submissions = no pairs", plag.check(teach, lonely.getId()).getMatches().isEmpty());

        System.out.println("\n" + pass + " passed, " + fail + " failed");
        System.exit(fail == 0 ? 0 : 1);
    }

    private static boolean gradeOk(SubmissionService subs, User t, model.Submission s, String m, String f, boolean r) {
        try { subs.grade(t, s, m, f, r); return true; } catch (Exception e) { return false; }
    }

    private static boolean throwsSecurity(Runnable r) {
        try { r.run(); return false; } catch (SecurityException e) { return true; }
    }

    private static boolean regOk(AuthService a, String n, String u, String p, String c, Role r, String code) {
        try { a.register(n, u, p, c, r, code); return true; } catch (ValidationException e) { return false; }
    }
}
