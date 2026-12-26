import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Holds all the data: people, requests, sessions and the program's "today". (Owner: Member 1)
 * Final version: adds the progress-report item "email format check" (regex), stream
 * pipelines for the type filters, an Optional-returning lookup, and a clock fix —
 * the date now comes from the real system clock plus a test-only day offset, so
 * pending requests expire by themselves without the manual skip-ahead.
 */
public class DirectoryManager {
    private HashMap<String, Person> people = new LinkedHashMap<>(); // fast lookup by ID, keeps insertion order
    private ArrayList<MentorshipRequest> requests = new ArrayList<>();
    private ArrayList<Session> sessions = new ArrayList<>();

    /** Offset from the real system date in days; 0 = the true date (used for testing expiry). */
    private int dayOffset = 0;

    public LocalDate getToday() {
        return LocalDate.now().plusDays(dayOffset);
    }

    public void advanceDays(int n) { dayOffset += n; }
    public int getDayOffset() { return dayOffset; }
    public void setDayOffset(int offset) { dayOffset = offset; }

    public ArrayList<MentorshipRequest> getRequests() { return requests; }
    public ArrayList<Session> getSessions() { return sessions; }
    public Collection<Person> getAllPeople() { return people.values(); }

    /** Returns null on success, or the reason it failed. */
    public String addPerson(Person p) {
        if (p.getId().isEmpty() || p.getName().isEmpty()) return "ID and name cannot be empty.";
        if (!Person.isValidEmail(p.getEmail())) {
            return "Email \"" + p.getEmail() + "\" is not valid (it needs a name@domain.tld shape).";
        }
        if (people.containsKey(p.getId())) return "ID " + p.getId() + " is already used.";
        for (Person other : people.values()) {
            if (other.getEmail().equals(p.getEmail())) return "Email " + p.getEmail() + " is already registered.";
        }
        people.put(p.getId(), p);
        return null;
    }

    public Person find(String id) { return people.get(id.trim()); }

    /** Optional variant: callers can chain orElse/ifPresent instead of null checks. */
    public Optional<Person> findById(String id) { return Optional.ofNullable(find(id)); }

    public boolean deletePerson(String id) { return people.remove(id.trim()) != null; }

    public void replacePerson(Person p) { people.put(p.getId(), p); }

    public ArrayList<Mentor> getMentors() {
        return people.values().stream()
                .filter(p -> p instanceof Mentor)
                .map(p -> (Mentor) p)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public ArrayList<Student> getStudents() {
        return people.values().stream()
                .filter(p -> p instanceof Student)
                .map(p -> (Student) p)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public ArrayList<Administrator> getAdministrators() {
        return people.values().stream()
                .filter(p -> p instanceof Administrator)
                .map(p -> (Administrator) p)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /** Matches part of a skill name, e.g. "java" finds "Java OOP" and "Java Basics". */
    public ArrayList<Person> searchBySkill(String keyword) {
        String k = keyword.trim().toLowerCase();
        return people.values().stream()
                .filter(p -> p.getSkills().stream().anyMatch(s -> s.getName().toLowerCase().contains(k)))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public void clearAll() {
        people.clear();
        requests.clear();
        sessions.clear();
    }
}
