package dev.streammoney;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.gui.GuiGraphics;

/** Payment popups, in three sizes depending on the amount. */
final class Alerts {
    private record Alert(String player, long amount) {}

    private static final Deque<Alert> queue = new ArrayDeque<>();
    private static Alert current;
    private static long startedAt;
    private static int cue;

    static void add(String player, long amount) { queue.add(new Alert(player, amount)); }

    static void clear() { queue.clear(); current = null; }

    static int tier(long amount) { return amount >= 10_000_000L ? 2 : amount >= 1_000_000L ? 1 : 0; }

    /** top is where the auction card ends, or -1 when there is none. */
    static void render(GuiGraphics g, boolean auctionShowing) {
        long now = Clock.now();
        if (current != null) {
            int extra = tier(current.amount()) == 2 && !auctionShowing ? 2 : 0;
            float length = StreamMoney.config.alertSeconds + extra;
            if (queue.size() > 2) length *= 0.6f; // don't fall behind
            if (now - startedAt > length * 1000) current = null;
        }
        if (current == null) {
            current = queue.poll();
            if (current == null) return;
            startedAt = now;
            cue = 0;
        }
        float age = (now - startedAt) / 1000f;
        float length = StreamMoney.config.alertSeconds + (tier(current.amount()) == 2 && !auctionShowing ? 2 : 0);
        if (queue.size() > 2) length *= 0.6f;
        float out = Draw.clamp((length - age) / 0.45f); // 1 while showing, falls to 0 at the end
        if (tier(current.amount()) == 2 && !auctionShowing) huge(g, age, out);
        else card(g, age, out, auctionShowing);
    }

    private static boolean due(float age, int step, float at) {
        if (cue == step && age >= at) {
            cue++;
            return true;
        }
        return false;
    }

    private static void card(GuiGraphics g, float age, float out, boolean auctionShowing) {
        int tier = tier(current.amount());
        if (due(age, 0, 0)) { Sounds.coin(1f); Sounds.bell(1.2f); }
        if (tier > 0 && due(age, 1, 0.25f)) Sounds.levelUp();

        String name = current.player();
        String amount = Money.format((long) (current.amount() * (double) Draw.easeOut(age / 1.1f)));
        String full = Money.format(current.amount());
        int textWidth = Math.max(Draw.width(name, 1.2f, true), Draw.width("sent you money", 1f, false));
        int w = Math.max(190, 58 + textWidth + 14 + Draw.width(full, 2f, true));
        int h = 42;
        int accent = tier == 0 ? Draw.CYAN : tier == 1 ? Draw.GOLD : Draw.PURPLE;

        boolean bottom = StreamMoney.config.alertsAtBottom || auctionShowing && StreamMoney.config.cardSide == 1;
        float rest = bottom ? g.guiHeight() - h - 44 : 14;
        float from = bottom ? g.guiHeight() + 10 : -h - 12;
        float shown = age < 1 ? Draw.easeBack(age / 0.55f) : 1;
        shown *= Draw.easeOut(out);
        float x = (g.guiWidth() - w) / 2f;
        float y = from + (rest - from) * shown;

        Draw.push(g, x, y, 1);
        Fx.coins(g, (int) startedAt, tier == 0 ? 12 : 34, age - 0.15f, w - 30, h / 2f);
        if (tier > 0) Fx.coins(g, (int) startedAt + 7, 24, age - 0.9f, 20, h / 2f);
        Draw.glow(g, 0, 0, w, h, 10, accent, tier == 0 ? 0.8f : 1.4f + (float) Math.sin(age * 6) * 0.4f);
        Draw.panel(g, 0, 0, w, h, 10, Draw.BG, Draw.alpha(accent, 0.9f));
        Draw.round(g, 6, 6, 30, 30, 6, Draw.alpha(accent, 0.35f));
        Draw.head(g, name, 9, 9, 24);
        Draw.str(g, name, 43, 9, 1.2f, Draw.WHITE, true);
        Draw.str(g, "sent you money", 43, 25, Draw.MUTED);
        float pop = 1 + 0.35f * Draw.clamp(1 - Math.abs(age - 1.15f) * 5);
        float aw = Draw.width(amount, 2f * pop, true);
        Draw.str(g, amount, w - 10 - aw, h / 2f - 7 * pop, 2f * pop, tier == 0 ? Draw.GREEN : Draw.GOLD, true);
        // shine sweeping across
        float sweep = (age - 0.4f) * 1.3f;
        if (sweep > 0 && sweep < 1) {
            int sx = (int) (sweep * (w - 20));
            for (int i = 0; i < 12; i++) {
                g.fill(sx + i, 1, sx + i + 1, h - 1, Draw.alpha(0x40FFFFFF, 1 - Math.abs(i - 6) / 6f));
            }
        }
        float left = Draw.clamp(1 - age / Math.max(1, StreamMoney.config.alertSeconds));
        Draw.round(g, 10, h - 4, (int) ((w - 20) * left), 2, 1, accent);
        Draw.pop(g);
    }

    private static void huge(GuiGraphics g, float age, float out) {
        if (due(age, 0, 0)) { Sounds.fanfare(); Sounds.coin(0.8f); }
        if (due(age, 1, 0.5f)) Sounds.boom();
        if (due(age, 2, 1.5f)) Sounds.boom();
        if (due(age, 3, 2.6f)) Sounds.boom();

        int W = g.guiWidth(), H = g.guiHeight();
        float cx = W / 2f, cy = H * 0.36f;
        float in = Draw.easeBack(age / 0.6f) * Draw.easeOut(out);
        // gold light at the top and bottom edges
        g.fillGradient(0, 0, W, H / 4, Draw.alpha(0x66FFB020, out), 0x00FFB020);
        g.fillGradient(0, H * 3 / 4, W, H, 0x00FFB020, Draw.alpha(0x66FFB020, out));
        Fx.rays(g, cx, cy, 190 * in, age * 0.5f, Draw.GOLD);
        Fx.rain(g, (int) startedAt, 190, age, W, H, out);
        Fx.firework(g, 1, age - 0.5f, W * 0.18f, H * 0.3f, Draw.CYAN);
        Fx.firework(g, 2, age - 1.5f, W * 0.82f, H * 0.26f, 0xFFFF6B9A);
        Fx.firework(g, 3, age - 2.6f, W * 0.28f, H * 0.6f, Draw.GREEN);
        Fx.firework(g, 4, age - 3.4f, W * 0.74f, H * 0.58f, Draw.GOLD);

        if (in <= 0.01f) return;
        String name = current.player();
        String amount = Money.format((long) (current.amount() * (double) Draw.easeOut(age / 1.6f)));
        Draw.push(g, cx, cy, in);
        Fx.coins(g, (int) startedAt + 3, 45, age - 0.3f, 0, 30);
        Fx.coins(g, (int) startedAt + 4, 45, age - 1.6f, 0, 30);
        // wavy rainbow title
        String title = "MEGA PAYMENT!";
        float tx = -Draw.width(title, 2f, true) / 2f;
        for (int i = 0; i < title.length(); i++) {
            String c = title.substring(i, i + 1);
            float wave = (float) Math.sin(age * 7 - i * 0.55f) * 2.5f;
            int color = Draw.mix(Draw.GOLD, 0xFFFF5C8A, 0.5f + 0.5f * (float) Math.sin(age * 4 - i * 0.4f));
            Draw.str(g, c, tx, -66 + wave, 2f, color, true);
            tx += Draw.width(c, 2f, true);
        }
        Draw.glow(g, -22, -44, 44, 44, 8, Draw.GOLD, 2.2f);
        Draw.head(g, name, -20, -42, 40);
        Draw.center(g, name + " paid you", 0, 7, 1.4f, Draw.WHITE, true);
        float pulse = 1 + 0.05f * (float) Math.sin(age * 9);
        Draw.center(g, amount, 0, 24, 4f * pulse, Draw.GOLD, true);
        Draw.pop(g);
    }
}
