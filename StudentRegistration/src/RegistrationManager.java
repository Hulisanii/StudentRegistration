import java.util.ArrayList;
import java.util.Scanner;

/**
 * RegistrationManager.java
 * Implements every student-facing operation required by Section 2.3:
 *
 *   REGISTER    — Student registers for an event by Event ID.
 *                 Auto-registered if space available; auto-waitlisted if full.
 *
 *   CANCEL      — Student cancels their registration or waitlist entry.
 *                 If they were registered, a background Thread automatically
 *                 promotes the first waitlisted student.
 *
 *   VIEW STATUS — Shows every event the student is registered for or
 *                 waitlisted on, with their current status and position.
 *
 *   VIEW EVENTS — Lists all non-cancelled events with counts so the student
 *                 can see what is available before registering.
 *
 * ── The Promotion Thread (spec requirement) ──────────────────────────────────
 * When a registered student cancels, waitlist promotion MUST run in a
 * separate thread. This simulates a real system where background tasks
 * (emails, database updates, notifications) happen asynchronously while
 * the main UI stays responsive.
 *
 * Implementation:
 *   - A new Thread is created and started immediately after cancellation.
 *   - The thread sleeps 600ms to simulate background processing delay.
 *   - It then polls the first student off the Queue, moves them to the
 *     registered list, saves to file, and prints the required notification.
 *   - Thread is non-daemon so the JVM waits for the message to print
 *     even if the user exits immediately after cancelling.
 *
 * Required notification format (from spec):
 *   "Registration cancelled. Student [ID] has been promoted from the
 *    waitlist to the event."
 */
public class RegistrationManager {

    // ── Shared state ─────────────────────────────────────────────────────────
    private ArrayList<Event> events;
    private Scanner          scanner;

    // ── Constructor ──────────────────────────────────────────────────────────
    public RegistrationManager(ArrayList<Event> events, Scanner scanner) {
        this.events  = events;
        this.scanner = scanner;
    }

    // ────────────────────────────────────────────────────────────────────────
    //  VIEW AVAILABLE EVENTS
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Lists all non-cancelled events so the student can choose what to
     * register for. Shows registered count and waitlist count per event
     * so the student knows whether they will be registered or waitlisted.
     */
    public void viewAvailableEvents() {
        System.out.println("\n  ┌─────────────────────────────────────────────────────────────────────────────────┐");
        System.out.println("  │  AVAILABLE EVENTS                                                               │");
        System.out.println("  ├──────┬────────────────────────────┬────────────┬──────┬──────────────────┬─────┤");
        System.out.println("  │  ID  │ Name                       │ Date       │ Time │ Location         │ Reg │");
        System.out.println("  ├──────┼────────────────────────────┼────────────┼──────┼──────────────────┼─────┤");

        boolean found = false;
        for (Event e : events) {
            if (!e.isCancelled()) {
                String slots = e.hasSpace()
                        ? e.getRegisteredParticipants().size() + "/" + e.getMaxParticipants()
                        : "FULL (WL:" + e.getWaitlist().size() + ")";
                System.out.printf("  │ %-4d │ %-26s │ %-10s │ %-4s │ %-16s │ %-3s │%n",
                        e.getEventId(),
                        e.getEventName(),
                        e.getEventDate(),
                        e.getEventTime(),
                        e.getLocation(),
                        slots);
                found = true;
            }
        }

        if (!found) {
            System.out.println("  │  No events are currently available.                                           │");
        }
        System.out.println("  └──────┴────────────────────────────┴────────────┴──────┴──────────────────┴─────┘");
    }

    // ────────────────────────────────────────────────────────────────────────
    //  REGISTER FOR AN EVENT
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Registers a student for an event using the Event ID.
     *
     * Outcomes (automatic, no student choice involved):
     *   A) Space available  → student added to registered list immediately.
     *   B) Event is full    → student added to the FIFO waitlist automatically.
     *   C) Already involved → registration rejected with a clear message.
     *   D) Event cancelled  → registration rejected.
     *   E) Event not found  → error message, no crash.
     *
     * @param student  the currently logged-in student
     */
    public void registerForEvent(Student student) {
        System.out.println("\n┌─ Register for Event ────────────────────────┐");
        viewAvailableEvents();

        System.out.print("\n│  Enter Event ID to register for: ");
        Event event = getEventFromInput();
        if (event == null) return;

        // Guard: cancelled event
        if (event.isCancelled()) {
            System.out.println("│  ✗ '" + event.getEventName() + "' is cancelled. Cannot register.");
            System.out.println("└────────────────────────────────────────────┘");
            return;
        }

        // Guard: duplicate
        if (event.isAlreadyInvolved(student.getStudentId())) {
            System.out.println("│  ✗ You are already registered or waitlisted for");
            System.out.println("│    '" + event.getEventName() + "'.");
            System.out.println("└────────────────────────────────────────────┘");
            return;
        }

        // ── Outcome A: space available — register directly ────────────────────
        if (event.hasSpace()) {
            event.addRegistered(student.getStudentId());
            FileHandler.saveAll(events);
            System.out.println("│");
            System.out.println("│  ✓ Successfully REGISTERED for:");
            System.out.println("│    " + event.getEventName()
                    + " — " + event.getEventDate() + " at " + event.getEventTime());
            System.out.println("│    Location: " + event.getLocation());

        // ── Outcome B: event full — add to waitlist ───────────────────────────
        } else {
            event.addToWaitlist(student.getStudentId());
            FileHandler.saveAll(events);
            int position = event.getWaitlist().size();
            System.out.println("│");
            System.out.println("│  ⚠ Event is FULL. You have been added to the waitlist.");
            System.out.println("│    Event    : " + event.getEventName());
            System.out.println("│    Position : " + position + " in queue");
            System.out.println("│    You will be automatically promoted if a spot opens.");
        }

        System.out.println("└────────────────────────────────────────────┘");
    }

    // ────────────────────────────────────────────────────────────────────────
    //  CANCEL REGISTRATION
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Cancels a student's registration or waitlist entry.
     *
     * Case 1 — Student is REGISTERED:
     *   Removes them from the registered list, then launches a background
     *   Thread to promote the first waitlisted student (spec requirement).
     *
     * Case 2 — Student is WAITLISTED:
     *   Removes them from the waitlist directly. No promotion needed
     *   because their slot was never confirmed.
     *
     * Case 3 — Student is not involved:
     *   Error message, no action taken.
     *
     * @param student  the currently logged-in student
     */
    public void cancelRegistration(Student student) {
        System.out.println("\n┌─ Cancel Registration ───────────────────────┐");

        // Show the student their current registrations first
        boolean hasAny = printCurrentRegistrations(student.getStudentId());
        if (!hasAny) {
            System.out.println("└────────────────────────────────────────────┘");
            return;
        }

        System.out.print("│\n│  Enter Event ID to cancel: ");
        Event event = getEventFromInput();
        if (event == null) return;

        // ── Case 1: student is registered ────────────────────────────────────
        if (event.getRegisteredParticipants().contains(student.getStudentId())) {
            event.removeRegistered(student.getStudentId());
            FileHandler.saveAll(events);
            System.out.println("│  ✓ Registration cancelled for '" + event.getEventName() + "'.");

            // Launch promotion thread if waitlist is non-empty
            if (!event.getWaitlist().isEmpty()) {
                System.out.println("│  ⟳ Processing waitlist promotion in background...");
                promoteWaitlistedStudentAsync(event);
            } else {
                System.out.println("│    (No students on the waitlist — no promotion needed.)");
            }

            System.out.println("└────────────────────────────────────────────┘");
            return;
        }

        // ── Case 2: student is waitlisted ─────────────────────────────────────
        if (event.getWaitlist().contains(student.getStudentId())) {
            event.removeFromWaitlist(student.getStudentId());
            FileHandler.saveAll(events);
            System.out.println("│  ✓ Removed from waitlist for '" + event.getEventName() + "'.");
            System.out.println("└────────────────────────────────────────────┘");
            return;
        }

        // ── Case 3: not involved with this event ──────────────────────────────
        System.out.println("│  ✗ You are not registered or waitlisted for");
        System.out.println("│    '" + event.getEventName() + "'.");
        System.out.println("└────────────────────────────────────────────┘");
    }

    // ────────────────────────────────────────────────────────────────────────
    //  VIEW MY REGISTRATION STATUS
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Shows the student every event they are involved with and their
     * current status (REGISTERED or WAITLISTED with position).
     *
     * @param student  the currently logged-in student
     */
    public void viewMyStatus(Student student) {
        System.out.println("\n┌─ My Registration Status ────────────────────┐");
        System.out.println("│  Student: " + student + "");
        System.out.println("├─────────────────────────────────────────────┤");

        boolean found = false;
        for (Event e : events) {
            // ── REGISTERED ────────────────────────────────────────────────────
            if (e.getRegisteredParticipants().contains(student.getStudentId())) {
                System.out.println("│");
                System.out.printf ("│  [REGISTERED] %s (ID: %d)%n",
                        e.getEventName(), e.getEventId());
                System.out.printf ("│  Date: %s at %s | Location: %s%n",
                        e.getEventDate(), e.getEventTime(), e.getLocation());
                found = true;

            // ── WAITLISTED ────────────────────────────────────────────────────
            } else if (e.getWaitlist().contains(student.getStudentId())) {
                // Calculate exact position in the queue
                int pos = 1;
                for (String id : e.getWaitlist()) {
                    if (id.equals(student.getStudentId())) break;
                    pos++;
                }
                System.out.println("│");
                System.out.printf ("│  [WAITLISTED — Position %d] %s (ID: %d)%n",
                        pos, e.getEventName(), e.getEventId());
                System.out.printf ("│  Date: %s at %s | Location: %s%n",
                        e.getEventDate(), e.getEventTime(), e.getLocation());
                found = true;
            }
        }

        if (!found) {
            System.out.println("│  You have no current registrations or waitlist entries.");
        }

        System.out.println("│");
        System.out.println("└────────────────────────────────────────────┘");
    }

    // ────────────────────────────────────────────────────────────────────────
    //  WAITLIST PROMOTION — BACKGROUND THREAD
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Launches a new Thread to handle waitlist promotion asynchronously.
     *
     * Why a thread? The spec explicitly states:
     *   "This promotion must be handled in a separate thread to simulate
     *    background processing."
     *
     * In a real-world system, this thread would send an email, update a
     * database, push a notification — all without blocking the main UI.
     * Here it sleeps briefly to demonstrate the concept, then prints the
     * required confirmation message.
     *
     * Thread is set as NON-DAEMON so the JVM stays alive long enough for
     * the notification to always print, even if the user exits immediately
     * after cancelling.
     *
     * Required message format (from spec example):
     *   "Registration cancelled. Student S102 has been promoted from the
     *    waitlist to the event."
     *
     * @param event  the event whose waitlist head should be promoted
     */
    private void promoteWaitlistedStudentAsync(final Event event) {

        Thread promotionThread = new Thread(() -> {
            try {
                // Simulate background processing (e.g. sending email, DB update)
                Thread.sleep(600);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }

            // Poll the FIFO queue — removes and returns the longest-waiting student
            String promoted = event.promoteFromWaitlist();

            if (promoted != null) {
                // Move to registered list and persist immediately
                event.addRegistered(promoted);
                FileHandler.saveAll(events);

                // ── Required notification message (spec-exact format) ──────────
                System.out.println("\n  ╔══════════════════════════════════════════════════════╗");
                System.out.println("  ║  [SYSTEM NOTIFICATION]                               ║");
                System.out.printf ("  ║  Registration cancelled. Student %-18s║%n",
                        promoted + " has been");
                System.out.println("  ║  promoted from the waitlist to the event.            ║");
                System.out.printf ("  ║  Event: %-44s║%n", event.getEventName());
                System.out.println("  ╚══════════════════════════════════════════════════════╝");
            }
        });

        // Non-daemon: JVM will not exit until this thread finishes
        promotionThread.setDaemon(false);
        promotionThread.setName("WaitlistPromotion-Event-" + event.getEventId());
        promotionThread.start();
    }

    // ────────────────────────────────────────────────────────────────────────
    //  PRIVATE HELPERS
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Prints the student's current registrations and waitlist entries.
     * Returns true if any were found (so the caller knows whether to continue).
     */
    private boolean printCurrentRegistrations(String studentId) {
        boolean found = false;
        for (Event e : events) {
            if (e.getRegisteredParticipants().contains(studentId)) {
                System.out.println("│  [REGISTERED]  " + e.getEventName()
                        + " (ID: " + e.getEventId() + ")");
                found = true;
            } else if (e.getWaitlist().contains(studentId)) {
                System.out.println("│  [WAITLISTED]  " + e.getEventName()
                        + " (ID: " + e.getEventId() + ")");
                found = true;
            }
        }
        if (!found) {
            System.out.println("│  You have no current registrations or waitlist entries.");
        }
        return found;
    }

    /**
     * Reads an Event ID from the scanner, looks it up, and returns the Event.
     * Returns null and prints an error if input is invalid or event not found.
     */
    private Event getEventFromInput() {
        try {
            int id = Validation.parseEventId(scanner.nextLine());
            for (Event e : events) {
                if (e.getEventId() == id) return e;
            }
            System.out.println("│  ✗ No event found with ID " + id + ".");
            System.out.println("└────────────────────────────────────────────┘");
            return null;
        } catch (IllegalArgumentException e) {
            System.out.println("│  ✗ " + e.getMessage());
            System.out.println("└────────────────────────────────────────────┘");
            return null;
        }
    }
}