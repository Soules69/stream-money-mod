package dev.streammoney;

import java.util.LinkedHashMap;
import java.util.Map;

/** Highest total wins. */
public final class Auction {
    private final long minBid;
    private final Map<String, Long> bids = new LinkedHashMap<>();
    private String top;
    private boolean ended;

    public Auction(long minBid) { this.minBid = minBid; }

    /** Call for every payment received while running; payments add up. */
    public void pay(String player, long amount) {
        if (ended || amount <= 0) return;
        long total = bids.merge(player, amount, Long::sum);
        // on a tie, whoever got there first stays on top
        if (total >= minBid && (top == null || total > bids.get(top))) top = player;
    }

    public String topBidder() { return top; }

    /** Winner, or null if fewer than 2 players bid at least the minimum. */
    public String end() {
        ended = true;
        return bids.values().stream().filter(v -> v >= minBid).count() >= 2 ? top : null;
    }
}
