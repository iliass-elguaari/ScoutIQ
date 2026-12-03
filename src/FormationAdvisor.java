import java.util.ArrayList;
import java.util.LinkedHashMap;

/**
 * Answers "which formation suits this squad best?".
 *
 * For every supported formation it builds the optimal lineup and scores it by total fit.
 * Every formation has 11 spots, so total fit can be compared directly between them.
 * A formation the roster can fill completely always ranks above one it can't.
 */
public class FormationAdvisor {

    public static class Recommendation {
        private final Formation formation;
        private final LinkedHashMap<String, Player> lineup;
        private final int totalFit;
        private final int filledSpots;

        Recommendation(Formation formation, LinkedHashMap<String, Player> lineup) {
            this.formation = formation;
            this.lineup = lineup;
            this.totalFit = OptimalLineupGenerator.totalFit(lineup, formation);
            int filled = 0;
            for (Player player : lineup.values()) {
                if (player != null) {
                    filled++;
                }
            }
            this.filledSpots = filled;
        }

        public Formation getFormation() {
            return formation;
        }

        public LinkedHashMap<String, Player> getLineup() {
            return lineup;
        }

        public int getTotalFit() {
            return totalFit;
        }

        public int getFilledSpots() {
            return filledSpots;
        }

        /** Average fit per filled spot, 0 when the lineup is empty. */
        public int getAverageFit() {
            return filledSpots == 0 ? 0 : totalFit / filledSpots;
        }
    }

    private final OptimalLineupGenerator generator = new OptimalLineupGenerator();

    /** Every formation's best lineup, best formation first. Ties keep the menu order. */
    public ArrayList<Recommendation> rankFormations(ArrayList<Player> players) {
        ArrayList<Recommendation> results = new ArrayList<>();
        for (Formation formation : Formation.all()) {
            results.add(new Recommendation(formation, generator.generateLineup(players, formation)));
        }

        // insertion sort: only 3 formations, and it keeps ties in menu order (stable)
        for (int i = 1; i < results.size(); i++) {
            Recommendation current = results.get(i);
            int j = i - 1;
            while (j >= 0 && isBetter(current, results.get(j))) {
                results.set(j + 1, results.get(j));
                j--;
            }
            results.set(j + 1, current);
        }
        return results;
    }

    public Recommendation bestFormation(ArrayList<Player> players) {
        return rankFormations(players).get(0);
    }

    private static boolean isBetter(Recommendation a, Recommendation b) {
        if (a.getFilledSpots() != b.getFilledSpots()) {
            return a.getFilledSpots() > b.getFilledSpots();
        }
        return a.getTotalFit() > b.getTotalFit();
    }
}
