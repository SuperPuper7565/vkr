package ru.vkr.draft;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class Model {
    private Model() {}

    public enum Mode { FREE, ASSIGN }

    public record Slot(long id, LocalDateTime start, LocalDateTime end, boolean preferred) {}
    // A null client identifies an interval blocked for the specialist.
    public record Busy(Long clientId, LocalDateTime start, LocalDateTime end) {}
    public record Preference(long clientId, long slotId) {}
    public record Input(List<Slot> slots, List<Long> clients,
                        List<Busy> busy, List<Preference> preferences) {}
    public record Entry(Slot slot, Long clientId) {}
    public record Draft(long id, LocalDate week, Mode mode, List<Entry> entries) {}
}
