import java.util.ArrayList;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Abstract parent of Student, Mentor and Administrator. (Owner: Member 1)
 * Final version adds: regex-based email validation, an Optional-based lookup and
 * streams for the skill helpers (beyond-class constructs).
 */
public abstract class Person {
    /** Format check used at registration: needs name@domain.tld (java.util.regex.Pattern). */
    public static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private String id;
    private String name;
    private String email;
    private ArrayList<Skill> skills = new ArrayList<>();

    public Person(String id, String name, String email) {
        this.id = id.trim();
        this.name = name.trim();
        this.email = email.trim().toLowerCase();
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name.trim(); }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email.trim().toLowerCase(); }
    public ArrayList<Skill> getSkills() { return skills; }

    public Skill findSkill(String skillName) {
        return findSkillSafe(skillName).orElse(null);
    }

    /** Optional-returning variant: callers cannot forget the null check. */
    public Optional<Skill> findSkillSafe(String skillName) {
        return skills.stream()
                .filter(s -> s.getName().equalsIgnoreCase(skillName.trim()))
                .findFirst();
    }

    public int getSkillLevel(String skillName) {
        return findSkillSafe(skillName).map(Skill::getLevel).orElse(0);
    }

    public void addOrUpdateSkill(String skillName, int level) {
        findSkillSafe(skillName).ifPresentOrElse(
                s -> s.setLevel(level),
                () -> skills.add(new Skill(skillName, level)));
    }

    public int totalEndorsements() {
        return skills.stream().mapToInt(Skill::getEndorsements).sum();
    }

    public String skillsToFile() {
        return skills.stream().map(Skill::toFileString).collect(Collectors.joining(","));
    }

    public void skillsFromFile(String text) {
        skillsFromFile(text, true);
    }

    /** decodeFields=false reads legacy V1 files (raw, non-encoded skill names). */
    public void skillsFromFile(String text, boolean decodeFields) {
        skills.clear();
        if (text == null || text.isEmpty()) return;
        for (String part : text.split(",")) skills.add(Skill.fromFileString(part, decodeFields));
    }

    public String skillsToText() {
        if (skills.isEmpty()) return "(none yet)";
        return skills.stream().map(Skill::toString).collect(Collectors.joining(", "));
    }

    public abstract String getRole();      // polymorphism: each subclass answers differently
    public abstract String toFileLine();
    public abstract String describe();
}
