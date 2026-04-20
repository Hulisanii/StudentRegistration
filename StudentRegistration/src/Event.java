import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;

/**
 * Event.java
 * Models a single campus event for the Section 2.3 standalone project.
 *
 * Two distinct states maintained per spec:
 *   State 1 — Registered participant list : ArrayList<String>
 *             (ArrayList chosen for O(1) index access and easy contains/remove)
 *   State 2 — Waitlist                    : Queue<String> (LinkedList implementation)
 *             (Queue enforces FIFO — first student waitlisted is first promoted)
 *
 * All registration mutations go through the methods below so that
 * RegistrationManager never directly touches the internal collections.
 */
public class Event {

    // ── Spec-required fields ─────────────────────────────────────────────────
    private int     eventId;
    private String  eventName;
    private String  eventDate;       // dd/mm/yyyy
    private String  eventTime;       // HH:mm
    private String  location;
    private int     maxParticipants;
    private boolean cancelled;

    // ── Two distinct states ──────────────────────────────────────────────────
    private ArrayList<String> registeredParticipants; // State 1
    private Queue<String>     waitlist;               // State 2

    // ── Constructor ──────────────────────────────────────────────────────────
    public Event(int eventId, String eventName, String eventDate,
                 String eventTime, String location, int maxParticipants) {
        this.eventId             = eventId;
        this.eventName           = eventName;
        this.eventDate           = eventDate;
        this.eventTime           = eventTime;
        this.location            = location;
        this.maxParticipants     = maxParticipants;
        this.cancelled           = false;
        this.registeredParticipants = new ArrayList<>();
        this.waitlist               = new LinkedList<>();
    }

    // ── State query helpers ──────────────────────────────────────────────────

    /** True if registered list has not yet reached the maximum capacity. */
    public boolean hasSpace() {
        return registeredParticipants.size() < maxParticipants;
    }

    /** True if this student ID appears in either the registered list or waitlist. */
    public boolean isAlreadyInvolved(String studentId) {
        return registeredParticipants.contains(studentId)
                || waitlist.contains(studentId);
    }

    // ── State mutation helpers ───────────────────────────────────────────────

    /** Adds a student directly to the registered list (caller checks capacity first). */
    public void addRegistered(String studentId) {
        registeredParticipants.add(studentId);
    }

    /** Adds a student to the tail of the FIFO waitlist. */
    public void addToWaitlist(String studentId) {
        waitlist.add(studentId);
    }

    /** Removes a student from the registered list. Returns true if found. */
    public boolean removeRegistered(String studentId) {
        return registeredParticipants.remove(studentId);
    }

    /** Removes a student from the waitlist. Returns true if found. */
    public boolean removeFromWaitlist(String studentId) {
        return waitlist.remove(studentId);
    }

    /**
     * Polls (removes and returns) the head of the waitlist — the student
     * who has been waiting the longest. Returns null if waitlist is empty.
     * Called by the promotion thread in RegistrationManager.
     */
    public String promoteFromWaitlist() {
        return waitlist.poll();
    }

    // ── Display ──────────────────────────────────────────────────────────────

    /**
     * Compact one-line summary for event listing tables.
     * Shows registered count and waitlist count as required by spec.
     */
    public void printSummary() {
        String tag = cancelled ? " [CANCELLED]" : "";
        System.out.printf(
            "  │  %-5d │ %-26s │ %s %s │ %-16s │ %3d/%-3d │ WL:%-3d │%s%n",
            eventId,
            eventName,
            eventDate, eventTime,
            location,
            registeredParticipants.size(), maxParticipants,
            waitlist.size(),
            tag
        );
    }

    /**
     * Full detail view — prints all participants and all waitlisted students
     * in order. Used by "View My Status" and search results.
     */
    public void printDetails() {
        System.out.println("  ┌──────────────────────────────────────────────┐");
        System.out.printf ("  │  Event ID   : %-31d│%n", eventId);
        System.out.printf ("  │  Name       : %-31s│%n",
                eventName + (cancelled ? " [CANCELLED]" : ""));
        System.out.printf ("  │  Date       : %-31s│%n", eventDate);
        System.out.printf ("  │  Time       : %-31s│%n", eventTime);
        System.out.printf ("  │  Location   : %-31s│%n", location);
        System.out.printf ("  │  Capacity   : %d / %-28d│%n",
                registeredParticipants.size(), maxParticipants);
        System.out.println("  ├──────────────────────────────────────────────┤");

        // Registered list
        System.out.printf ("  │  REGISTERED (%d)%-30s│%n",
                registeredParticipants.size(), ":");
        if (registeredParticipants.isEmpty()) {
            System.out.println("  │    (none)                                    │");
        } else {
            for (String s : registeredParticipants) {
                System.out.printf("  │    • %-40s│%n", s);
            }
        }

        System.out.println("  ├──────────────────────────────────────────────┤");

        // Waitlist (numbered — position matters)
        System.out.printf ("  │  WAITLIST   (%d)%-30s│%n",
                waitlist.size(), ":");
        if (waitlist.isEmpty()) {
            System.out.println("  │    (none)                                    │");
        } else {
            int pos = 1;
            for (String s : waitlist) {
                System.out.printf("  │    %d. %-41s│%n", pos++, s);
            }
        }
        System.out.println("  └──────────────────────────────────────────────┘");
    }

    // ── Getters ──────────────────────────────────────────────────────────────
    public int               getEventId()                { return eventId;             }
    public String            getEventName()              { return eventName;           }
    public String            getEventDate()              { return eventDate;           }
    public String            getEventTime()              { return eventTime;           }
    public String            getLocation()               { return location;            }
    public int               getMaxParticipants()        { return maxParticipants;     }
    public boolean           isCancelled()               { return cancelled;           }
    public ArrayList<String> getRegisteredParticipants() { return registeredParticipants; }
    public Queue<String>     getWaitlist()               { return waitlist;            }

    // ── Setters ───────────────────────────────────────────────────────────────
    public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }
}