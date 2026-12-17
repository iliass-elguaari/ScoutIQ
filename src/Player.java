import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class Player {
    private static final Set<String> VALID_POSITIONS = new HashSet<>(Arrays.asList(
            "GK", "LB", "CB", "RB", "CDM", "CM", "CAM", "LM", "RM", "LW", "RW", "ST"));

    private String name;
    private String primaryPosition;
    private String secondaryPosition;
    private int pace;
    private int shooting;
    private int passing;
    private int defending;
    private int stamina;
    private int goalkeeping;

    public Player(String name, String primaryPosition, String secondaryPosition,
                  int pace, int shooting, int passing,
                  int defending, int stamina, int goalkeeping) {
        this.name = name.trim();
        this.primaryPosition = normalizePosition(primaryPosition);
        this.secondaryPosition = normalizeSecondaryPosition(secondaryPosition);
        this.pace = clampRating(pace);
        this.shooting = clampRating(shooting);
        this.passing = clampRating(passing);
        this.defending = clampRating(defending);
        this.stamina = clampRating(stamina);
        this.goalkeeping = clampRating(goalkeeping);
    }

    private static int clampRating(int rating) {
        if (rating < 0) {
            return 0;
        }
        if (rating > 100) {
            return 100;
        }
        return rating;
    }

    private static String normalizePosition(String position) {
        if (position == null) {
            return "CM";
        }

        String normalized = position.trim().toUpperCase();
        if (!VALID_POSITIONS.contains(normalized)) {
            return "CM";
        }
        return normalized;
    }

    private static String normalizeSecondaryPosition(String position) {
        if (position == null || position.trim().equals("-") || position.trim().isEmpty()) {
            return "-";
        }

        String normalized = position.trim().toUpperCase();
        if (!VALID_POSITIONS.contains(normalized)) {
            return "-";
        }
        return normalized;
    }

    public static boolean isValidPosition(String position) {
        if (position == null) {
            return false;
        }
        return VALID_POSITIONS.contains(position.trim().toUpperCase());
    }

    public String getName() {
        return name;
    }

    public String getPrimaryPosition() {
        return primaryPosition;
    }

    public String getSecondaryPosition() {
        return secondaryPosition;
    }

    public int getPace() {
        return pace;
    }

    public int getShooting() {
        return shooting;
    }

    public int getPassing() {
        return passing;
    }

    public int getDefending() {
        return defending;
    }

    public int getStamina() {
        return stamina;
    }

    public int getGoalkeeping() {
        return goalkeeping;
    }

    /**
     * How much each rating counts for a role, in percent (they add up to 100).
     * Empty for an unknown role. The suitability score and the compare screen
     * both read from here, so the weights only live in one place.
     */
    public static LinkedHashMap<String, Integer> getRoleWeights(String position) {
        String role = position.toUpperCase();
        LinkedHashMap<String, Integer> w = new LinkedHashMap<>();

        if (role.equals("GK")) {
            w.put("goalkeeping", 75); w.put("passing", 10); w.put("stamina", 10); w.put("pace", 5);
        } else if (role.equals("CB")) {
            w.put("defending", 50); w.put("stamina", 20); w.put("pace", 15); w.put("passing", 15);
        } else if (role.equals("LB") || role.equals("RB")) {
            w.put("defending", 30); w.put("pace", 25); w.put("stamina", 25); w.put("passing", 20);
        } else if (role.equals("CDM")) {
            w.put("defending", 30); w.put("passing", 30); w.put("stamina", 25); w.put("pace", 10); w.put("shooting", 5);
        } else if (role.equals("CM")) {
            w.put("passing", 35); w.put("stamina", 25); w.put("defending", 15); w.put("pace", 15); w.put("shooting", 10);
        } else if (role.equals("CAM")) {
            w.put("passing", 35); w.put("shooting", 30); w.put("pace", 20); w.put("stamina", 15);
        } else if (role.equals("LM") || role.equals("RM") || role.equals("LW") || role.equals("RW")) {
            w.put("pace", 35); w.put("passing", 25); w.put("shooting", 25); w.put("stamina", 15);
        } else if (role.equals("ST")) {
            w.put("shooting", 45); w.put("pace", 25); w.put("stamina", 20); w.put("passing", 10);
        }
        return w;
    }

    /** One rating by name: pace, shooting, passing, defending, stamina or goalkeeping. */
    public int getRating(String attribute) {
        switch (attribute) {
            case "pace": return pace;
            case "shooting": return shooting;
            case "passing": return passing;
            case "defending": return defending;
            case "stamina": return stamina;
            case "goalkeeping": return goalkeeping;
            default: throw new IllegalArgumentException("Unknown rating: " + attribute);
        }
    }

    /**
     * The rating that does the most to separate two players for a role: the biggest
     * (difference x weight). Returns null when they're equal on every rating the role uses.
     */
    public static String biggestDifference(Player first, Player second, String position) {
        String best = null;
        int bestImpact = 0;
        for (Map.Entry<String, Integer> entry : getRoleWeights(position).entrySet()) {
            int impact = Math.abs(first.getRating(entry.getKey()) - second.getRating(entry.getKey())) * entry.getValue();
            if (impact > bestImpact) {
                bestImpact = impact;
                best = entry.getKey();
            }
        }
        return best;
    }

    /**
     * The rating that costs this player the most fit points for a role: the biggest
     * (100 - rating) x weight. It's the first thing to train, or to look for in a
     * replacement. Returns null for an unknown role or when every rating it uses is 100.
     */
    public String costliestRating(String position) {
        String worst = null;
        int worstCost = 0;
        for (Map.Entry<String, Integer> entry : getRoleWeights(position).entrySet()) {
            int cost = (100 - getRating(entry.getKey())) * entry.getValue();
            if (cost > worstCost) {
                worstCost = cost;
                worst = entry.getKey();
            }
        }
        return worst;
    }

    public int getSuitabilityScore(String position) {
        String role = position.toUpperCase();
        LinkedHashMap<String, Integer> weights = getRoleWeights(role);
        if (weights.isEmpty()) {
            return 0;
        }

        int weighted = 0;
        for (Map.Entry<String, Integer> entry : weights.entrySet()) {
            weighted += getRating(entry.getKey()) * entry.getValue();
        }
        int score = weighted / 100;

        if (primaryPosition.equals(role)) {
            score += 7;
        } else if (secondaryPosition.equals(role)) {
            score += 3;
        }

        if (score > 100) {
            score = 100;
        }

        return score;
    }

    public int getOverallRating() {
        if (primaryPosition.equals("GK")) {
            return getSuitabilityScore("GK");
        }
        return (pace + shooting + passing + defending + stamina) / 5;
    }

    public String toCsv() {
        return PlayerFileManager.escapeCsvField(name) + "," + primaryPosition + "," + secondaryPosition + ","
                + pace + "," + shooting + "," + passing + ","
                + defending + "," + stamina + "," + goalkeeping;
    }

    @Override
    public String toString() {
        return name
                + " | " + primaryPosition + "/" + secondaryPosition
                + " | PAC " + pace
                + " | SHO " + shooting
                + " | PAS " + passing
                + " | DEF " + defending
                + " | STA " + stamina
                + " | GK " + goalkeeping;
    }
}
