package ru.vkr.draft;

import java.util.ArrayDeque;
import java.util.Arrays;

/** Minimum-cost maximum bipartite matching. Each client and slot has capacity one. */
final class Matching {
    private static final int NONE = -1;
    private static final int INF = Integer.MAX_VALUE;
    private final int[][] cost;
    private final int[] owner;
    private final int[] assigned;

    Matching(int clients, int slots) {
        cost = new int[clients][slots];
        for (int[] row : cost) {
            Arrays.fill(row, INF);
        }
        owner = new int[slots];
        assigned = new int[clients];
        Arrays.fill(owner, NONE);
        Arrays.fill(assigned, NONE);
    }

    void allow(int client, int slot, int penalty) {
        cost[client][slot] = penalty;
    }

    int[] solve() {
        int[] previousClient = new int[owner.length];
        int slot;
        while ((slot = cheapestAugmentingPath(previousClient)) != NONE) {
            // Walk backwards, moving each client to its new slot.
            while (slot != NONE) {
                int client = previousClient[slot];
                int oldSlot = assigned[client];
                owner[slot] = client;
                assigned[client] = slot;
                slot = oldSlot;
            }
        }
        return owner;
    }

    private int cheapestAugmentingPath(int[] previousClient) {
        int[] distance = new int[owner.length];
        Arrays.fill(distance, INF);
        var queue = new ArrayDeque<Integer>();
        for (int client = 0; client < assigned.length; client++) {
            if (assigned[client] == NONE) {
                queue.add(client);
            }
        }

        // Bellman-Ford with a queue. Reversing an assignment refunds its penalty.
        while (!queue.isEmpty()) {
            int client = queue.remove();
            int oldSlot = assigned[client];
            int base = oldSlot == NONE ? 0 : distance[oldSlot] - cost[client][oldSlot];
            for (int slot = 0; slot < owner.length; slot++) {
                int penalty = cost[client][slot];
                if (penalty == INF || base + penalty >= distance[slot]) {
                    continue;
                }
                distance[slot] = base + penalty;
                previousClient[slot] = client;
                if (owner[slot] != NONE) {
                    queue.add(owner[slot]);
                }
            }
        }

        int best = NONE;
        for (int slot = 0; slot < owner.length; slot++) {
            if (owner[slot] == NONE && distance[slot] < (best == NONE ? INF : distance[best])) {
                best = slot;
            }
        }
        return best;
    }
}
