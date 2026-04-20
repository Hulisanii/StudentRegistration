/**
 * Student.java
 * Represents a student user in the Section 2.3 system.
 *
 * The student's ID (e.g. "S101") is the key used across:
 *   - registrations.dat  (who is registered for which event)
 *   - waitlists.dat      (who is waitlisted for which event)
 *   - Promotion messages ("Student S102 has been promoted...")
 *
 * Kept intentionally minimal — Section 2.3 does not require authentication
 * or profile management, only identification for registration tracking.
 */
public class Student {

    // ── Fields ───────────────────────────────────────────────────────────────
    private String studentId;   // unique identifier, e.g. "S101"
    private String name;        // display name, e.g. "Alex Mokoena"

    // ── Constructor ──────────────────────────────────────────────────────────
    public Student(String studentId, String name) {
        this.studentId = studentId;
        this.name      = name;
    }

    // ── Getters ──────────────────────────────────────────────────────────────
    public String getStudentId() { return studentId; }
    public String getName()      { return name;      }

    // ── toString ─────────────────────────────────────────────────────────────
    @Override
    public String toString() {
        return name + " (" + studentId + ")";
    }
}