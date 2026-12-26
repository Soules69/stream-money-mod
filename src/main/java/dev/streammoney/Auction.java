package dev.streammoney;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Highest total wins. Payments from the same player add up. */
public final class Auction {
    public record Bid(String player, long total) {}

    private final long minBid;
    private final Map<String, Long> bids = new LinkedHashMap<>();
    private String top;
    private boolean ended;

    public Auction(long minBid) { this.minBid = minBid; }

    /** Call for every payment received while running. Returns true if the top bid changed. */
    public boolean pay(String player, long amount) {
        if (ended || amount <= 0) return false;
        long total = bids.merge(player, amount, Long::sum);
        // on a tie, whoever got there first stays on top
        if (total >= minBid && (top == null || player.equals(top) || total > bids.get(top))) {
            top = player;
            return true;
        }
        return false;
    }

    public String topBidder() { return top; }

    public long topAmount() { return top == null ? 0 : bids.get(top); }

    /** Bidders who reached the minimum, highest first, the leader always first. */
    public List<Bid> ranking() {
        List<Bid> out = new ArrayList<>();
        bids.forEach((p, v) -> { if (v >= minBid) out.add(new Bid(p, v)); });
        out.sort((a, b) -> a.total() != b.total() ? Long.compare(b.total(), a.total())
                : a.player().equals(top) ? -1 : b.player().equals(top) ? 1 : 0);
        return out;
    }

    /** Winner, or null if fewer than 2 players bid at least the minimum. */
    public String end() {
        ended = true;
        return ranking().size() >= 2 ? top : null;
    }
}
