import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;

public class PlayerFileManager {

    private static final String HEADER =
            "name,primaryPosition,secondaryPosition,pace,shooting,passing,defending,stamina,goalkeeping";

    public boolean savePlayers(ArrayList<Player> players, String fileName) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(fileName))) {
            writer.println(HEADER);

            for (Player player : players) {
                writer.println(player.toCsv());
            }

            return true;
        } catch (IOException e) {
            System.out.println("Could not save players: " + e.getMessage());
            return false;
        }
    }

    /**
     * Wraps a value in double quotes when it contains a comma, a quote or a line break,
     * doubling any quotes inside it, so names like "Silva, Bernardo" survive a save.
     */
    public static String escapeCsvField(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /**
     * Splits one CSV line into fields, honouring double-quoted fields
     * (commas inside quotes stay in the field, and "" inside quotes is a literal quote).
     */
    public static String[] splitCsvLine(String line) {
        ArrayList<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (inQuotes) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else if (c == '"') {
                    inQuotes = false;
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }

        fields.add(current.toString());
        return fields.toArray(new String[0]);
    }

    /**
     * Returns what is wrong with one player row from a file, or null if it can be loaded as is.
     */
    static String findProblem(String name, String primaryPosition, String secondaryPosition,
                              String[] ratingNames, int[] ratings) {
        if (name.isEmpty()) {
            return "the name is empty";
        }
        if (!Player.isValidPosition(primaryPosition)) {
            return "unknown position \"" + primaryPosition + "\" (use GK, LB, CB, RB, CDM, CM, CAM, LM, RM, LW, RW or ST)";
        }
        boolean noSecondary = secondaryPosition.isEmpty() || secondaryPosition.equals("-");
        if (!noSecondary && !Player.isValidPosition(secondaryPosition)) {
            return "unknown secondary position \"" + secondaryPosition + "\" (use a position or -)";
        }
        for (int i = 0; i < ratings.length; i++) {
            if (ratings[i] < 0 || ratings[i] > 100) {
                return ratingNames[i] + " must be between 0 and 100, not " + ratings[i];
            }
        }
        return null;
    }

    public ArrayList<Player> loadPlayers(String fileName) {
        ArrayList<Player> players = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new FileReader(fileName))) {
            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;

                if (lineNumber == 1 && line.toLowerCase().startsWith("name,")) {
                    continue;
                }

                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] parts = splitCsvLine(line);

                if (parts.length != 9) {
                    System.out.println("Skipped invalid CSV line " + lineNumber + ".");
                    continue;
                }

                try {
                    String name = parts[0].trim();
                    String primaryPosition = parts[1].trim();
                    String secondaryPosition = parts[2].trim();
                    int pace = Integer.parseInt(parts[3].trim());
                    int shooting = Integer.parseInt(parts[4].trim());
                    int passing = Integer.parseInt(parts[5].trim());
                    int defending = Integer.parseInt(parts[6].trim());
                    int stamina = Integer.parseInt(parts[7].trim());
                    int goalkeeping = Integer.parseInt(parts[8].trim());

                    // The Player constructor quietly fixes bad values (an unknown position becomes CM,
                    // 150 becomes 100). That's fine for typed input, but in a file it usually means a
                    // typo, and a striker silently turning into a midfielder is worse than a clear skip.
                    String problem = findProblem(name, primaryPosition, secondaryPosition,
                            new String[] {"pace", "shooting", "passing", "defending", "stamina", "goalkeeping"},
                            new int[] {pace, shooting, passing, defending, stamina, goalkeeping});
                    if (problem != null) {
                        System.out.println("Skipped line " + lineNumber + ": " + problem + ".");
                        continue;
                    }

                    players.add(new Player(name, primaryPosition, secondaryPosition,
                            pace, shooting, passing, defending, stamina, goalkeeping));
                } catch (NumberFormatException e) {
                    System.out.println("Skipped line " + lineNumber + " because a rating was invalid.");
                }
            }
        } catch (IOException e) {
            System.out.println("Could not load players: " + e.getMessage());
        }

        return players;
    }
}
