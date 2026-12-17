package ru.vkr.draft;

import java.time.LocalDate;
import java.util.List;
import static ru.vkr.draft.Model.*;

public interface DraftWriter {
    long save(long specialistId, LocalDate week, Mode mode, List<Entry> entries);
}
