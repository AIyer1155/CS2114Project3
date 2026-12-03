# Punch Line (CS 2114 Project 3) - Deliverable 5 (Final Build)

A single-player terminal game. You start at the back of a line of about 15 guests. Each turn you either WAIT, PUNCH the guest ahead, or use your FAST_PASS to jump to the fast lane. A punch wins with a probability that falls linearly from 70% (back of the line) to 10% (second place). A win swaps you one place forward; a loss sends you to the back. The fast lane is shorter and faster. The front guest boards every turn, and the game ends when you board.

Team: Jack, Liam, Nikita, and Advay.

## How to run

All commands run from the project folder. `junit-4.13.2.jar` and `hamcrest-core-1.3.jar` must be in it (they are included). On Windows replace `:` with `;` in the classpath.

Compile everything:

    javac -cp .:junit-4.13.2.jar:hamcrest-core-1.3.jar *.java

Run the model tests (no view involved; `FixedDice` replaces randomness):

    java -cp .:junit-4.13.2.jar:hamcrest-core-1.3.jar org.junit.runner.JUnitCore GuestTest LinkedQueueTest RandomDiceTest RideLineTest RideLineTest_fastpass FastPassBalanceTest ValueTypesTest GameControllerTest ConsoleViewTest

Expected: `OK (104 tests)`. The model alone is covered by `GuestTest`, `LinkedQueueTest`, `RandomDiceTest`, `RideLineTest`, `RideLineTest_fastpass`, `FastPassBalanceTest`, `ValueTypesTest`.

Play the console game (thin view, driven by the controller):

    java PunchLineApp          # 15 guests
    java PunchLineApp 30       # any whole number from 3 to 100
    java PunchLineApp 15 0.9 0.4   # custom odds: backOdds frontOdds (extra)

Type `wait`, `punch`, or `fastpass`. Bad input (commands, line size, or odds) prints a message and re-asks or exits with usage; odds must be decimals from 0 to 1 with front <= back; end of input (Ctrl-D / Ctrl-Z) ends the game cleanly.

Run the strategy simulator to test game balance:

    java StrategySimulator

## Reflection

### How the design absorbed the fast-pass feature

**Classes actually touched:**
- `Action` — added `FAST_PASS` value
- `Outcome` — added `FAST_PASSED` outcome
- `LineSnapshot` — added fast lane names, length, and `canUseFastPass()` boolean; maintained backward compatibility with single-lane constructor
- `RideLine` — refactored to maintain two `LinkedQueue` instances; modified `takeTurn()`, `playerPosition()`, `punchOdds()`, and `snapshot()`
- `GameController` — updated `parseAction()` to accept "fastpass"; added validation in `run()` loop
- `ConsoleView` — updated `showState()` to display both lanes and fast-pass option; updated `showResult()` to describe fast-pass outcome

**Design prediction vs. reality:**
All predictions in Deliverable 3 came true. `LinkedQueue` and `Dice` did not change—the design cleanly isolated them. The model/view boundary held: the view shows what the model offers (two lanes, fast-pass availability), and the controller bridges intent to action without leaking model details.

### Did the change cross the model/view line?

No. The model (RideLine) maintains the queues and routing. The view (ConsoleView) displays both lanes and the available action set. The controller (GameController) parses "fastpass" and validates availability. No layer had to learn unexpected details about the other.

### What changed from the D3 plan

- **Boarding rule**: a cycling counter. The fast lane boards on every `FAST_BOARD_EVERY`-th (2nd) boarding; the standard lane boards on the rest.
- **Fast lane population**: the fast lane starts empty. When the pass is used, every `FAST_SHARE_EVERY`-th (3rd) other guest moves into it and the player joins at its back.
- **Balance bug found and fixed in the final build**: the first version put only the player in the fast lane and boarded it every 3rd turn, so using the pass on turn 1 always boarded on turn 3 whatever the line size (simulator: 80% faster). The rule above replaced it; the pass is now about 33% faster than waiting. `FastPassBalanceTest` pins the exact lane contents and boarding order, and fails on the old rule (8 of 9 tests).
- **Outcome enum**: Added both `FAST_PASSED` (for successful use) and `FAST_PASS_ALREADY_USED` (for future validation, not currently used in game logic).

### What doesn't work yet

- Fast-pass balance: with the current rule, using the pass on turn 1 is always the best time to use it (about 10 turns in a 15-guest line, against 15 for always waiting), so "when to use it" is not a real decision yet. Making it one (a cost, or a benefit that shrinks with position) is open.
- No graphical view and no guests who punch back (spec stretch goals we did not reach).
- The prompt does not reprint after a bad command (a known D3 issue, still open).

## Stretch goals

The three stretch goals in our D2 specification were a graphical view, a strategy simulator, and guests who punch back.

- **Strategy simulator: implemented.** `StrategySimulator` drives `RideLine` with `RandomDice` and no view at all, and compares always-wait, punching from the back half, and fast-pass-first over 10,000 games each (`java StrategySimulator`). It is what exposed the fast-pass balance problem described above.
- **Not implemented:** graphical view, guests who punch back.
- **Extra (not in the spec): custom odds from the command line.** `java PunchLineApp [lineSize [backOdds frontOdds]]` (defaults 0.70 and 0.10). `RideLine` already took odds through its constructor; the extra work was `GameController.parseOdds` (rejects non-numbers, NaN, infinity and values outside 0 to 1), the argument handling in `PunchLineApp`, and tests (`GameControllerTest`: `parseOdds*` and `customOddsFlowThroughControllerToView`; `RideLineTest`: `customOddsAreUsed`). `front > back` is rejected by `RideLine`'s own validation.

## Attribution

| File | Who worked on it | How |
|---|---|---|
| `Action.java` | Advay | Added FAST_PASS value with GenAI assistance |
| `Outcome.java` | Advay | Added FAST_PASSED outcome with GenAI assistance |
| `Dice.java` | Liam | Wrote (from D3) |
| `RandomDice.java` | Liam | Wrote (from D3) |
| `Guest.java` | Liam | Wrote (from D3) |
| `LinkedQueue.java` | Nikita | Wrote (from D3); GenAI reviewed |
| `RideLine.java` | Advay | Refactored for two queues; GenAI assisted implementation |
| `TurnResult.java` | Liam | Wrote (from D3) |
| `LineSnapshot.java` | Advay, Jack | Extended with fast-lane fields; backward-compatible constructor |
| `GameView.java` | Nikita | Wrote (from D3); GenAI reviewed |
| `ConsoleView.java` | Nikita, Advay, Liam | Updated to show both lanes and fast-pass option |
| `GameController.java` | Liam, Advay | Updated parseAction and validation for fast-pass; `parseOdds` added for custom odds (GenAI-drafted, [name] reviewed) |
| `PunchLineApp.java` | Jack | Wrote (from D3); custom-odds arguments added in the final build (GenAI-drafted, [name] reviewed) |
| `FixedDice.java` (test helper) | Liam | Wrote (from D3); GenAI revised |
| `ScriptedView.java` (test helper) | Liam | Wrote (from D3); GenAI revised |
| `GuestTest.java` | Jack | Wrote (from D3); GenAI revised |
| `LinkedQueueTest.java` | Advay | Wrote (from D3); GenAI revised |
| `RandomDiceTest.java` | Advay | Wrote (from D3); GenAI revised |
| `RideLineTest.java` | Advay | Wrote base (D3); added 10+ fast-pass tests (D4) |
| `ValueTypesTest.java` | Advay | Wrote (from D3); GenAI revised |
| `GameControllerTest.java` | Advay | Updated to test fast-pass parsing and validation; 3 `parseOdds`/custom-odds tests added in the final build (GenAI-drafted) |
| `ConsoleViewTest.java` | Advay | Wrote (from D3); GenAI revised |
| `RideLineTest_fastpass.java` | [name] | [how] |
| `FastPassBalanceTest.java` | [name], GenAI | Drafted by Claude in the final build; [reviewed by name] |
| `StrategySimulator.java` | Advay | Wrote for balance analysis (stretch goal) |
| `README.md` | Jack (D3), Advay (D4) | Updated reflection and next steps; GenAI drafted |

### GenAI note

GenAI (Claude) assisted throughout Deliverable 4:
- Revised the two-queue refactoring of `RideLine` with routing logic and fast-pass state management.
- Revised `LineSnapshot` extensions to support both lanes while maintaining backward compatibility.
- Updated `GameController` and `ConsoleView` to parse and display the fast-pass feature.
- Reviewed comprehensive test cases for fast-pass behavior, edge cases, and integration.
- Created the `StrategySimulator` for balance analysis.


Final build, custom-odds extra: Claude drafted `GameController.parseOdds`, the new `PunchLineApp` argument handling, and three tests for them. [Say what you asked, what you changed or rejected.]

Final build, balance fix: Claude reviewed the submitted code, found that the fast pass let a player board on turn 3 in any line size, changed the fast-pass branch and the boarding rule in `RideLine.takeTurn`, and wrote `FastPassBalanceTest`. [Describe what you asked and what you kept or changed.] The existing fast-pass tests (`RideLineTest_fastpass` and the fast-pass section of `RideLineTest`) passed before and after because several of their assertions are conditional or loose; they did not catch the bug.

All code was reviewed and tested by the team before submission. The team wrote the core game logic (D1–D3); GenAI accelerated the feature implementation and testing for D4.
