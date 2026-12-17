import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;

public class ScoutIQTests {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testPrimaryPositionBonus();
        testSuitabilityPositionBonusesAndCap();
        testLineupHasElevenUniquePlayers();
        testRankingOrder();
        testOverallFitRange();
        testCsvRoundTripKeepsCommasAndQuotes();
        testCsvLoadSkipsBadLines();
        testCsvLoadSkipsTyposInsteadOfGuessing();
        testCsvLoadKeepsLowercaseAndEdgeRatings();
        testOptimalLineupBeatsGreedyWhenOrderMatters();
        testOptimalLineupNeverWorseThanGreedy();
        testOptimalLineupMatchesBruteForce();
        testOptimalLineupWithShortRoster();
        testBenchSkipsStartersAndIsSortedByOverall();
        testTeamRatingsForEmptyLineupAreZero();
        testLineRatingsAverageOnlyTheirOwnRoles();
        testAdvisorPicks442ForATwoStrikerSquad();
        testAdvisorPicks4231ForADoublePivotSquad();
        testAdvisorRanksEveryFormationBestFirst();
        testAdvisorHandlesAShortSquad();
        testRoleWeightsAddUpTo100();
        testBiggestDifferenceUsesTheRoleWeights();
        testBiggestDifferenceIsNullWhenRatingsMatch();
        testWeakestSpotIsTheLowestFit();
        testEmptySpotIsTheWeakest();
        testWeakestSpotOfEmptyLineupIsNull();
        testCostliestRatingUsesTheRoleWeights();
        testCostliestRatingIsNullForAPerfectPlayer();

        System.out.println();
        System.out.println("Tests passed: " + passed);
        System.out.println("Tests failed: " + failed);

        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testPrimaryPositionBonus() {
        Player player = new Player("Test", "ST", "RW", 80, 90, 70, 40, 80, 5);
        int strikerScore = player.getSuitabilityScore("ST");
        check(strikerScore > 0 && strikerScore <= 100, "Primary-position suitability score stays in range");
    }

    private static void testSuitabilityPositionBonusesAndCap() {
        // Every outfield stat is 80, so each outfield role's base score is exactly 80.
        Player player = new Player("Even", "ST", "RW", 80, 80, 80, 80, 80, 5);
        check(player.getSuitabilityScore("ST") == 87, "Primary position adds a +7 bonus to the base score");
        check(player.getSuitabilityScore("RW") == 83, "Secondary position adds a +3 bonus to the base score");
        check(player.getSuitabilityScore("CAM") == 80, "Other positions get no bonus");
        check(player.getSuitabilityScore("st") == 87, "Suitability lookup ignores the case of the position");
        check(player.getSuitabilityScore("XYZ") == 0, "Unknown position scores 0");

        Player star = new Player("Star", "ST", "-", 99, 99, 99, 99, 99, 5);
        check(star.getSuitabilityScore("ST") == 100, "Suitability is capped at 100 after the position bonus");
    }

    private static void testLineupHasElevenUniquePlayers() {
        ArrayList<Player> players = makeRoster();
        LineupGenerator generator = new LineupGenerator();
        Formation formation = Formation.create433();
        LinkedHashMap<String, Player> lineup = generator.generateLineup(players, formation);

        Set<Player> unique = new HashSet<>(lineup.values());
        unique.remove(null);

        check(lineup.size() == 11, "Generated lineup contains 11 spots");
        check(unique.size() == 11, "Generated lineup does not reuse a player");
    }

    private static void testRankingOrder() {
        ArrayList<Player> players = makeRoster();
        LineupGenerator generator = new LineupGenerator();
        ArrayList<Player> ranked = generator.rankPlayersForPosition(players, "ST");

        boolean ordered = true;
        for (int i = 0; i < ranked.size() - 1; i++) {
            if (ranked.get(i).getSuitabilityScore("ST") < ranked.get(i + 1).getSuitabilityScore("ST")) {
                ordered = false;
            }
        }

        check(ordered, "Player ranking is sorted from highest to lowest fit");
    }

    private static void testOverallFitRange() {
        ArrayList<Player> players = makeRoster();
        Formation formation = Formation.create442();
        LineupGenerator generator = new LineupGenerator();
        TeamAnalyzer analyzer = new TeamAnalyzer();
        LinkedHashMap<String, Player> lineup = generator.generateLineup(players, formation);
        int fit = analyzer.calculateOverallFit(lineup, formation);

        check(fit >= 0 && fit <= 100, "Team overall fit stays in the 0-100 range");
    }

    private static void testCsvRoundTripKeepsCommasAndQuotes() {
        ArrayList<Player> original = new ArrayList<>();
        original.add(new Player("Silva, Bernardo", "CM", "RW", 78, 75, 90, 60, 92, 5));
        original.add(new Player("Kevin \"KDB\" De Bruyne", "CAM", "CM", 72, 86, 94, 62, 85, 5));

        try {
            File file = File.createTempFile("scoutiq-roundtrip", ".csv");
            file.deleteOnExit();
            PlayerFileManager manager = new PlayerFileManager();
            manager.savePlayers(original, file.getPath());
            ArrayList<Player> loaded = manager.loadPlayers(file.getPath());

            check(loaded.size() == 2, "CSV round trip keeps every player");
            check(loaded.size() == 2 && loaded.get(0).getName().equals("Silva, Bernardo"),
                    "CSV round trip keeps a comma inside a name");
            check(loaded.size() == 2 && loaded.get(1).getName().equals("Kevin \"KDB\" De Bruyne"),
                    "CSV round trip keeps quotes inside a name");
            check(loaded.size() == 2 && loaded.get(0).getPassing() == 90,
                    "CSV round trip keeps ratings after a quoted name");
        } catch (IOException e) {
            check(false, "CSV round trip could not create a temp file: " + e.getMessage());
        }
    }

    private static void testCsvLoadSkipsBadLines() {
        try {
            File file = File.createTempFile("scoutiq-bad", ".csv");
            file.deleteOnExit();
            try (FileWriter writer = new FileWriter(file)) {
                writer.write("name,primaryPosition,secondaryPosition,pace,shooting,passing,defending,stamina,goalkeeping\n");
                writer.write("Good,ST,-,80,85,70,30,80,5\n");
                writer.write("TooShort,ST,-,80\n");
                writer.write("BadRating,ST,-,fast,85,70,30,80,5\n");
                writer.write("\n");
            }

            ArrayList<Player> loaded = new PlayerFileManager().loadPlayers(file.getPath());
            check(loaded.size() == 1 && loaded.get(0).getName().equals("Good"),
                    "CSV load skips short lines, bad ratings and blank lines");
        } catch (IOException e) {
            check(false, "CSV bad-line test could not write a temp file: " + e.getMessage());
        }
    }

    private static ArrayList<Player> loadLines(String... rows) throws IOException {
        File file = File.createTempFile("scoutiq-rows", ".csv");
        file.deleteOnExit();
        try (FileWriter writer = new FileWriter(file)) {
            writer.write("name,primaryPosition,secondaryPosition,pace,shooting,passing,defending,stamina,goalkeeping\n");
            for (String row : rows) {
                writer.write(row + "\n");
            }
        }
        return new PlayerFileManager().loadPlayers(file.getPath());
    }

    private static void testCsvLoadSkipsTyposInsteadOfGuessing() {
        try {
            ArrayList<Player> loaded = loadLines(
                    "Good,ST,RW,80,85,70,30,80,5",
                    "Typo,STR,-,80,85,70,30,80,5",          // would have become a CM
                    "BadSecond,CB,XYZ,70,40,70,88,85,5",
                    "TooFast,RW,-,150,80,75,30,85,5",       // would have become 100
                    "Negative,CB,-,70,40,70,-3,85,5",
                    " ,CM,-,70,70,70,70,70,5");             // no name
            check(loaded.size() == 1 && loaded.get(0).getName().equals("Good"),
                    "CSV load skips unknown positions, out-of-range ratings and empty names instead of guessing");
        } catch (IOException e) {
            check(false, "CSV typo test could not write a temp file: " + e.getMessage());
        }
    }

    private static void testCsvLoadKeepsLowercaseAndEdgeRatings() {
        try {
            ArrayList<Player> loaded = loadLines(
                    "Lower,st,rw,100,0,70,30,80,0",
                    "NoSecond,GK,,45,20,66,32,78,91");
            check(loaded.size() == 2, "CSV load still accepts lowercase positions, 0 and 100, and an empty secondary");
            check(loaded.size() == 2 && loaded.get(0).getPrimaryPosition().equals("ST")
                    && loaded.get(0).getPace() == 100, "CSV load normalises a lowercase position and keeps 100");
        } catch (IOException e) {
            check(false, "CSV edge test could not write a temp file: " + e.getMessage());
        }
    }

    private static void testOptimalLineupBeatsGreedyWhenOrderMatters() {
        // A is the better centre-back but a far better striker. Greedy fills CB first,
        // takes A there, and is left with B up front. The optimal lineup swaps them.
        Player a = new Player("A", "ST", "-", 80, 95, 70, 85, 85, 5);
        Player b = new Player("B", "CDM", "-", 70, 30, 70, 84, 80, 5);
        ArrayList<Player> players = new ArrayList<>();
        players.add(a);
        players.add(b);

        LinkedHashMap<String, String> spots = new LinkedHashMap<>();
        spots.put("CB", "CB");
        spots.put("ST", "ST");
        Formation formation = new Formation("test", spots);

        LinkedHashMap<String, Player> greedy = new LineupGenerator().generateLineup(players, formation);
        LinkedHashMap<String, Player> optimal = new OptimalLineupGenerator().generateLineup(players, formation);

        check(greedy.get("CB") == a, "Greedy lineup puts the first-listed spot's best player there");
        check(optimal.get("ST") == a && optimal.get("CB") == b, "Optimal lineup moves A to striker");
        check(OptimalLineupGenerator.totalFit(optimal, formation) > OptimalLineupGenerator.totalFit(greedy, formation),
                "Optimal lineup has a higher total fit than greedy");
    }

    private static void testOptimalLineupNeverWorseThanGreedy() {
        ArrayList<Player> players = makeRoster();
        Formation[] formations = {Formation.create433(), Formation.create442(), Formation.create4231()};
        boolean neverWorse = true;
        boolean fullAndUnique = true;

        for (Formation formation : formations) {
            LinkedHashMap<String, Player> greedy = new LineupGenerator().generateLineup(players, formation);
            LinkedHashMap<String, Player> optimal = new OptimalLineupGenerator().generateLineup(players, formation);

            if (OptimalLineupGenerator.totalFit(optimal, formation) < OptimalLineupGenerator.totalFit(greedy, formation)) {
                neverWorse = false;
            }

            Set<Player> unique = new HashSet<>(optimal.values());
            if (unique.contains(null) || unique.size() != 11) {
                fullAndUnique = false;
            }
        }

        check(neverWorse, "Optimal lineup is never worse than greedy in any formation");
        check(fullAndUnique, "Optimal lineup fills all 11 spots without reusing a player");
    }

    private static void testOptimalLineupMatchesBruteForce() {
        ArrayList<Player> players = new ArrayList<>(makeRoster().subList(5, 12));
        LinkedHashMap<String, String> spots = new LinkedHashMap<>();
        spots.put("CM", "CM");
        spots.put("ST", "ST");
        spots.put("LW", "LW");
        spots.put("CDM", "CDM");
        Formation formation = new Formation("test", spots);

        int bruteForceBest = bestByBruteForce(players, formation, new ArrayList<>(spots.keySet()), 0, new HashSet<>());
        LinkedHashMap<String, Player> optimal = new OptimalLineupGenerator().generateLineup(players, formation);

        check(OptimalLineupGenerator.totalFit(optimal, formation) == bruteForceBest,
                "Optimal lineup matches a brute-force search over every assignment");
    }

    private static int bestByBruteForce(ArrayList<Player> players, Formation formation,
                                        ArrayList<String> spots, int index, Set<Player> used) {
        if (index == spots.size()) {
            return 0;
        }
        String role = formation.getRoleForSpot(spots.get(index));
        int best = Integer.MIN_VALUE;
        for (Player player : players) {
            if (used.add(player)) {
                int total = player.getSuitabilityScore(role) + bestByBruteForce(players, formation, spots, index + 1, used);
                best = Math.max(best, total);
                used.remove(player);
            }
        }
        return best;
    }

    private static void testOptimalLineupWithShortRoster() {
        ArrayList<Player> players = new ArrayList<>(makeRoster().subList(0, 3));
        LinkedHashMap<String, Player> lineup = new OptimalLineupGenerator().generateLineup(players, Formation.create433());

        Set<Player> unique = new HashSet<>(lineup.values());
        unique.remove(null);

        check(lineup.size() == 11 && unique.size() == 3,
                "Optimal lineup with only 3 players fills 3 spots and leaves the rest empty");
    }

    private static void testBenchSkipsStartersAndIsSortedByOverall() {
        ArrayList<Player> players = makeRoster();
        LineupGenerator generator = new LineupGenerator();
        LinkedHashMap<String, Player> lineup = generator.generateLineup(players, Formation.create433());
        ArrayList<Player> bench = generator.recommendBench(players, lineup, 5);

        boolean noStarters = true;
        for (Player player : bench) {
            if (lineup.containsValue(player)) {
                noStarters = false;
            }
        }

        boolean sorted = true;
        for (int i = 0; i < bench.size() - 1; i++) {
            if (bench.get(i).getOverallRating() < bench.get(i + 1).getOverallRating()) {
                sorted = false;
            }
        }

        check(bench.size() == 3, "Bench holds only the 3 players left after an 11-player lineup from 14");
        check(noStarters, "Bench never includes a starter");
        check(sorted, "Bench is sorted from highest to lowest overall rating");
    }

    private static void testTeamRatingsForEmptyLineupAreZero() {
        Formation formation = Formation.create433();
        LinkedHashMap<String, Player> lineup = new LineupGenerator().generateLineup(new ArrayList<>(), formation);
        TeamAnalyzer analyzer = new TeamAnalyzer();

        check(analyzer.calculateOverallFit(lineup, formation) == 0
                        && analyzer.calculateAttack(lineup, formation) == 0
                        && analyzer.calculateGoalkeeping(lineup, formation) == 0,
                "Team ratings are 0 for an empty roster instead of crashing");
    }

    private static void testLineRatingsAverageOnlyTheirOwnRoles() {
        // 4-2-3-1 has both CDM spots, so it checks that CDM counts as midfield.
        Formation formation = Formation.create4231();
        LinkedHashMap<String, Player> lineup = new LinkedHashMap<>();
        lineup.put("GK", new Player("Keeper", "GK", "-", 50, 10, 60, 30, 70, 90));
        lineup.put("LB", new Player("Left Back", "LB", "-", 85, 40, 70, 80, 82, 5));
        lineup.put("CB1", new Player("Centre Back 1", "CB", "-", 60, 30, 55, 88, 86, 5));
        lineup.put("CB2", new Player("Centre Back 2", "CB", "-", 58, 35, 60, 84, 90, 5));
        lineup.put("RB", new Player("Right Back", "RB", "-", 82, 45, 72, 78, 80, 5));
        lineup.put("CDM1", new Player("Holder 1", "CDM", "-", 65, 50, 80, 82, 84, 5));
        lineup.put("CDM2", new Player("Holder 2", "CDM", "-", 70, 55, 85, 75, 78, 5));
        lineup.put("LW", new Player("Left Wing", "LW", "-", 92, 80, 82, 35, 65, 5));
        lineup.put("CAM", new Player("Playmaker", "CAM", "-", 78, 84, 92, 45, 70, 5));
        lineup.put("RW", new Player("Right Wing", "RW", "-", 90, 83, 80, 38, 68, 5));
        lineup.put("ST", new Player("Striker", "ST", "-", 86, 93, 74, 30, 85, 5));
        TeamAnalyzer analyzer = new TeamAnalyzer();

        int defense = (score(lineup, "LB", "LB") + score(lineup, "CB1", "CB")
                + score(lineup, "CB2", "CB") + score(lineup, "RB", "RB")) / 4;
        int midfield = (score(lineup, "CDM1", "CDM") + score(lineup, "CDM2", "CDM")
                + score(lineup, "CAM", "CAM")) / 3;
        int attack = (score(lineup, "LW", "LW") + score(lineup, "RW", "RW")
                + score(lineup, "ST", "ST")) / 3;

        check(analyzer.calculateDefense(lineup, formation) == defense,
                "Defense averages only the full backs and centre backs, not the keeper");
        check(analyzer.calculateMidfield(lineup, formation) == midfield,
                "Midfield averages the CDM and CAM spots");
        check(analyzer.calculateAttack(lineup, formation) == attack,
                "Attack averages only the wingers and the striker");
        check(analyzer.calculateGoalkeeping(lineup, formation) == score(lineup, "GK", "GK"),
                "Goalkeeping is the keeper's own GK score");

        lineup.put("CB2", null);
        int defenseWithGap = (score(lineup, "LB", "LB") + score(lineup, "CB1", "CB")
                + score(lineup, "RB", "RB")) / 3;
        check(analyzer.calculateDefense(lineup, formation) == defenseWithGap,
                "An empty spot is left out of its line's average instead of counting as 0");
    }

    private static int score(LinkedHashMap<String, Player> lineup, String spot, String role) {
        return lineup.get(spot).getSuitabilityScore(role);
    }

    private static void testAdvisorPicks442ForATwoStrikerSquad() {
        ArrayList<Player> squad = new ArrayList<>();
        squad.add(new Player("Keeper", "GK", "-", 50, 10, 60, 30, 70, 90));
        squad.add(new Player("Left Back", "LB", "-", 80, 40, 70, 80, 85, 5));
        squad.add(new Player("Centre Back 1", "CB", "-", 65, 30, 65, 90, 85, 5));
        squad.add(new Player("Centre Back 2", "CB", "-", 65, 30, 65, 88, 85, 5));
        squad.add(new Player("Right Back", "RB", "-", 80, 40, 70, 80, 85, 5));
        squad.add(new Player("Left Mid", "LM", "-", 85, 60, 80, 50, 90, 5));
        squad.add(new Player("Central Mid 1", "CM", "-", 70, 55, 88, 70, 90, 5));
        squad.add(new Player("Central Mid 2", "CM", "-", 70, 55, 86, 72, 90, 5));
        squad.add(new Player("Right Mid", "RM", "-", 85, 60, 80, 50, 90, 5));
        squad.add(new Player("Striker 1", "ST", "-", 80, 92, 40, 20, 80, 5));
        squad.add(new Player("Striker 2", "ST", "-", 82, 90, 40, 20, 80, 5));

        FormationAdvisor.Recommendation best = new FormationAdvisor().bestFormation(squad);
        check(best.getFormation().getName().equals("4-4-2"), "Advisor picks 4-4-2 for a squad with two strikers and wide midfielders");
    }

    private static void testAdvisorPicks4231ForADoublePivotSquad() {
        ArrayList<Player> squad = new ArrayList<>();
        squad.add(new Player("Keeper", "GK", "-", 50, 10, 60, 30, 70, 90));
        squad.add(new Player("Left Back", "LB", "-", 80, 40, 70, 80, 85, 5));
        squad.add(new Player("Centre Back 1", "CB", "-", 65, 30, 65, 90, 85, 5));
        squad.add(new Player("Centre Back 2", "CB", "-", 65, 30, 65, 88, 85, 5));
        squad.add(new Player("Right Back", "RB", "-", 80, 40, 70, 80, 85, 5));
        squad.add(new Player("Holding Mid 1", "CDM", "-", 60, 40, 85, 92, 92, 5));
        squad.add(new Player("Holding Mid 2", "CDM", "-", 60, 40, 84, 90, 92, 5));
        squad.add(new Player("Playmaker", "CAM", "-", 80, 85, 92, 30, 80, 5));
        squad.add(new Player("Left Winger", "LW", "-", 92, 80, 78, 30, 82, 5));
        squad.add(new Player("Right Winger", "RW", "-", 92, 80, 78, 30, 82, 5));
        squad.add(new Player("Striker", "ST", "-", 85, 93, 60, 20, 82, 5));

        FormationAdvisor.Recommendation best = new FormationAdvisor().bestFormation(squad);
        check(best.getFormation().getName().equals("4-2-3-1"), "Advisor picks 4-2-3-1 for a squad built around two holding midfielders");
    }

    private static void testAdvisorRanksEveryFormationBestFirst() {
        ArrayList<Player> players = makeRoster();
        ArrayList<FormationAdvisor.Recommendation> ranked = new FormationAdvisor().rankFormations(players);

        boolean sorted = true;
        boolean matchesOptimal = true;
        OptimalLineupGenerator optimal = new OptimalLineupGenerator();
        for (int i = 0; i < ranked.size(); i++) {
            FormationAdvisor.Recommendation r = ranked.get(i);
            if (i > 0 && r.getTotalFit() > ranked.get(i - 1).getTotalFit()) {
                sorted = false;
            }
            int expected = OptimalLineupGenerator.totalFit(optimal.generateLineup(players, r.getFormation()), r.getFormation());
            if (r.getTotalFit() != expected) {
                matchesOptimal = false;
            }
        }

        check(ranked.size() == Formation.all().size(), "Advisor scores every supported formation");
        check(sorted, "Advisor lists formations from highest to lowest total fit");
        check(matchesOptimal, "Advisor's total fit matches the optimal lineup for each formation");
    }

    private static void testAdvisorHandlesAShortSquad() {
        ArrayList<Player> squad = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            squad.add(new Player("Player " + i, "CM", "-", 70, 70, 70, 70, 70, 70));
        }
        FormationAdvisor.Recommendation best = new FormationAdvisor().bestFormation(squad);
        check(best.getFilledSpots() == 5 && best.getAverageFit() == best.getTotalFit() / 5,
                "Advisor handles a 5-player squad and averages over the filled spots only");
    }

    private static ArrayList<Player> makeRoster() {
        ArrayList<Player> roster = new ArrayList<>();
        roster.add(new Player("P1", "GK", "-", 40, 20, 60, 30, 75, 90));
        roster.add(new Player("P2", "LB", "LM", 85, 55, 75, 80, 88, 5));
        roster.add(new Player("P3", "CB", "CDM", 70, 40, 72, 90, 85, 5));
        roster.add(new Player("P4", "CB", "-", 68, 38, 70, 88, 86, 5));
        roster.add(new Player("P5", "RB", "RM", 86, 52, 75, 78, 89, 5));
        roster.add(new Player("P6", "CM", "CDM", 78, 70, 88, 70, 90, 5));
        roster.add(new Player("P7", "CM", "CAM", 80, 75, 86, 65, 88, 5));
        roster.add(new Player("P8", "CAM", "CM", 82, 84, 91, 45, 84, 5));
        roster.add(new Player("P9", "LW", "LM", 92, 84, 80, 40, 82, 5));
        roster.add(new Player("P10", "ST", "RW", 88, 93, 74, 35, 85, 5));
        roster.add(new Player("P11", "RW", "RM", 91, 86, 82, 42, 83, 5));
        roster.add(new Player("P12", "CDM", "CM", 74, 60, 83, 87, 92, 5));
        roster.add(new Player("P13", "LM", "LW", 87, 76, 82, 58, 88, 5));
        roster.add(new Player("P14", "RM", "RW", 88, 79, 80, 55, 86, 5));
        return roster;
    }

    private static void testRoleWeightsAddUpTo100() {
        boolean allHundred = true;
        for (String role : new String[] {"GK", "LB", "CB", "RB", "CDM", "CM", "CAM", "LM", "RM", "LW", "RW", "ST"}) {
            int total = 0;
            for (int weight : Player.getRoleWeights(role).values()) {
                total += weight;
            }
            if (total != 100) {
                allHundred = false;
            }
        }
        check(allHundred, "Every role's rating weights add up to 100%");
        check(Player.getRoleWeights("XYZ").isEmpty(), "An unknown role has no weights");
    }

    private static void testBiggestDifferenceUsesTheRoleWeights() {
        // Shooting is 20 apart and pace is 30 apart. For a striker shooting counts 45%
        // (20 x 45 = 900) and pace 25% (30 x 25 = 750), so shooting is the bigger reason.
        Player sniper = new Player("Sniper", "ST", "-", 60, 90, 60, 40, 70, 5);
        Player runner = new Player("Runner", "ST", "-", 90, 70, 60, 40, 70, 5);
        check("shooting".equals(Player.biggestDifference(sniper, runner, "ST")),
                "Compare names the rating with the biggest weighted gap (shooting for ST)");
        // For a winger pace counts 35% (30 x 35 = 1050) and shooting 25% (20 x 25 = 500).
        check("pace".equals(Player.biggestDifference(sniper, runner, "RW")),
                "The same two players differ mostly on pace for a winger");
    }

    private static void testBiggestDifferenceIsNullWhenRatingsMatch() {
        // Same ratings, only the positions differ: the gap is the +7 bonus, not a rating.
        Player striker = new Player("A", "ST", "-", 80, 80, 80, 80, 80, 5);
        Player midfielder = new Player("B", "CM", "-", 80, 80, 80, 80, 80, 5);
        check(Player.biggestDifference(striker, midfielder, "ST") == null,
                "No rating is named when the ratings are the same");
        // Goalkeeping only matters for GK, so it never shows up for an outfield role.
        Player keeper = new Player("C", "ST", "-", 80, 80, 80, 80, 80, 90);
        check(Player.biggestDifference(striker, keeper, "ST") == null,
                "Ratings a role doesn't use are ignored");
    }

    private static void testWeakestSpotIsTheLowestFit() {
        Formation formation = Formation.create433();
        LinkedHashMap<String, Player> lineup = new OptimalLineupGenerator().generateLineup(makeRoster(), formation);
        TeamAnalyzer analyzer = new TeamAnalyzer();
        String weakest = analyzer.findWeakestSpot(lineup, formation);

        int weakestFit = lineup.get(weakest).getSuitabilityScore(formation.getRoleForSpot(weakest));
        boolean lowest = true;
        for (String spot : lineup.keySet()) {
            if (lineup.get(spot).getSuitabilityScore(formation.getRoleForSpot(spot)) < weakestFit) {
                lowest = false;
            }
        }
        check(lowest, "Weakest spot has the lowest fit in the lineup");
    }

    private static void testEmptySpotIsTheWeakest() {
        Formation formation = Formation.create433();
        LinkedHashMap<String, Player> lineup = new OptimalLineupGenerator().generateLineup(makeRoster(), formation);
        String lastSpot = null;
        for (String spot : lineup.keySet()) {
            lastSpot = spot;
        }
        lineup.put(lastSpot, null);
        check(lastSpot.equals(new TeamAnalyzer().findWeakestSpot(lineup, formation)),
                "An empty spot is always the weakest");
    }

    private static void testWeakestSpotOfEmptyLineupIsNull() {
        check(new TeamAnalyzer().findWeakestSpot(new LinkedHashMap<>(), Formation.create433()) == null,
                "An empty lineup has no weakest spot");
    }

    private static void testCostliestRatingUsesTheRoleWeights() {
        // Pace 60 is 40 points short at 25% (1000); defending 70 is 30 short at 30% (900).
        Player fullBack = new Player("Full Back", "RB", "-", 60, 50, 90, 70, 90, 5);
        check("pace".equals(fullBack.costliestRating("RB")), "Costliest rating weighs the gap by how much it counts");
        // Shooting 50 doesn't matter for a centre-back at all.
        Player centreBack = new Player("Centre Back", "CB", "-", 90, 50, 90, 80, 90, 5);
        check("defending".equals(centreBack.costliestRating("CB")), "Costliest rating ignores ratings the role doesn't use");
        check(centreBack.costliestRating("XYZ") == null, "Costliest rating is null for an unknown role");
    }

    private static void testCostliestRatingIsNullForAPerfectPlayer() {
        Player perfect = new Player("Perfect", "ST", "-", 100, 100, 100, 100, 100, 5);
        check(perfect.costliestRating("ST") == null, "A player with 100 in every rating the role uses has nothing to fix");
    }

    private static void check(boolean condition, String name) {
        if (condition) {
            System.out.println("PASS - " + name);
            passed++;
        } else {
            System.out.println("FAIL - " + name);
            failed++;
        }
    }
}
