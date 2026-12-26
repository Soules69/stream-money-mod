package dev.streammoney;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;

/** The floating auction card and the winner celebration. */
final class AuctionHud {
    static final int W = 250, H = 132;

    record Result(Item item, String itemName, String winner, long amount, boolean preview, long at) {}

    static Result result;
    private static boolean resultSound;

    static void show(Result r) {
        result = r;
        resultSound = false;
    }

    static boolean showing() { return StreamMoney.run != null || result != null; }

    static void render(GuiGraphics g) {
        if (StreamMoney.run != null) card(g, StreamMoney.run);
        else if (result != null) celebration(g, result);
    }

    private static void card(GuiGraphics g, AuctionRun run) {
        long now = Clock.now();
        float age = (now - run.startedAt) / 1000f;
        float t = Clock.seconds();
        float leftMs = Math.max(0, run.endsAt - now);
        int secondsLeft = (int) Math.ceil(leftMs / 1000f);
        boolean last = secondsLeft <= 10 && secondsLeft > 0;
        if (last && run.lastTick != secondsLeft) {
            run.lastTick = secondsLeft;
            Sounds.tick(secondsLeft);
        }
        float sinceBid = run.bidAt == 0 ? 99 : (now - run.bidAt) / 1000f;

        float scale = StreamMoney.config.cardSize / 100f;
        scale = Math.min(scale, Math.min((g.guiWidth() - 12f) / W, (g.guiHeight() - 12f) / H));
        float bump = 1 + 0.07f * Draw.clamp(1 - sinceBid * 3);
        float in = Draw.easeBack(age / 0.7f);
        float s = scale * bump;
        int side = StreamMoney.config.cardSide;
        float x = side == 0 ? 8 : side == 2 ? g.guiWidth() - W * scale - 8 : (g.guiWidth() - W * scale) / 2f;
        float y = side == 1 ? 8 : (g.guiHeight() - H * scale) / 2f - 10;
        x -= W * (s - scale) / 2f;
        y -= H * (s - scale) / 2f;
        // floating, plus a shake in the last seconds
        x += (float) Math.sin(t * 0.9f) * 1.5f + (last ? (float) Math.sin(t * 40) * 0.8f : 0);
        y += (float) Math.sin(t * 1.7f) * 3f - (1 - in) * (H + 30);

        int accent = run.preview ? Draw.CYAN : Draw.GOLD;
        if (last) accent = Draw.mix(accent, Draw.RED, 0.5f + 0.5f * (float) Math.sin(t * 8));

        Draw.push(g, x, y, s);
        Draw.round(g, 4, 7, W, H, 12, 0x50000000); // drop shadow
        Draw.glow(g, 0, 0, W, H, 12, accent, 1.2f + (sinceBid < 1 ? (1 - sinceBid) * 2 : 0));
        Draw.panel(g, 0, 0, W, H, 12, Draw.BG, Draw.alpha(accent, 0.9f));

        if (sinceBid < 1.8f) Fx.coins(g, (int) run.bidAt, 22, sinceBid, rx + 30, 46);
        // header
        Draw.round(g, 4, 4, W - 8, 16, 8, Draw.PANEL_LIGHT);
        float blink = 0.55f + 0.45f * (float) Math.sin(t * 5);
        Draw.round(g, 10, 9, 6, 6, 3, Draw.alpha(run.preview ? Draw.CYAN : Draw.RED, blink));
        String header = run.preview ? "PREVIEW - NOT REAL" : "LIVE AUCTION";
        Draw.str(g, header, 20, 8, 1f, accent, true);
        int room = W - 36 - Draw.width(header, 1f, true);
        String item = Draw.fit(run.itemName, room);
        Draw.str(g, item, W - 10 - Draw.width(item, 1f, false), 8, Draw.WHITE);

        // left: ring and timer (the block itself is drawn after the pose is popped)
        float fraction = leftMs / (run.endsAt - run.startedAt);
        int ringColor = fraction > 0.5f ? Draw.GREEN : fraction > 0.2f ? Draw.GOLD : Draw.RED;
        Draw.round(g, 17, 28, 56, 56, 28, 0xFF141730);
        Fx.ring(g, 45, 56, 34, fraction, ringColor);
        String time = secondsLeft / 60 + ":" + String.format("%02d", secondsLeft % 60);
        float pulse = last ? 1 + 0.25f * Draw.clamp((leftMs / 1000f) % 1f) : 1;
        Draw.center(g, time, 45, 95 - 7 * pulse, 1.8f * pulse, last ? Draw.RED : Draw.WHITE, true);

        // right: top bid and the chasers
        int rx = 92, rw = W - rx - 8;
        List<Auction.Bid> ranking = run.auction.ranking();
        Draw.str(g, "TOP BID", rx, 25, 1f, Draw.MUTED, true);
        String min = "min " + Money.format(run.minBid);
        Draw.str(g, min, W - 10 - Draw.width(min, 1f, false), 25, Draw.MUTED);
        String amount = ranking.isEmpty() ? "$0" : Money.format(run.shownAmount());
        int gold = sinceBid < 0.8f ? Draw.mix(Draw.WHITE, Draw.GOLD, sinceBid / 0.8f) : Draw.GOLD;
        Draw.str(g, amount, rx, 36, 2.4f, gold, true);

        if (ranking.isEmpty()) {
            Draw.str(g, "Waiting for the first bid..", rx, 60, Draw.alpha(Draw.WHITE, 0.6f + 0.4f * blink));
        } else {
            for (int i = 0; i < Math.min(3, ranking.size()); i++) {
                Auction.Bid bid = ranking.get(i);
                int ry = 58 + i * 12;
                float slide = i == 0 && sinceBid < 0.4f ? (1 - Draw.easeOut(sinceBid / 0.4f)) * 30 : 0;
                Draw.round(g, rx + (int) slide, ry, rw, 11, 4, i == 0 ? Draw.alpha(Draw.GOLD, 0.22f) : Draw.PANEL);
                Draw.head(g, bid.player(), rx + 2 + (int) slide, ry + 1, 9);
                String value = Money.format(bid.total());
                int vw = Draw.width(value, 1f, false);
                Draw.str(g, Draw.fit(bid.player(), rw - vw - 22), rx + 15 + slide, ry + 2, i == 0 ? Draw.WHITE : Draw.MUTED);
                Draw.str(g, value, rx + rw - 4 - vw + slide, ry + 2, i == 0 ? Draw.GOLD : Draw.MUTED);
            }
        }
        boolean enough = ranking.size() >= 2;
        String need = enough ? ranking.size() + " bidders" : "Bidders " + ranking.size() + "/2";
        Draw.str(g, need, rx, 96, enough ? Draw.GREEN : Draw.RED);
        String worth = "worth " + Money.format(run.worth);
        Draw.str(g, worth, W - 10 - Draw.width(worth, 1f, false), 96, Draw.CYAN);

        // footer: how to take part
        Draw.round(g, 4, 108, W - 8, 20, 8, Draw.alpha(accent, 0.18f));
        String me = Minecraft.getInstance().getGameProfile().name();
        String how = run.preview ? "These bids are made up" : "/pay " + me + " <amount> to bid";
        Draw.center(g, how, W / 2f, 110, 1f, Draw.WHITE, true);
        Draw.center(g, "Highest wins - others get paid back", W / 2f, 120, 0.75f, Draw.MUTED, false);

        if (sinceBid < 1.6f) {
            float ribbon = Draw.easeBack(sinceBid / 0.35f) * Draw.clamp((1.6f - sinceBid) * 4);
            Draw.push(g, W / 2f, H + 9, ribbon);
            Draw.round(g, -58, -8, 116, 16, 8, Draw.GOLD);
            Draw.center(g, "NEW TOP BID!", 0, -4, 1f, 0xFF3A2500, true);
            Draw.pop(g);
        }
        Draw.pop(g);

        SpinItem.draw(g, run.item, x + 45 * s, y + 56 * s, 30 * s);
    }

    private static void celebration(GuiGraphics g, Result r) {
        float age = (Clock.now() - r.at()) / 1000f;
        float length = r.winner() == null ? 4.5f : 9f;
        if (age > length) {
            result = null;
            return;
        }
        float out = Draw.clamp((length - age) / 0.5f);
        if (!resultSound) {
            resultSound = true;
            if (r.winner() == null) Sounds.bell(0.6f);
            else { Sounds.fanfare(); Sounds.boom(); }
        }
        int W = g.guiWidth(), H = g.guiHeight();
        float cx = W / 2f, cy = H * 0.52f;
        float in = Draw.easeBack(age / 0.6f) * Draw.easeOut(out) * Math.min(1f, H / 240f);
        if (in <= 0.01f) return;

        if (r.winner() == null) {
            Draw.push(g, cx, cy, in);
            Draw.panel(g, -110, -32, 220, 64, 12, Draw.BG, Draw.RED);
            Draw.center(g, "NO SALE", 0, -22, 2.4f, Draw.RED, true);
            Draw.center(g, "Fewer than 2 bidders", 0, 6, 1f, Draw.WHITE, false);
            Draw.center(g, "Pay back anyone who bid", 0, 18, 1f, Draw.MUTED, false);
            Draw.pop(g);
            return;
        }

        g.fill(0, 0, W, H, Draw.alpha(0x70050614, out));
        Fx.rays(g, cx, cy - 34, 210 * in, age * 0.45f, Draw.GOLD);
        Fx.rain(g, (int) r.at(), 220, age, W, H, out);
        Fx.firework(g, 11, age - 0.3f, W * 0.2f, H * 0.28f, Draw.GOLD);
        Fx.firework(g, 12, age - 1.2f, W * 0.8f, H * 0.32f, Draw.CYAN);
        Fx.firework(g, 13, age - 2.3f, W * 0.25f, H * 0.7f, 0xFFFF6B9A);
        Fx.firework(g, 14, age - 3.5f, W * 0.76f, H * 0.68f, Draw.GREEN);

        Draw.push(g, cx, cy, in);
        Fx.coins(g, (int) r.at() + 1, 40, age - 0.45f, 0, -20);
        // "SOLD!" stamps in from large to normal
        float stamp = 3.2f + 5f * (1 - Draw.easeOut(age / 0.45f));
        Draw.center(g, "SOLD!", 0, -100, stamp, Draw.GOLD, true);
        Draw.panel(g, -120, 4, 240, 66, 12, Draw.BG, Draw.GOLD);
        Draw.head(g, r.winner(), -110, 14, 30);
        Draw.str(g, Draw.fit(r.winner(), 130), -72, 15, 1.4f, Draw.WHITE, true);
        Draw.str(g, "wins the auction for " + Money.format(r.amount()), -72, 31, Draw.MUTED);
        Draw.center(g, r.itemName(), 0, 53, 1.2f, Draw.GOLD, true);
        if (r.preview()) Draw.center(g, "PREVIEW - NOT REAL", 0, 76, 1f, Draw.CYAN, true);
        Draw.pop(g);

        SpinItem.draw(g, r.item(), cx, cy - 34 * in, 36 * in);
    }
}
