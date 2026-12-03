# Advay Iyer: Project 3 Reflection (Punch Line)


## What changed from the spec, and why

Our D2 spec had 13 types, two actions (`WAIT`, `PUNCH`), one `LinkedQueue<Guest>` named `line`, and one rule per turn: the front guest boards. The fast-pass change in D4 broke each of those. `Action` gained `FAST_PASS` and `Outcome` gained `FAST_PASSED`. `RideLine` now holds two queues (`standardLane`, `fastLane`) plus a boarding counter, and `LineSnapshot` gained the second lane and `canUseFastPass()`. The controller's error text changed from "Type wait or punch." to "Type wait, punch, or fastpass." In the final build I also changed the boarding rule. My first version let the fast lane board every 3rd turn with only the player in it, so using the pass on turn 1 always boarded on turn 3 in any line size. `StrategySimulator` showed that as about 80% faster than waiting. The fixed rule (the fast lane boards every 2nd boarding, and every 3rd other guest moves over) makes it about 33% faster.

## What "separation of concerns" means to me now

In Week 10 I would have said "put the game in one class and the printing in another." Now I'd say each layer should be unable to know things it has no business knowing. `ConsoleView` never sees a `Guest`, a `LinkedQueue` or the odds formula, only a `LineSnapshot` of Strings and numbers. `GameController` turns text into an `Action` and nothing else. `RideLine` never sees a `String` typed by a user.

## Where keeping model and view apart paid off

The fast-pass feature added a whole second lane, and `ConsoleView` only needed new print lines because `LineSnapshot` already carried names and lengths. The same split let me write `StrategySimulator`, which plays 30,000 games with `RideLine` and `RandomDice` and no view at all. Swapping `RandomDice` for `FixedDice` made every test deterministic.

## What D4 revealed about the design, and what I'd draw differently

The spec said "no other class holds a reference to the queue," and that held. But my spec had `RideLine` own one `line`, and `takeTurn` quietly assumed that everywhere. Adding a lane meant touching `playerPosition()`, `punchOdds()`, `snapshot()` and `takeTurn()`, and all four had to ask "which lane is the player in?" If I started over I would draw a small `Lane` class (a queue plus its own position and odds logic), so a second lane is a second object instead of a flag and branches inside `RideLine`. The final balance bug also showed that my fast-pass tests were too loose. Several assertions were conditional, so they passed on the broken rule. `FastPassBalanceTest` pins exact lane contents and boarding order and fails on the old rule.

## Where MVC felt like overhead

Adding custom odds meant changes in three places for what is conceptually one number: `parseOdds` in the controller, argument handling in `PunchLineApp`, and the existing `RideLine` constructor. Fast pass was worse: `GameController.run` checks `canUseFastPass()` and the model also throws `IllegalStateException`, so the same rule is written twice. That duplication is deliberate, because the model must be safe if a caller skips the controller, but it's more code. The unused `FAST_PASS_ALREADY_USED` outcome is a leftover from that. I handled the overhead by keeping every check one line long and testing each layer separately. I think it was worth it.

## How my use of GenAI shifted across three projects

 In Project 1 and 2, I was still learning how to use AI productively and efficiently. I wanted to be able to complete code without just letting Gen AI finish it. I hand wrote test cases for project 1, but by project 2 I understood that if I knew every test case and how they would affect the code, I could have Gen AI write it much faster than I ever could. Then, in Project 3, I realized how useful GenAI could be in checking guidelines and just making sure everything we submit has one more eye looking at it. Claude revised most of the spec (the class roles, the push-from-controller design, the cycle-the-line swap, and it caught the O(n) claim about queues and the line-size-2 odds conflict). In D4 it helped with the two-queue refactor and the simulator. In the final build it found the turn-3 balance bug that our tests missed, and I used the simulator numbers to confirm it. What it did that we wouldn't have done as fast: it checked our work as well as made sure it to stuck to our guidelines, helping us debug efficiently and thoroughly.Simply saying "here is our repo code, check the code against the guidelines i pasted into here", made sure that our work did not have silly mistakes or oversights. What went poorly: it misunderstood guidelines occasionally, and at moments, prevented us from understanding our work since it was so much faster than us. The shift: we started understanding how to prompt for efficiency and making sure we understood our work.
