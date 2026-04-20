/**
 * Validation.java
 * Static utility class — all input validation for Section 2.3.
 *
 * Every method throws IllegalArgumentException with a clear, human-readable
 * message on failure. Callers wrap calls in try/catch and re-prompt the user
 * rather than letting the program crash on bad input.
 */
public class Validation {

    // ── Private constructor — never instantiated ──────────────────────────────
    private Validation() {}

    // ────────────────────────────────────────────────────────────────────────
    //  PUBLIC METHODS
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Ensures a string is not null, empty, or whitespace-only.
     *
     * @param value  raw string to check
     * @param label  field name shown in the error (e.g. "Student number")
     * @throws IllegalArgumentException if blank
     */
    public static void requireNonEmpty(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " cannot be empty.");
        }
    }

    /**
     * Parses and validates a numeric Event ID (must be a positive integer >= 1).
     *
     * @param input  raw scanner string
     * @return parsed event ID as int
     * @throws IllegalArgumentException if not a valid positive integer
     */
    public static int parseEventId(String input) {
        try {
            int id = Integer.parseInt(input.trim());
            if (id < 1) {
                throw new IllegalArgumentException(
                        "Event ID must be a positive integer (e.g. 101).");
            }
            return id;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Event ID must be a number — e.g. 101.");
        }
    }

    /**
     * Validates a student ID string — must be non-empty and start with
     * a letter (e.g. "S101", "STU2024"). Prevents purely numeric or
     * blank IDs being used as student identifiers.
     *
     * @param studentId  raw student number string
     * @throws IllegalArgumentException if invalid
     */
    public static void validateStudentId(String studentId) {
        requireNonEmpty(studentId, "Student number");
        if (!Character.isLetter(studentId.trim().charAt(0))) {
            throw new IllegalArgumentException(
                    "Student number must start with a letter (e.g. S101).");
        }
    }
}