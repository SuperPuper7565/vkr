package ru.vkr.draft;

import java.time.LocalDate;

public interface DraftReader {
    Model.Input load(long specialistId, LocalDate week);
}
