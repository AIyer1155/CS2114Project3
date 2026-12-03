import static org.junit.Assert.*;

import java.util.Arrays;
import org.junit.Test;

/**
 * Exact-value tests for the fast-pass rules. These pin down who moves lanes,
 * who boards when, and that the pass is not an instant win.
 */
public class FastPassBalanceTest {

    private RideLine line(int size) {
        return new RideLine(size, "You", new FixedDice(true));
    }

    @Test
    public void everyThirdOtherGuestJoinsTheFastLaneAndPlayerGoesLast() {
        RideLine r = line(10); // Guest 1..9, You
        r.takeTurn(Action.FAST_PASS); // moves G3, G6, G9; then standard boards G1
        LineSnapshot s = r.snapshot();
        assertEquals(Arrays.asList("Guest 2", "Guest 4", "Guest 5", "Guest 7", "Guest 8"), s.getNames());
        assertEquals(Arrays.asList("Guest 3", "Guest 6", "Guest 9", "You"), s.getFastLaneNames());
        assertEquals(4, s.getPlayerPosition());
    }

    @Test
    public void fastLaneBoardsOnEverySecondBoarding() {
        RideLine r = line(10);
        TurnResult t1 = r.takeTurn(Action.FAST_PASS); // boarding 1: standard
        assertEquals("Guest 1", t1.getBoardedName());
        TurnResult t2 = r.takeTurn(Action.WAIT);      // boarding 2: fast lane
        assertEquals("Guest 3", t2.getBoardedName());
        TurnResult t3 = r.takeTurn(Action.WAIT);      // boarding 3: standard
        assertEquals("Guest 2", t3.getBoardedName());
        TurnResult t4 = r.takeTurn(Action.WAIT);      // boarding 4: fast lane
        assertEquals("Guest 6", t4.getBoardedName());
    }

    @Test
    public void fastPassOnTurnOneBoardsAtExactlyTwoTimesLanePosition() {
        // 15 guests: 14 others, 4 of them move, player is 5th in the fast lane -> boards turn 10
        RideLine r = line(15);
        r.takeTurn(Action.FAST_PASS);
        while (!r.isGameOver()) {
            r.takeTurn(Action.WAIT);
        }
        assertEquals(10, r.snapshot().getTurn());
    }

    @Test
    public void fastPassIsNeverAnInstantWin() {
        for (int size : new int[] {15, 30, 50, 100}) {
            RideLine r = line(size);
            r.takeTurn(Action.FAST_PASS);
            while (!r.isGameOver()) {
                r.takeTurn(Action.WAIT);
            }
            assertTrue("size " + size + " boarded on turn " + r.snapshot().getTurn(),
                    r.snapshot().getTurn() > 3 + size / 4);
        }
    }

    @Test
    public void fastPassBeatsWaitingButNotByAHugeMargin() {
        RideLine r = line(15);
        r.takeTurn(Action.FAST_PASS);
        while (!r.isGameOver()) {
            r.takeTurn(Action.WAIT);
        }
        int withPass = r.snapshot().getTurn();
        assertTrue(withPass < 15);
        assertTrue(withPass >= 15 * 0.6);
    }

    @Test
    public void fastPassOnShortestLineStillBoardsByTurnTwo() {
        RideLine r = line(3); // G1, G2, You: nobody moves, player alone in fast lane
        r.takeTurn(Action.FAST_PASS);
        TurnResult t = r.takeTurn(Action.WAIT);
        assertTrue(t.playerBoarded());
        assertEquals(2, r.snapshot().getTurn());
    }

    @Test
    public void punchingInsideTheFastLaneUsesFastLanePosition() {
        FixedDice dice = new FixedDice(true);
        RideLine r = line(10);
        r.takeTurn(Action.FAST_PASS); // fast lane: G3, G6, G9, You (pos 4 of 4)
        assertEquals(0.70, r.punchOdds(), 1e-9);
        r.takeTurn(Action.PUNCH);     // RideLine's own dice is FixedDice(true) from line()
        assertTrue(r.snapshot().getPunchesWon() == 1);
        assertTrue(r.playerPosition() < 4);
    }

    @Test
    public void guestsAheadInStandardLaneAreNotSkippedAfterwards() {
        RideLine r = line(10);
        r.takeTurn(Action.FAST_PASS);
        // standard lane order is preserved
        assertEquals(Arrays.asList("Guest 2", "Guest 4", "Guest 5", "Guest 7", "Guest 8"),
                r.snapshot().getNames());
    }

    @Test
    public void fastPassIsRejectedAtTheFrontAndAfterUse() {
        RideLine r = line(3);
        r.takeTurn(Action.WAIT);
        r.takeTurn(Action.WAIT); // player now at front, game not over yet
        assertFalse(r.snapshot().canUseFastPass());
        RideLine q = line(10);
        q.takeTurn(Action.FAST_PASS);
        assertFalse(q.snapshot().canUseFastPass());
        assertThrows(IllegalStateException.class, () -> q.takeTurn(Action.FAST_PASS));
    }
}
