import java.util.ArrayList;
import java.util.Scanner;

/**
 * Main.java
 * Entry point for the Section 2.3 — Student Registration, Waitlists,
 * and Automation standalone project.
 *
 * Startup sequence:
 *   1. Print banner
 *   2. Load saved events, registrations, and waitlists from file
 *   3. If no events exist yet, seed 3 sample events so the student
 *      has something to register for (this section is student-only;
 *      there is no staff interface to create events here)
 *   4. Prompt for student ID and name
 *   5. Run the student menu loop until the student exits
 *
 * Menu options map directly to Section 2.3 requirements:
 *   1. View Available Events
 *   2. Register for an Event
 *   3. Cancel My Registration
 *   4. View My Registration Status
 *   0. Exit
 */
public class Main {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        // ── Banner ─────────────────────────────────────────────────────────
        printBanner();

        // ── Load persisted data ─────────────────────────────────────────────
        System.out.println("  Loading saved data...");
        ArrayList<Event> events = FileHandler.loadAll();
        System.out.println("  " + events.size() + " event(s) loaded.");

        // ── Seed sample events on first run (no staff interface in this section)
        if (events.isEmpty()) {
            seedSampleEvents(events);
            FileHandler.saveAll(events);
            System.out.println("  Sample events created for demonstration.");
        }

        System.out.println();

        // ── Student login ───────────────────────────────────────────────────
        Student student = promptStudentLogin(scanner);
        System.out.println("\n  Welcome, " + student + "!\n");

        // ── Registration manager ────────────────────────────────────────────
        RegistrationManager regManager = new RegistrationManager(events, scanner);

        // ── Menu loop ────────────────────────────────────────────────────────
        boolean running = true;
        while (running) {
            displayMenu(student);
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    regManager.viewAvailableEvents();
                    break;
                case "2":
                    regManager.registerForEvent(student);
                    break;
                case "3":
                    regManager.cancelRegistration(student);
                    break;
                case "4":
                    regManager.viewMyStatus(student);
                    break;
                case "0":
                    running = false;
                    System.out.println("\n  Goodbye, " + student.getName() + ". Your data has been saved.");
                    break;
                default:
                    System.out.println("  ✗ Invalid option. Please enter 1, 2, 3, 4, or 0.");
            }

            if (running) System.out.println();
        }

        scanner.close();
    }

    // ────────────────────────────────────────────────────────────────────────
    //  MENU
    // ────────────────────────────────────────────────────────────────────────

    private static void displayMenu(Student student) {
        System.out.println("╔════════════════════════════════════════════╗");
        System.out.printf ("║  STUDENT MENU  %-29s║%n",
                "(" + student.getStudentId() + ")");
        System.out.println("╠════════════════════════════════════════════╣");
        System.out.println("║  1.  View Available Events                 ║");
        System.out.println("║  2.  Register for an Event                 ║");
        System.out.println("║  3.  Cancel My Registration                ║");
        System.out.println("║  4.  View My Registration Status           ║");
        System.out.println("╠════════════════════════════════════════════╣");
        System.out.println("║  0.  Exit                                  ║");
        System.out.println("╚════════════════════════════════════════════╝");
        System.out.print  ("  Enter choice: ");
    }

    // ────────────────────────────────────────────────────────────────────────
    //  STUDENT LOGIN
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Prompts for a student number and name.
     * Validates the student number (must be non-empty and start with a letter).
     * Re-prompts on invalid input.
     */
    private static Student promptStudentLogin(Scanner scanner) {
        String studentId;
        while (true) {
            System.out.print("  Enter your Student Number (e.g. S101): ");
            studentId = scanner.nextLine().trim();
            try {
                Validation.validateStudentId(studentId);
                break;
            } catch (IllegalArgumentException e) {
                System.out.println("  ✗ " + e.getMessage());
            }
        }

        String name;
        while (true) {
            System.out.print("  Enter your Name               : ");
            name = scanner.nextLine().trim();
            try {
                Validation.requireNonEmpty(name, "Name");
                break;
            } catch (IllegalArgumentException e) {
                System.out.println("  ✗ " + e.getMessage());
            }
        }

        return new Student(studentId, name);
    }

    // ────────────────────────────────────────────────────────────────────────
    //  SAMPLE EVENT SEEDING
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Creates 3 sample events on first run so students have events to
     * register for. Two events have small capacities (2 and 1) specifically
     * to demonstrate the waitlist and thread promotion functionality.
     *
     * Note: in the full Q1 system, staff create events through the staff
     * interface. In this standalone 2.3 project, seeding replaces that.
     */
    private static void seedSampleEvents(ArrayList<Event> events) {
        // Event 1: capacity 2 — will fill up quickly, good for testing waitlist
        events.add(new Event(101, "Tech Talk",
                "15/08/2025", "09:00", "Main Hall", 2));

        // Event 2: capacity 1 — fills after one registration
        events.add(new Event(102, "Career Fair",
                "20/09/2025", "10:00", "Auditorium", 1));

        // Event 3: large capacity — always available
        events.add(new Event(103, "Art Exhibition",
                "03/10/2025", "14:00", "Gallery B", 50));
    }

    // ────────────────────────────────────────────────────────────────────────
    //  BANNER
    // ────────────────────────────────────────────────────────────────────────

    private static void printBanner() {
        System.out.println("╔══════════════════════════════════════════════════════╗");
        System.out.println("║   CAMPUS EVENT MANAGEMENT SYSTEM                     ║");
        System.out.println("║   Section 2.3 — Student Registration,                ║");
        System.out.println("║                 Waitlists & Automation               ║");
        System.out.println("║   Richfield Graduate Institute of Technology          ║");
        System.out.println("║   PROGRAMMING 731                                    ║");
        System.out.println("╚══════════════════════════════════════════════════════╝");
        System.out.println();
    }
}