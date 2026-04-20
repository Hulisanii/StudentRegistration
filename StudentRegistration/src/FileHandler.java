import java.io.*;
import java.util.ArrayList;

/**
 * FileHandler.java
 * Handles all file I/O for the Section 2.3 standalone project.
 *
 * Three separate files for clarity and separation of concerns:
 *
 *   data/events.dat
 *     Format: eventId|eventName|eventDate|eventTime|location|maxParticipants|cancelled
 *     Example: 101|Tech Talk|15/08/2025|09:00|Main Hall|30|false
 *
 *   data/registrations.dat
 *     Format: eventId|studentId
 *     Example: 101|S101
 *     (One line per registration. Order = registration order.)
 *
 *   data/waitlists.dat
 *     Format: eventId|studentId
 *     Example: 101|S104
 *     (One line per entry. Order preserved = FIFO waitlist order.)
 *
 * saveAll() is called after every state change — create, cancel, promote.
 * loadAll() is called once at startup to restore the previous session.
 */
public class FileHandler {

    // ── File paths ────────────────────────────────────────────────────────────
    static final String EVENTS_FILE        = "data/events.dat";
    static final String REGISTRATIONS_FILE = "data/registrations.dat";
    static final String WAITLISTS_FILE     = "data/waitlists.dat";

    // ── Private constructor — static utility class ────────────────────────────
    private FileHandler() {}

    // ────────────────────────────────────────────────────────────────────────
    //  SAVE
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Writes all three files atomically (one after another).
     * Each file is fully overwritten on every call — simple and correct
     * for a single-user console application.
     *
     * @param events  the current in-memory event list
     */
    public static void saveAll(ArrayList<Event> events) {
        ensureDataDirExists();
        saveEvents(events);
        saveRegistrations(events);
        saveWaitlists(events);
    }

    // ── events.dat ────────────────────────────────────────────────────────────
    private static void saveEvents(ArrayList<Event> events) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(EVENTS_FILE))) {
            for (Event e : events) {
                pw.println(
                    e.getEventId()         + "|" +
                    e.getEventName()       + "|" +
                    e.getEventDate()       + "|" +
                    e.getEventTime()       + "|" +
                    e.getLocation()        + "|" +
                    e.getMaxParticipants() + "|" +
                    e.isCancelled()
                );
            }
        } catch (IOException ex) {
            System.out.println("  [FileHandler] ERROR saving events: " + ex.getMessage());
        }
    }

    // ── registrations.dat ─────────────────────────────────────────────────────
    private static void saveRegistrations(ArrayList<Event> events) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(REGISTRATIONS_FILE))) {
            for (Event e : events) {
                for (String studentId : e.getRegisteredParticipants()) {
                    pw.println(e.getEventId() + "|" + studentId);
                }
            }
        } catch (IOException ex) {
            System.out.println("  [FileHandler] ERROR saving registrations: " + ex.getMessage());
        }
    }

    // ── waitlists.dat ─────────────────────────────────────────────────────────
    private static void saveWaitlists(ArrayList<Event> events) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(WAITLISTS_FILE))) {
            for (Event e : events) {
                // Queue iteration preserves FIFO order
                for (String studentId : e.getWaitlist()) {
                    pw.println(e.getEventId() + "|" + studentId);
                }
            }
        } catch (IOException ex) {
            System.out.println("  [FileHandler] ERROR saving waitlists: " + ex.getMessage());
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    //  LOAD
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Loads events from events.dat, then layers registrations and waitlists
     * on top of them. Returns an empty list on first run (no file yet).
     *
     * @return fully populated ArrayList<Event>
     */
    public static ArrayList<Event> loadAll() {
        ArrayList<Event> events = loadEvents();
        loadRegistrations(events);
        loadWaitlists(events);
        return events;
    }

    // ── Load events.dat ───────────────────────────────────────────────────────
    private static ArrayList<Event> loadEvents() {
        ArrayList<Event> events = new ArrayList<>();
        File f = new File(EVENTS_FILE);
        if (!f.exists()) return events;

        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] p = line.split("\\|", -1);
                if (p.length < 7) continue; // skip malformed lines

                int     id        = Integer.parseInt(p[0]);
                String  name      = p[1];
                String  date      = p[2];
                String  time      = p[3];
                String  location  = p[4];
                int     maxP      = Integer.parseInt(p[5]);
                boolean cancelled = Boolean.parseBoolean(p[6]);

                Event e = new Event(id, name, date, time, location, maxP);
                e.setCancelled(cancelled);
                events.add(e);
            }
        } catch (IOException | NumberFormatException ex) {
            System.out.println("  [FileHandler] ERROR loading events: " + ex.getMessage());
        }
        return events;
    }

    // ── Load registrations.dat ────────────────────────────────────────────────
    private static void loadRegistrations(ArrayList<Event> events) {
        File f = new File(REGISTRATIONS_FILE);
        if (!f.exists()) return;

        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] p = line.split("\\|", -1);
                if (p.length < 2) continue;

                int    eventId   = Integer.parseInt(p[0]);
                String studentId = p[1];
                Event  target    = findById(events, eventId);
                if (target != null) target.addRegistered(studentId);
            }
        } catch (IOException | NumberFormatException ex) {
            System.out.println("  [FileHandler] ERROR loading registrations: " + ex.getMessage());
        }
    }

    // ── Load waitlists.dat ────────────────────────────────────────────────────
    private static void loadWaitlists(ArrayList<Event> events) {
        File f = new File(WAITLISTS_FILE);
        if (!f.exists()) return;

        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] p = line.split("\\|", -1);
                if (p.length < 2) continue;

                int    eventId   = Integer.parseInt(p[0]);
                String studentId = p[1];
                Event  target    = findById(events, eventId);
                if (target != null) target.addToWaitlist(studentId);
            }
        } catch (IOException | NumberFormatException ex) {
            System.out.println("  [FileHandler] ERROR loading waitlists: " + ex.getMessage());
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static Event findById(ArrayList<Event> events, int id) {
        for (Event e : events) {
            if (e.getEventId() == id) return e;
        }
        return null;
    }

    private static void ensureDataDirExists() {
        File dir = new File("data");
        if (!dir.exists()) dir.mkdirs();
    }
}