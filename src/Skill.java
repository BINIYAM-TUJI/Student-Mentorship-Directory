import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashSet;
import java.util.stream.Collectors;

/**
 * One skill on a profile: name, level 1-5, and the set of people who endorsed it. (Owner: Member 1)
 * The file form encodes the name with Base64, so skill names may now safely contain
 * # , : ; | (fixes the "unresolved" file-format limitation in the progress report).
 */
public class Skill {
    private String name;
    private int level;
    private HashSet<String> endorsers = new HashSet<>(); // a Set so nobody can endorse twice

    public Skill(String name, int level) {
        this.name = clean(name);
        this.level = Math.max(1, Math.min(5, level));   // clamped here so no method call escapes the constructor
    }

    /** Trims the text. (The old version also had to delete , : ; | because the V1 text file
     *  could not store them; the V2 Base64 format can, so only trimming remains.) */
    public static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    public String getName() { return name; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = Math.max(1, Math.min(5, level)); }
    public int getEndorsements() { return endorsers.size(); }
    public boolean endorse(String fromId) { return endorsers.add(fromId); }
    public boolean endorsedBy(String personId) { return endorsers.contains(personId); }

    /** File form: Base64(name):level:endorser-ids — safe because Base64 never contains , : ; or |. */
    public String toFileString() {
        return Base64.getEncoder().encodeToString(name.getBytes(StandardCharsets.UTF_8))
                + ":" + level + ":" + String.join(";", endorsers);
    }

    public static Skill fromFileString(String text, boolean decodeFields) {
        String[] p = text.split(":", -1);
        String nameField = decodeFields ? FileHandler.dec(p[0]) : p[0];
        Skill s = new Skill(nameField, Integer.parseInt(p[1]));
        if (p.length > 2 && !p[2].isEmpty()) {
            for (String e : p[2].split(";")) s.endorsers.add(e);
        }
        return s;
    }

    /** Convenience overload used by older call sites: fields are decoded. */
    public static Skill fromFileString(String text) {
        return fromFileString(text, true);
    }

    @Override
    public String toString() {
        return name + " (level " + level + "/5, " + getEndorsements() + " endorsements)";
    }
}
