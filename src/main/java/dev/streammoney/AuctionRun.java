package dev.streammoney;

import net.minecraft.world.item.Item;

/** One auction on screen. A preview uses made-up bids and ignores real payments. */
final class AuctionRun {
    final Auction auction;
    final Item item;
    final String itemName;
    final long worth, minBid, startedAt, endsAt;
    final boolean preview;

    /** For animation: when the top bid last changed and what the number showed before. */
    long bidAt, fromAmount;
    long lastTick = -1;
    int demoStep;

    AuctionRun(Item item, long worth, long minBid, long durationMs, boolean preview) {
        this.auction = new Auction(minBid);
        this.item = item;
        this.itemName = item.getDefaultInstance().getHoverName().getString();
        this.worth = worth;
        this.minBid = minBid;
        this.startedAt = Clock.now();
        this.endsAt = startedAt + durationMs;
        this.preview = preview;
    }

    void bid(String player, long amount) {
        long before = shownAmount();
        if (auction.pay(player, amount)) {
            fromAmount = before;
            bidAt = Clock.now();
            Sounds.bid();
        }
    }

    /** Counts up towards the top bid. */
    long shownAmount() {
        float t = Draw.easeOut((Clock.now() - bidAt) / 800f);
        return fromAmount + (long) ((auction.topAmount() - fromAmount) * (double) t);
    }
}
