import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Builds the lineup with the highest possible total fit for a formation.
 *
 * The greedy LineupGenerator fills spots in order, so an early spot can take a player
 * that a later spot needed more. This class solves the assignment exactly with dynamic
 * programming over subsets of spots: best[i][mask] is the highest total fit using the
 * first i players to fill exactly the spots in mask. A formation has at most 11 spots,
 * so there are at most 2^11 = 2048 masks and the work is about players x 2048 x 11.
 */
public class OptimalLineupGenerator {
    private static final int UNREACHABLE = Integer.MIN_VALUE / 2;
    // Filling a spot is always worth more than any fit score, so the lineup
    // fills as many spots as the roster allows before it maximises total fit.
    private static final int FILLED_SPOT_BONUS = 1000;

    public LinkedHashMap<String, Player> generateLineup(ArrayList<Player> players, Formation formation) {
        ArrayList<String> spots = new ArrayList<>(formation.getSpots().keySet());
        int spotCount = spots.size();
        int playerCount = players.size();
        int fullMask = (1 << spotCount) - 1;

        int[][] fit = new int[playerCount][spotCount];
        for (int p = 0; p < playerCount; p++) {
            for (int s = 0; s < spotCount; s++) {
                String role = formation.getRoleForSpot(spots.get(s));
                fit[p][s] = FILLED_SPOT_BONUS + players.get(p).getSuitabilityScore(role);
            }
        }

        int[][] best = new int[playerCount + 1][fullMask + 1];
        for (int[] row : best) {
            Arrays.fill(row, UNREACHABLE);
        }
        best[0][0] = 0;

        for (int p = 0; p < playerCount; p++) {
            for (int mask = 0; mask <= fullMask; mask++) {
                int value = best[p][mask];
                for (int s = 0; s < spotCount; s++) {
                    int bit = 1 << s;
                    if ((mask & bit) != 0 && best[p][mask ^ bit] != UNREACHABLE) {
                        value = Math.max(value, best[p][mask ^ bit] + fit[p][s]);
                    }
                }
                best[p + 1][mask] = value;
            }
        }

        int bestMask = 0;
        for (int mask = 0; mask <= fullMask; mask++) {
            if (best[playerCount][mask] > best[playerCount][bestMask]) {
                bestMask = mask;
            }
        }

        Player[] chosen = new Player[spotCount];
        int mask = bestMask;
        for (int p = playerCount - 1; p >= 0; p--) {
            int value = best[p + 1][mask];
            if (value == best[p][mask]) {
                continue;
            }
            for (int s = 0; s < spotCount; s++) {
                int bit = 1 << s;
                if ((mask & bit) != 0 && best[p][mask ^ bit] != UNREACHABLE
                        && best[p][mask ^ bit] + fit[p][s] == value) {
                    chosen[s] = players.get(p);
                    mask ^= bit;
                    break;
                }
            }
        }

        LinkedHashMap<String, Player> lineup = new LinkedHashMap<>();
        for (int s = 0; s < spotCount; s++) {
            lineup.put(spots.get(s), chosen[s]);
        }
        return lineup;
    }

    /** Sum of each starter's fit for the role of the spot they fill. */
    public static int totalFit(LinkedHashMap<String, Player> lineup, Formation formation) {
        int total = 0;
        for (Map.Entry<String, Player> entry : lineup.entrySet()) {
            if (entry.getValue() != null) {
                total += entry.getValue().getSuitabilityScore(formation.getRoleForSpot(entry.getKey()));
            }
        }
        return total;
    }
}
