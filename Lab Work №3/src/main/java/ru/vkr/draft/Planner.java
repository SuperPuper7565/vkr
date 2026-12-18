package ru.vkr.draft;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import static ru.vkr.draft.Model.*;

public class Planner {
    public List<Entry> plan(Input input, Mode mode) {
        var slots = input.slots().stream()
                .filter(slot -> available(slot, null, input.busy()))
                .sorted(Comparator.comparing(Slot::start).thenComparingLong(Slot::id))
                .toList();
        return switch (mode) {
            case FREE -> slots.stream().map(slot -> new Entry(slot, null)).toList();
            case ASSIGN -> assign(input, slots);
        };
    }

    private boolean available(Slot slot, Long clientId, List<Busy> busy) {
        return busy.stream().noneMatch(period ->
                Objects.equals(clientId, period.clientId())
                        && slot.start().isBefore(period.end())
                        && period.start().isBefore(slot.end()));
    }

    private List<Entry> assign(Input input, List<Slot> slots) {
        var clients = input.clients().stream().distinct().sorted().toList();
        var preferences = new HashSet<>(input.preferences());
        var matching = new Matching(clients.size(), slots.size());
        for (int i = 0; i < clients.size(); i++) {
            long client = clients.get(i);
            for (int j = 0; j < slots.size(); j++) {
                Slot slot = slots.get(j);
                if (available(slot, client, input.busy())) {
                    boolean preferred = preferences.contains(new Preference(client, slot.id()));
                    int cost = (slot.preferred() ? 0 : 1) + (preferred ? 0 : 1);
                    matching.allow(i, j, cost);
                }
            }
        }

        int[] owners = matching.solve();
        var entries = new ArrayList<Entry>();
        for (int j = 0; j < slots.size(); j++) {
            if (owners[j] >= 0) {
                entries.add(new Entry(slots.get(j), clients.get(owners[j])));
            }
        }
        return List.copyOf(entries);
    }
}
