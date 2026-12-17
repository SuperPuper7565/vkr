package ru.vkr.draft;

import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import static ru.vkr.draft.Model.*;

@Service
public class DraftService {
    private final DraftReader reader;
    private final DraftWriter writer;
    private final Planner planner;

    public DraftService(DraftReader reader, DraftWriter writer, Planner planner) {
        this.reader = reader;
        this.writer = writer;
        this.planner = planner;
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public Draft generate(long specialistId, LocalDate week, Mode mode) {
        var input = reader.load(specialistId, week);
        var entries = planner.plan(input, mode);
        long id = writer.save(specialistId, week, mode, entries);
        return new Draft(id, week, mode, entries);
    }
}
