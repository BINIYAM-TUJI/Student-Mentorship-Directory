import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Lab-staff account: the third user type from the proposal. (Owner: Member 5)
 * Progress-report item "Administrator login": admins register like everyone else and
 * are stored in the same directory, but only they may open the reports area.
 * Beyond-class construct: passwords are never saved as plain text — only their SHA-256
 * hash (java.security.MessageDigest). A production system would additionally use a
 * per-user salt and a slow hash such as bcrypt/argon2; this is the standard-library
 * version so the project stays dependency-free.
 */
public class Administrator extends Person {
    private final String passwordHash;

    /** Normal registration: takes the plain password and stores only its hash. */
    public Administrator(String id, String name, String email, String password) {
        super(id, name, email);
        this.passwordHash = hash(password);
    }

    /** Loader factory: takes the already-hashed value read from the data file. */
    public static Administrator fromFile(String id, String name, String email, String passwordHash) {
        return new Administrator(id, name, email, passwordHash, true);
    }

    /** Marks "the second argument is already a hash, do not hash it again". */
    private Administrator(String id, String name, String email, String passwordOrHash, boolean fromFile) {
        super(id, name, email);
        this.passwordHash = passwordOrHash;
    }

    public static String hash(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            StringBuilder hex = new StringBuilder();
            for (byte b : md.digest(password.getBytes(StandardCharsets.UTF_8))) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available in this JVM", e);
        }
    }

    /** Constant-time comparison (MessageDigest.isEqual), so response timing leaks nothing. */
    public boolean checkPassword(String password) {
        byte[] candidate = hexToBytes(hash(password));
        byte[] stored = hexToBytes(passwordHash);
        return MessageDigest.isEqual(candidate, stored);
    }

    private static byte[] hexToBytes(String hex) {
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    public String getPasswordHash() { return passwordHash; }

    @Override public String getRole() { return "Administrator"; }

    @Override
    public String toFileLine() {
        return "A|" + getId() + "|" + FileHandler.enc(getName()) + "|" + getEmail() + "|" + passwordHash;
    }

    @Override
    public String describe() {
        return "[Administrator] " + getId() + " - " + getName() + " (" + getEmail() + ")\n"
                + "   Role: manages records and opens the admin reports area";
    }
}
