package dev.streammoney;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Payments received since the game was started. */
public final class Stats {
    public record Entry(String player, long amount) {}

    private final List<Entry> payments = new ArrayList<>();
    private final Map<String, Long> totals = new LinkedHashMap<>();
    private long total;

    public void add(String player, long amount) {
        payments.add(new Entry(player, amount));
        totals.merge(player, amount, Long::sum);
        total += amount;
    }

    public long total() { return total; }

    public int count() { return payments.size(); }

    /** Newest first. */
    public List<Entry> recent(int n) {
        List<Entry> out = new ArrayList<>();
        for (int i = payments.size() - 1; i >= 0 && out.size() < n; i--) out.add(payments.get(i));
        return out;
    }

    public List<Entry> top(int n) {
        return totals.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(n).map(e -> new Entry(e.getKey(), e.getValue())).toList();
    }
}
