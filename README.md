# ScoutIQ

**▶ [Watch the 90-second demo](https://youtu.be/YIibp0YaeXw)** · **[See my portfolio](https://iliass-elguaari.github.io)**

ScoutIQ is a Java soccer squad analysis engine that ranks players by positional fit, compares players, generates lineups, analyzes team balance, recommends a bench, and saves/loads rosters from CSV files.

The project was designed to be understandable without external frameworks while still demonstrating object-oriented programming, collections, algorithms, file I/O, sorting, data validation, and testing.

## Main Features

- Add, edit, remove, search, and display players
- Primary and secondary player positions
- Position-specific suitability scoring from 0 to 100
- Rank the top players for any supported position
- Compare two players for a chosen role, with the rating that makes the biggest difference (e.g. "shooting (20 vs 45), which counts for 45% of a ST score")
- Generate the best possible lineup without reusing players (exact optimisation, not just greedy)
- Recommend the formation that suits the squad best
- Supported formations:
  - 4-3-3
  - 4-4-2
  - 4-2-3-1
- Team ratings for goalkeeping, defense, midfield, attack, and overall fit
- "Where to improve": the weakest spot in the lineup and the rating that costs that player the most for the role (e.g. "Their passing (86) costs the most there, at 35% of a CM score")
- Recommended bench from unused players
- Save and load CSV rosters
- Built-in fictional sample roster
- Simple automated test suite

## Why the Project Is Interesting

ScoutIQ is more than a player database. The main logic is a role-based scoring system. A striker is judged differently from a center-back, and a goalkeeper is judged differently from both.

For example, the striker score values shooting more heavily, while a center-back score values defending and stamina more heavily. Players also receive a small bonus when the requested role matches their primary or secondary position.

ScoutIQ has two lineup builders.

The greedy `LineupGenerator` walks through the spots in a formation and selects the highest-scoring unused player for each role. A HashSet makes sure the same player cannot be selected twice. It is quick and easy to explain, but the order matters: if a player is the best centre-back and an even better striker, greedy can lock them in at centre-back before it ever reaches the striker spot.

The `OptimalLineupGenerator` fixes that. It treats the lineup as an assignment problem and solves it exactly with dynamic programming over subsets of spots. `best[i][mask]` is the highest total fit using the first `i` players to fill exactly the spots in `mask`. A formation has 11 spots, so there are only 2^11 = 2,048 masks, and the whole search costs about players x 2,048 x 11 steps. The menu uses this one, and the tests check it against both greedy and a brute-force search.

## Project Structure

```text
ScoutIQ_Final/
├── src/
│   ├── Player.java
│   ├── Formation.java
│   ├── LineupGenerator.java
│   ├── OptimalLineupGenerator.java
│   ├── FormationAdvisor.java
│   ├── TeamAnalyzer.java
│   ├── PlayerFileManager.java
│   ├── ScoutIQ.java
│   └── ScoutIQTests.java
├── data/
│   └── sample_players.csv
├── run.sh
├── test.sh
├── .gitignore
└── README.md
```

## What Each Class Does

### Player
Stores one player's data and calculates how suitable the player is for a requested position.

### Formation
Stores the positions required by a formation. LinkedHashMap is used so the lineup prints in a predictable order.

### LineupGenerator
Ranks players, finds the best available player for a role, builds a lineup, and recommends unused players for the bench.

### OptimalLineupGenerator
Finds the lineup with the highest total fit for a formation using subset dynamic programming, and fills as many spots as the roster allows when there are fewer than 11 players.

### FormationAdvisor
Answers "which formation should this squad play?". It builds the optimal lineup for 4-3-3, 4-4-2 and 4-2-3-1 and ranks them by total fit. Every formation has 11 spots, so the totals compare fairly: a squad with two real strikers and wide midfielders comes out as 4-4-2, a squad built around two holding midfielders comes out as 4-2-3-1. Menu option 12.

### TeamAnalyzer
Calculates goalkeeping, defense, midfield, attack, and overall lineup scores, and finds the weakest spot (the lowest fit for its role; an empty spot always counts as the weakest). For that player, `Player.costliestRating` picks the rating with the biggest (100 - rating) x weight, which is the one that would raise the fit the most.

### PlayerFileManager
Handles saving and loading player data using CSV files. Names that contain commas or quotes are written as quoted CSV fields and read back intact. When loading, a row with a typo (an unknown position like `STR`, a rating outside 0 to 100, or no name) is skipped with a message that says which line and what is wrong, instead of quietly turning the player into a CM or capping the rating.

### ScoutIQ
Contains the console menu and connects all of the other classes together.

### ScoutIQTests
Runs automated checks for scoring, lineup uniqueness, ranking order, team rating ranges, the bench, CSV round trips and bad rows, the optimal lineup (against greedy and a brute-force search), the formation advisor, and the weakest-spot advice.

## How to Run on macOS / Linux

From the project folder:

```bash
./run.sh
```

Or manually:

```bash
mkdir -p out
javac -d out src/*.java
java -cp out ScoutIQ
```

## Run the Tests

```bash
./test.sh
```

The same suite runs on GitHub Actions for every push and pull request.

## Example Flow

1. Run the program.
2. Choose `11` to load the built-in sample roster.
3. Choose `6` to rank players for a position.
4. Choose `8` to generate a lineup.
5. Select a formation.
6. ScoutIQ prints the lineup, team ratings, and recommended bench.

## Concepts Demonstrated

- Classes and objects
- Constructors
- Encapsulation with private fields
- Getters
- Static methods and fields
- ArrayList
- HashSet
- LinkedHashMap
- Loops and conditionals
- Sorting with Comparator
- File reading and writing
- Exception handling
- Input validation
- Simple automated testing
- Greedy selection algorithm
- Dynamic programming over subsets (bitmasks) for the exact best lineup

## Resume Bullet

**ScoutIQ — Java Soccer Squad Analysis Engine**  
Built a Java-based soccer analytics application that ranks players using position-specific weighted scoring, generates lineups across multiple formations with duplicate prevention, analyzes team balance, recommends substitutes, and supports CSV persistence; implemented with OOP, ArrayList, HashSet, LinkedHashMap, sorting, file I/O, validation, and automated tests.
