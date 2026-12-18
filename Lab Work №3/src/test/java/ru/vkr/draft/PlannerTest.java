package ru.vkr.draft;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static ru.vkr.draft.Model.*;

class PlannerTest {
    private final Planner planner = new Planner();
    private final LocalDateTime start = LocalDateTime.of(2027, 1, 11, 9, 0);
    private final Slot first = new Slot(1, start, start.plusHours(1), false);
    private final Slot second = new Slot(2, start.plusHours(1), start.plusHours(2), false);
    private final Slot third = new Slot(3, start.plusHours(2), start.plusHours(3), true);

    @Test
    void freeModeIgnoresClientConflictsAndAllowsTouchingIntervals() {
        var input = new Input(List.of(third, second, first), List.of(1L),
                List.of(new Busy(null, second.start(), second.end()),
                        new Busy(1L, first.start(), third.end())), List.of());
        assertEquals(List.of(new Entry(first, null), new Entry(third, null)),
                planner.plan(input, Mode.FREE));
        assertTrue(planner.plan(input, Mode.ASSIGN).isEmpty());
    }

    @Test
    void partialOverlapWithSpecialistOrClientBlocksAssignment() {
        var input = new Input(List.of(first, second, third), List.of(300L),
                List.of(new Busy(null, start.minusMinutes(15), start.plusMinutes(5)),
                        new Busy(300L, second.start().plusMinutes(55), third.end())),
                List.of(new Preference(300, 1)));
        assertTrue(planner.plan(input, Mode.ASSIGN).isEmpty());
    }

    @Test
    void reassignsFlexibleClientToMaximizeCountEvenIfPreferenceIsLost() {
        var input = new Input(List.of(first, second), List.of(1L, 2L),
                List.of(new Busy(2L, second.start(), second.end())),
                List.of(new Preference(1, 1)));
        assertEquals(List.of(new Entry(first, 2L), new Entry(second, 1L)),
                planner.plan(input, Mode.ASSIGN));
    }

    @Test
    void maximizesCombinedPreferencesWithoutGivingOneClientTwoSlots() {
        var input = new Input(List.of(first, second, third), List.of(2L, 1L, 2L),
                List.of(), List.of(new Preference(1, 1), new Preference(2, 1),
                        new Preference(1, 3)));
        assertEquals(List.of(new Entry(first, 2L), new Entry(third, 1L)),
                planner.plan(input, Mode.ASSIGN));
    }

    @Test
    void tiesAreIndependentOfInputOrder() {
        var input = new Input(List.of(second, first), List.of(2L, 1L), List.of(), List.of());
        var sorted = new Input(List.of(first, second), List.of(1L, 2L), List.of(), List.of());
        assertEquals(planner.plan(sorted, Mode.ASSIGN), planner.plan(input, Mode.ASSIGN));
    }

    @Test
    void noClientsOrNoSlotsProducesNoAssignments() {
        assertTrue(planner.plan(new Input(List.of(), List.of(1L), List.of(), List.of()),
                Mode.ASSIGN).isEmpty());
        assertTrue(planner.plan(new Input(List.of(first), List.of(), List.of(), List.of()),
                Mode.ASSIGN).isEmpty());
    }

    @Test
    void matchingAgreesWithExhaustiveSearchOnSmallGraphs() {
        var random = new Random(7);
        for (int trial = 0; trial < 500; trial++) {
            int[][] costs = new int[4][4];
            var matching = new Matching(4, 4);
            for (int client = 0; client < 4; client++) {
                for (int slot = 0; slot < 4; slot++) {
                    int penalty = random.nextInt(4) - 1;
                    costs[client][slot] = penalty;
                    if (penalty >= 0) {
                        matching.allow(client, slot, penalty);
                    }
                }
            }
            int[] owners = matching.solve();
            int score = 0;
            boolean[] seen = new boolean[4];
            for (int slot = 0; slot < 4; slot++) {
                int client = owners[slot];
                if (client >= 0) {
                    assertFalse(seen[client]);
                    seen[client] = true;
                    assertTrue(costs[client][slot] >= 0);
                    score += 10 - costs[client][slot];
                }
            }
            assertEquals(bestScore(costs, 0, new boolean[4]), score, "trial " + trial);
        }
    }

    // A gain of 10 for one assignment outweighs all four penalties combined.
    private int bestScore(int[][] costs, int client, boolean[] used) {
        if (client == costs.length) {
            return 0;
        }
        int best = bestScore(costs, client + 1, used);
        for (int slot = 0; slot < used.length; slot++) {
            if (!used[slot] && costs[client][slot] >= 0) {
                used[slot] = true;
                int score = 10 - costs[client][slot] + bestScore(costs, client + 1, used);
                best = Math.max(best, score);
                used[slot] = false;
            }
        }
        return best;
    }
}
