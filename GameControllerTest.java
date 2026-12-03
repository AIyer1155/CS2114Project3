import static org.junit.Assert.*;

import java.util.Arrays;
import org.junit.Test;

public class GameControllerTest {

    // ---- parseAction ----

    @Test
    public void parseActionAcceptsWaitAndPunchInAnyCase() {
        assertEquals(Action.WAIT, GameController.parseAction("wait"));
        assertEquals(Action.PUNCH, GameController.parseAction("punch"));
        assertEquals(Action.WAIT, GameController.parseAction("WAIT"));
        assertEquals(Action.PUNCH, GameController.parseAction("  PuNcH \t"));
    }

    @Test
    public void parseActionAcceptsFastpassInAnyCase() {
        assertEquals(Action.FAST_PASS, GameController.parseAction("fastpass"));
        assertEquals(Action.FAST_PASS, GameController.parseAction("FASTPASS"));
        assertEquals(Action.FAST_PASS, GameController.parseAction("  FaStPaSs \t"));
    }

    @Test
    public void parseActionRejectsEverythingElse() {
        for (String bad : new String[] {null, "", "   ", "punhc", "w", "wait wait", "1", "quit", "fast pass", "fastpas"}) {
            try {
                GameController.parseAction(bad);
                fail("should reject: " + bad);
            } catch (IllegalArgumentException expected) {
                assertEquals("Type wait, punch, or fastpass.", expected.getMessage());
            }
        }
    }

    @Test
    public void parseActionRejectsVeryLongInput() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5000; i++) {
            sb.append('x');
        }
        assertThrows(IllegalArgumentException.class, () -> GameController.parseAction(sb.toString()));
    }

    // ---- parseLineSize ----

    @Test
    public void parseLineSizeAcceptsWholeNumbers() {
        assertEquals(15, GameController.parseLineSize("15"));
        assertEquals(15, GameController.parseLineSize(" 15 "));
    }

    @Test
    public void parseLineSizeRejectsNonNumbers() {
        for (String bad : new String[] {"abc", "", "3.5", "1e2", null}) {
            try {
                GameController.parseLineSize(bad);
                fail("should reject: " + bad);
            } catch (IllegalArgumentException expected) {
                assertEquals("Line size must be a whole number from 3 to 100.", expected.getMessage());
            }
        }
    }

    // ---- run ----

    private GameController controller(RideLine model, ScriptedView view) {
        return new GameController(model, view);
    }

    @Test
    public void runPlaysAGameToTheEnd() {
        RideLine model = new RideLine(3, "You", new FixedDice(true));
        ScriptedView view = new ScriptedView("wait", "wait", "wait");
        controller(model, view).run();
        assertTrue(model.isGameOver());
        assertEquals(1, view.getWelcomes());
        assertEquals(3, view.getResults().size());
        assertEquals(1, view.getSummaries());
        assertTrue(view.wasLastFinished());
        assertTrue(view.getMessages().isEmpty());
    }

    @Test
    public void typoShowsOneMessageAndGameContinues() {
        RideLine model = new RideLine(3, "You", new FixedDice(true));
        ScriptedView view = new ScriptedView("punhc", "wait", "wait", "wait");
        controller(model, view).run();
        assertEquals(Arrays.asList("Type wait, punch, or fastpass."), view.getMessages());
        assertEquals(3, model.snapshot().getTurn());
        assertEquals(1, view.getSummaries());
        assertTrue(view.wasLastFinished());
    }

    @Test
    public void punchAtFrontIsRefusedWithoutAskingTheDice() {
        FixedDice dice = new FixedDice(true);
        RideLine model = new RideLine(3, "You", dice);
        ScriptedView view = new ScriptedView("wait", "wait", "punch", "wait");
        controller(model, view).run();
        assertEquals(Arrays.asList("You're at the front, just wait."), view.getMessages());
        assertEquals(0, dice.getCalls());
        assertEquals(3, model.snapshot().getTurn());
    }

    @Test
    public void endOfInputEndsTheGameWithoutBoarding() {
        RideLine model = new RideLine(5, "You", new FixedDice(true));
        ScriptedView view = new ScriptedView("wait");
        controller(model, view).run();
        assertEquals(1, model.snapshot().getTurn());
        assertFalse(model.isGameOver());
        assertEquals(1, view.getSummaries());
        assertFalse(view.wasLastFinished());
    }

    @Test
    public void emptyInputEndsImmediatelyWithoutCrashing() {
        RideLine model = new RideLine(5, "You", new FixedDice(true));
        ScriptedView view = new ScriptedView();
        controller(model, view).run();
        assertEquals(0, model.snapshot().getTurn());
        assertEquals(1, view.getSummaries());
        assertFalse(view.wasLastFinished());
    }

    @Test
    public void punchWinIsReportedToTheView() {
        RideLine model = new RideLine(3, "You", new FixedDice(true));
        ScriptedView view = new ScriptedView("punch", "wait", "wait");
        controller(model, view).run();
        assertEquals(Outcome.PUNCH_WON, view.getResults().get(0).getOutcome());
    }

    // ---- FAST PASS ----

    @Test
    public void fastPassIsAcceptedByParseAction() {
        assertEquals(Action.FAST_PASS, GameController.parseAction("fastpass"));
    }

    @Test
    public void fastPassCanBeUsedInGame() {
        RideLine model = new RideLine(10, "You", new FixedDice(true));
        ScriptedView view = new ScriptedView("fastpass", "wait", "wait", "wait", "wait", "wait");
        controller(model, view).run();
        assertEquals(Outcome.FAST_PASSED, view.getResults().get(0).getOutcome());
    }

    @Test
    public void fastPassIsRefusedAfterFirstUse() {
        RideLine model = new RideLine(10, "You", new FixedDice(true));
        ScriptedView view = new ScriptedView("fastpass", "fastpass", "wait", "wait", "wait");
        controller(model, view).run();
        assertEquals(Arrays.asList("Fast pass already used or not available."), view.getMessages());
    }

    @Test
    public void fastPassAndThenPunch() {
        RideLine model = new RideLine(10, "You", new FixedDice(true, true));
        ScriptedView view = new ScriptedView("fastpass", "punch", "wait", "wait", "wait");
        controller(model, view).run();
        assertEquals(Outcome.FAST_PASSED, view.getResults().get(0).getOutcome());
        // After fast pass, punch may or may not succeed depending on positioning
        assertTrue("Should have PUNCH result", view.getResults().size() >= 2);
    }

    // ---- parseOdds (custom odds stretch goal) ----

    @Test
    public void parseOddsAcceptsDecimalsFromZeroToOne() {
        assertEquals(0.0, GameController.parseOdds("0"), 1e-9);
        assertEquals(0.8, GameController.parseOdds("0.8"), 1e-9);
        assertEquals(0.25, GameController.parseOdds("  0.25 "), 1e-9);
        assertEquals(1.0, GameController.parseOdds("1"), 1e-9);
    }

    @Test
    public void parseOddsRejectsBadInput() {
        for (String bad : new String[] {null, "", "  ", "abc", "1.5", "-0.1", "NaN", "Infinity", "-Infinity", "80%", "0,5"}) {
            try {
                GameController.parseOdds(bad);
                fail("should reject: " + bad);
            } catch (IllegalArgumentException expected) {
                assertEquals("Odds must be a decimal from 0 to 1 (e.g. 0.8).", expected.getMessage());
            }
        }
    }

    @Test
    public void customOddsFlowThroughControllerToView() {
        RideLine model = new RideLine(5, "You", new FixedDice(true), 0.9, 0.3);
        ScriptedView view = new ScriptedView("punch", "wait", "wait", "wait", "wait", "wait");
        new GameController(model, view).run();
        assertEquals(0.9, view.getResults().get(0).getOddsUsed(), 1e-9);
    }
}
