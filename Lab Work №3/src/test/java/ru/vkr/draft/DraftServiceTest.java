package ru.vkr.draft;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static ru.vkr.draft.Model.*;

class DraftServiceTest {
    @Test
    void returnsTheSavedDraftIncludingItsGeneratedId() {
        var monday = LocalDate.of(2027, 1, 11);
        var slot = new Slot(101, monday.atTime(10, 0), monday.atTime(11, 0), false);
        DraftReader source = (owner, week) -> {
            assertEquals(1, owner);
            assertEquals(monday, week);
            return new Input(List.of(slot), List.of(12L), List.of(), List.of());
        };
        var saved = new AtomicReference<Draft>();
        DraftWriter sink = (owner, week, mode, entries) -> {
            assertEquals(1, owner);
            saved.set(new Draft(42, week, mode, entries));
            return 42;
        };
        var service = new DraftService(source, sink, new Planner());
        var result = service.generate(1, monday, Mode.ASSIGN);
        assertEquals(new Draft(42, monday, Mode.ASSIGN, List.of(new Entry(slot, 12L))), result);
        assertEquals(saved.get(), result);
    }
}
