# Assignment 5 - Scenario 8: Online Assignment Submission and Plagiarism Check System
Aftab Nabi | 25P-0584 | BCS-3B | SDA

Main entity with full CRUD: **Assignment** (teacher side), with a **login page**, **file attachments** (teacher), **file submission** (student) and a **plagiarism checker** (teacher).

## Run
Double-click `run.bat` (needs Java), or from a terminal:

    mkdir out
    javac -d out src/model/*.java src/repository/*.java src/service/*.java src/ui/*.java src/Main.java
    java -cp out Main

Tests (no JUnit needed):

    javac -d out test/TestRunner.java -cp out
    java -cp out TestRunner

## Login accounts
| Role    | Username | Password   | What they can do |
|---------|----------|------------|------------------|
| Teacher | teacher  | teacher123 | Add, update, delete, publish assignments; attach a file; see every student submission (Submissions tab); run the plagiarism check |
| Student | student  | student123 | See published assignments; download the teacher's file; submit (or re-submit) a file; see their own submissions |

(The login screen itself does not show these accounts.)

## Tabs
After login the sidebar (and the icon rail on the far left) has only the tabs that belong to this scenario:

| Tab | Teacher | Student |
|---|---|---|
| **Assignments** | Create / edit / delete / publish; each card shows how many submissions it has received | Published assignments, details, download the teacher's file, submit or re-submit |
| **Plagiarism Check** | Pick an assignment, press **Run check**: every pair of students ranked by similarity (see below) | *(not available)* |
| **Submissions** (students: **My Submissions**) | Every file handed in, newest first. Filter by assignment, search by student / file, **Open file** or **Save copy of file** (double-click a row also opens it). LATE ones are marked in red | Only their own submissions |

## Project structure (read the files in this order)
| Folder / file | What it does |
|---|---|
| `model/` | Plain data classes: `Assignment`, `Submission`, `User`, `Role`, `LatePolicy`, `PlagiarismMatch`, `PlagiarismReport` |
| `repository/` | Saving and loading. `AssignmentRepository` is the interface; `FileAssignmentRepository` saves the assignment list; `FileSubmissionRepository` saves the submission list; `FileStore` copies uploaded files into the `data/` folder; `InMemoryAssignmentRepository` is used by tests |
| `service/` | Rules. `AssignmentValidator` checks input, `AssignmentService` does CRUD + attachments, `SubmissionService` handles student uploads and decides who may see which submissions, `PlagiarismService` runs the check (teachers only), `SimilarityCalculator` does the text maths, `TextExtractor` reads text out of files, `AuthService` checks logins |
| `ui/` | Screens: `LoginFrame` -> `AppWindow` / `ShellPanel` (header, sidebar, switches tabs) -> `AssignmentsPage` (list) + `AssignmentFormPanel` (teacher) or `AssignmentDetailPanel` (student), `SubmissionsPage` (the Submissions tab) and `PlagiarismPage` (the Plagiarism Check tab, teachers only). `SubmissionsDialog` = quick pop-up of one assignment's submissions |
| `Main.java` | Starts the program and connects everything together |

## Where the design ideas show up
| Design idea | Where |
|---|---|
| Information hiding (private fields + getters/setters) | `model/Assignment.java` |
| Layered architecture (UI / rules / storage / data kept apart) | packages `ui`, `service`, `repository`, `model` |
| SRP - one job per class | Validator checks input, Service runs CRUD, Repository stores, Frames show screens |
| DIP - depend on an interface | `AssignmentService` uses the `AssignmentRepository` interface |
| Swap storage without touching logic | `Main.java` is the only place that picks `FileAssignmentRepository` |
| Fake storage for testing | `InMemoryAssignmentRepository` used in `test/TestRunner.java` |
| Role-based access | `AssignmentsPage` shows the form to teachers and read-only details to students; `AssignmentService.getPublishedAssignments()` hides drafts; `SubmissionService.getVisibleSubmissions()` gives teachers all submissions and students only their own |
| Late policy | `model/LatePolicy.java` |

## CRUD
Create = Add button | Read = table + click a row | Update = Update button | Delete = Delete button (asks to confirm)

## Validation (`service/AssignmentValidator.java`)
- Deadline must be a real date in the format `yyyy-MM-dd HH:mm` (e.g. 2027-03-20 23:59). Impossible dates such as 45 February are rejected.
- Deadline must be in the future when creating
- Title 3-100 characters, description required (max 500), course name required
- Total marks must be a number greater than 0 and at most 100
- All problems are shown together in one list

## Plagiarism check (`service/PlagiarismService.java`, `SimilarityCalculator.java`)
How it works, in plain words:
1. Every student's file for the chosen assignment is read (one submission per student).
2. Each text is turned into lower-case words - capital letters, spacing and punctuation are ignored.
3. The words are cut into overlapping runs of 5 words. The score of a pair is the share of the **smaller** text's runs that also appear in the other text. So a copied paragraph inside an otherwise different document is still caught, and swapping a few words only lowers the score a little.
4. Every pair is shown, highest first: **High** = 70% or more, **Medium** = 40-69%, **Low** = below 40%. Select a pair and use **Open file A / B** to read both side by side.
5. Files that are byte-for-byte identical are always 100% ("identical file"), even if their text cannot be read.

What it can read: plain text files (`.txt`, `.java`, `.py`, `.md`, `.csv`, `.html` ...) and Word `.docx`. PDFs, images and other binary files have no text the checker can read - they are listed as "skipped" under the table, and only an exact copy of one is detected.

Limits (be honest about these in your report): it compares students **with each other**, not with the internet or with past years; it does not detect heavy paraphrasing or translation; a high score is a reason to look at the two files, not proof of copying (e.g. two students quoting the same question text).

## Where files are saved
Assignments and submissions are kept in separate folders, created automatically next to the program:

    data/
      assignments/
        assignments.txt              the list of assignments
        files/<assignmentId>/        files the teacher attached
      submissions/
        submissions.txt              the list of submissions
        files/<assignmentId>/<student>/   files students handed in

(If an older version left `assignments.txt` / `submissions.txt` next to the program, they are moved into these folders on the first start.)

## Files (attachments and submissions)
- Teacher: in the form, press **Choose file** (optional), then Add / Update. **Remove** takes the file off. **View submissions** shows who handed in what for that assignment. For all assignments at once use the **Submissions** tab, where you can open a file or save a copy.
- Student: open an assignment, press **Choose file**, then **Submit assignment** (**Re-submit** replaces the old file). **Download** gets the teacher's file.
- Rules: file must exist, not be empty and be at most 10 MB. After the deadline a submission is refused if the late policy is "Block", or accepted and flagged LATE if it is "Accept but flag". Students can only submit to published assignments.

## Added in this version
- **Download buttons**: the teacher can download the attached file from the assignment form; the student can download their own submitted file ("Download my file") as well as the teacher's file; the Submissions tab and pop-up now say **Download**.
- **Grading**: in the Submissions tab the teacher selects a row and presses **Grade** (marks, feedback, "Release to student"). Marks show in a new Marks column; a student only sees marks and feedback after they are released.
- **Allowed file types**: pdf, doc/docx, txt, rtf, odt, ppt/pptx, xls/xlsx, csv, zip, png, jpg, common source code (see `FileStore.ALLOWED_TYPES`). Others are refused.
- **Access control**: `SubmissionService.getFileFor` lets a student download only their own file; grading is teacher-only.
- **Deadline rush**: `submit` and `grade` are synchronized so simultaneous uploads cannot corrupt the list.
- Not done (out of scope for a desktop app): a separate server clock - the program uses this computer's clock.

## Database (SQL) and accounts
Accounts, assignments and submissions are now stored in one SQLite database file, `data/portal.db` (created automatically; tables: `users`, `assignments`, `submissions`). Uploaded files still go in `data/assignments/files/` and `data/submissions/files/`.

**One-time setup:** download `sqlite-jdbc-3.42.0.0.jar` (Maven Central: org/xerial/sqlite-jdbc/3.42.0.0), rename it to `sqlite-jdbc.jar` and put it in the `lib` folder next to `AssignmentPortal.jar`. Then run `run.bat`.

To compile yourself:

    javac -d out src/model/*.java src/repository/*.java src/service/*.java src/ui/*.java src/Main.java
    java -cp "out;lib/*" Main        (on Mac/Linux use : instead of ;)

**Create account:** press *Create account* on the login screen (full name, username, password, role). Students sign up freely; a teacher account needs the code in `AuthService.TEACHER_CODE` (default `SDA-TEACHER` - change it). Usernames are not case-sensitive and must be unique; passwords are stored as salted PBKDF2 hashes, never as plain text. The demo accounts (teacher / student) are created on the first start only.

New classes: `Database`, `SqlUserRepository`, `SqlAssignmentRepository`, `SqlSubmissionRepository`, `UserRepository`, `PasswordHasher`. The old text-file repositories are kept only because the tests use them.
