/**
 * Badge tiers as an enum with its own fields and methods — a beyond-class construct:
 * the thresholds live with the tier instead of in a chain of if-statements. (Owner: Member 4)
 */
public enum Badge {
    GOLD("GOLD", 6, 4.5),
    SILVER("SILVER", 4, 4.0),
    BRONZE("BRONZE", 2, 3.0),
    NONE("none yet", 0, 0.0);

    private final String display;
    private final int minSessions;
    private final double minAverageRating;

    Badge(String display, int minSessions, double minAverageRating) {
        this.display = display;
        this.minSessions = minSessions;
        this.minAverageRating = minAverageRating;
    }

    public String getDisplay() { return display; }
    public int getMinSessions() { return minSessions; }
    public double getMinAverageRating() { return minAverageRating; }

    /** A mentor earns a tier with enough sessions AND a good enough average rating. */
    public boolean earnedBy(Mentor m) {
        return m.getCompletedSessions() >= minSessions && m.getAverageRating() >= minAverageRating;
    }

    /** Highest tier the mentor currently qualifies for (checked GOLD first, NONE last). */
    public static Badge forMentor(Mentor m) {
        for (Badge b : values()) {
            if (b.earnedBy(m)) return b;
        }
        return NONE;
    }

    /** What the mentor still needs for the next tier. */
    public String nextGoalText() {
        switch (this) {
            case GOLD:   return "Top badge reached!";
            case SILVER: return "Gold needs " + GOLD.minSessions + " sessions and " + GOLD.minAverageRating + " average.";
            case BRONZE: return "Silver needs " + SILVER.minSessions + " sessions and " + SILVER.minAverageRating + " average.";
            default:     return "Bronze needs " + BRONZE.minSessions + " sessions and " + BRONZE.minAverageRating + " average.";
        }
    }
}
