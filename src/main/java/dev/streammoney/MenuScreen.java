package dev.streammoney;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import org.lwjgl.glfw.GLFW;

/** The one menu: everything is drawn by hand on a 420x250 canvas that is scaled to fit the screen. */
final class MenuScreen extends Screen {
    enum Tab {
        HOME("Home", Items.EMERALD), AUCTION("Auction", Items.GOLD_BLOCK), ALERTS("Alerts", Items.BELL),
        SUPPORTERS("Supporters", Items.DIAMOND), PACKS("Resource Packs", Items.PAINTING), SETTINGS("Settings", Items.COMPARATOR);

        final String label;
        final Item icon;

        Tab(String label, Item icon) {
            this.label = label;
            this.icon = icon;
        }
    }

    private static final int W = 420, H = 250, SIDE = 104, CX = SIDE + 10, CW = W - CX - 10;
    private static final int COLS = 9, CELL = 20;

    private record Hit(int x, int y, int w, int h, Runnable action) {}

    private static final class Field {
        String text;
        final String hint;
        final int max;

        Field(String text, String hint, int max) {
            this.text = text;
            this.hint = hint;
            this.max = max;
        }
    }

    private static Tab tab = Tab.HOME;
    private static Item selected;
    private static boolean mineOnly;

    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, Float> hover = new HashMap<>();
    private final long openedAt = Clock.now();
    private long tabAt = Clock.now(), lastFrame = Clock.now();
    private float scale = 1, originX, originY, frame;
    private float mx, my;
    private float navY = -1, scroll, scrollTarget;

    private final Field search = new Field("", "Search any block..", 30);
    private final Field worth = new Field("", "e.g. 10m", 14);
    private final Field minBid = new Field("", "e.g. 1m", 14);
    private final Field confirmAt = new Field(Money.format(StreamMoney.config.confirmAt).substring(1), "50m", 14);
    private final Field minAlert = new Field(Money.format(StreamMoney.config.minAlert).substring(1), "0", 14);
    private Field focused;

    private int minutes = 2;
    private String status = "";
    private List<Item> blocks;
    private List<String> packPicks;

    MenuScreen() {
        super(Component.literal("Stream Money"));
    }

    void show(Tab t) {
        tab = t;
        tabAt = Clock.now();
        focused = null;
        scroll = scrollTarget = 0;
        status = "";
    }

    void select(Item item) { selected = item; }

    void fill(String search, String worth, String min) {
        this.search.text = search;
        this.worth.text = worth;
        this.minBid.text = min;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        float in = Draw.clamp((Clock.now() - openedAt) / 250f);
        g.fillGradient(0, 0, width, height, Draw.alpha(0x90050614, in), Draw.alpha(0xC0100A20, in));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        long now = Clock.now();
        frame = Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        hits.clear();

        float open = Draw.easeBack((now - openedAt) / 320f);
        float fit = Math.min(1.6f, Math.min((width - 16f) / W, (height - 16f) / H));
        scale = fit * (0.85f + 0.15f * open);
        originX = (width - W * scale) / 2;
        originY = (height - H * scale) / 2 + (1 - open) * 20;
        mx = (mouseX - originX) / scale;
        my = (mouseY - originY) / scale;

        Draw.push(g, originX, originY, scale);
        Draw.glow(g, 0, 0, W, H, 14, Draw.ORANGE, 1.4f);
        Draw.panel(g, 0, 0, W, H, 14, Draw.BG, 0xFF3A3F6B);
        sidebar(g);

        float in = Draw.easeOut((now - tabAt) / 260f);
        g.pose().pushMatrix();
        g.pose().translate(0, (1 - in) * 10);
        Item spin = null;
        switch (tab) {
            case HOME -> home(g);
            case AUCTION -> spin = auction(g);
            case ALERTS -> alerts(g);
            case SUPPORTERS -> supporters(g);
            case PACKS -> packs(g);
            case SETTINGS -> settings(g);
        }
        g.pose().popMatrix();
        Draw.pop(g);

        if (spin != null) SpinItem.draw(g, spin, originX + 364 * scale, originY + 66 * scale, 28 * scale);
        // test popups appear on top of the menu
        g.nextStratum();
        Alerts.render(g, false);
    }

    // ---------- widgets ----------

    private boolean over(int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    private float hoverOf(String id, boolean isOver) {
        float v = hover.getOrDefault(id, 0f);
        v += ((isOver ? 1 : 0) - v) * Math.min(1, frame * 14);
        hover.put(id, v);
        return v;
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String label, int color, boolean filled, Runnable action) {
        float a = hoverOf(tab + label + x + "," + y, over(x, y, w, h));
        int lift = Math.round(a);
        if (a > 0.05f) Draw.glow(g, x, y - lift, w, h, 6, color, a * 1.5f);
        int bg = filled ? Draw.mix(color, Draw.WHITE, a * 0.25f) : Draw.mix(Draw.PANEL_LIGHT, Draw.mix(Draw.PANEL_LIGHT, color, 0.45f), a);
        Draw.round(g, x, y - lift, w, h, 6, bg);
        Draw.center(g, label, x + w / 2f, y - lift + (h - 8) / 2f, 1, filled ? 0xFF161022 : Draw.WHITE, filled);
        hits.add(new Hit(x, y, w, h, action));
    }

    private void chip(GuiGraphics g, int x, int y, int w, String label, boolean on, Runnable action) {
        button(g, x, y, w, 15, label, on ? Draw.GOLD : Draw.CYAN, on, action);
    }

    private void field(GuiGraphics g, Field f, int x, int y, int w) {
        boolean on = focused == f;
        Draw.panel(g, x, y, w, 15, 5, 0xFF0B0D1A, on ? Draw.GOLD : over(x, y, w, 15) ? 0xFF5A619A : 0xFF33385E);
        if (f.text.isEmpty() && !on) Draw.str(g, f.hint, x + 5, y + 4, Draw.alpha(Draw.MUTED, 0.6f));
        String shown = f.text;
        while (!shown.isEmpty() && font.width(shown) > w - 14) shown = shown.substring(1);
        Draw.str(g, shown, x + 5, y + 4, Draw.WHITE);
        if (on && (Clock.now() / 500) % 2 == 0) g.fill(x + 6 + font.width(shown), y + 3, x + 7 + font.width(shown), y + 12, Draw.GOLD);
        hits.add(new Hit(x, y, w, 15, () -> focused = f));
    }

    private void title(GuiGraphics g, String text, String sub) {
        Draw.str(g, text, CX, 10, 1.5f, Draw.WHITE, true);
        Draw.str(g, sub, CX, 25, Draw.MUTED);
    }

    private void sidebar(GuiGraphics g) {
        Draw.round(g, 5, 5, SIDE - 5, H - 10, 10, Draw.PANEL);
        Draw.str(g, "STREAM", 14, 13, 1.3f, Draw.GOLD, true);
        Draw.str(g, "MONEY", 14, 25, 1.3f, Draw.ORANGE, true);
        int top = 44, step = 26;
        float target = top + tab.ordinal() * step;
        navY = navY < 0 ? target : navY + (target - navY) * Math.min(1, frame * 16);
        Draw.round(g, 9, (int) navY, SIDE - 13, 23, 7, Draw.alpha(Draw.GOLD, 0.22f));
        Draw.round(g, 9, (int) navY + 4, 3, 15, 1, Draw.GOLD);
        for (Tab t : Tab.values()) {
            int y = top + t.ordinal() * step;
            float a = hoverOf("nav" + t, over(9, y, SIDE - 13, 23));
            g.renderItem(t.icon.getDefaultInstance(), 15 + Math.round(a * 2), y + 4);
            String label = t == Tab.PACKS ? "Packs" : t.label;
            Draw.str(g, label, 36 + a * 2, y + 8, Draw.mix(t == tab ? Draw.WHITE : Draw.MUTED, Draw.WHITE, a));
            hits.add(new Hit(9, y, SIDE - 13, 23, () -> show(t)));
        }
        Draw.center(g, "Right Shift closes", 5 + (SIDE - 5) / 2f, H - 18, 0.75f, Draw.MUTED, false);
    }

    // ---------- sections ----------

    private void stat(GuiGraphics g, int x, int y, int w, String label, String value, int color) {
        Draw.round(g, x, y, w, 36, 8, Draw.PANEL);
        Draw.round(g, x + 8, y, w - 16, 2, 1, color);
        Draw.str(g, label, x + 8, y + 8, Draw.MUTED);
        float s = Math.min(1.5f, (w - 14f) / Math.max(1, Draw.width(value, 1, true)));
        Draw.str(g, value, x + 8, y + 20, s, color, true);
    }

    private void home(GuiGraphics g) {
        Stats stats = StreamMoney.stats;
        title(g, "Home", "Everything since you started the game");
        var top = stats.top(1);
        stat(g, CX, 40, 96, "Received", Money.format(stats.total()), Draw.GREEN);
        stat(g, CX + 102, 40, 76, "Payments", "" + stats.count(), Draw.CYAN);
        stat(g, CX + 184, 40, CW - 184, "Top supporter", top.isEmpty() ? "-" : top.get(0).player(), Draw.GOLD);

        Draw.str(g, "Latest payments", CX, 84, 1, Draw.WHITE, true);
        var recent = stats.recent(5);
        if (recent.isEmpty()) Draw.str(g, "Nobody has paid you yet.", CX, 99, Draw.MUTED);
        for (int i = 0; i < recent.size(); i++) row(g, recent.get(i), CX, 96 + i * 17, CW, "");

        button(g, CX, 184, CW / 2 - 4, 20, "Start an auction", Draw.GOLD, true, () -> show(Tab.AUCTION));
        button(g, CX + CW / 2 + 4, 184, CW / 2 - 4, 20, "Test an alert", Draw.CYAN, false,
                () -> Alerts.add("TestPlayer", 2_500_000));
        Draw.round(g, CX, 210, CW, 30, 7, Draw.PANEL);
        Draw.str(g, "Last money message seen in chat", CX + 7, 214, Draw.MUTED);
        String last = StreamMoney.lastMoneyMessage.isEmpty() ? "none yet" : StreamMoney.lastMoneyMessage;
        Draw.str(g, Draw.fit(last, CW - 14), CX + 7, 227, Draw.WHITE);
    }

    private void row(GuiGraphics g, Stats.Entry e, int x, int y, int w, String rank) {
        Draw.round(g, x, y, w, 15, 5, Draw.PANEL);
        int left = x + 5;
        if (!rank.isEmpty()) {
            Draw.str(g, rank, left, y + 4, 1, Draw.GOLD, true);
            left += 20;
        }
        Draw.head(g, e.player(), left, y + 2, 11);
        Draw.str(g, e.player(), left + 16, y + 4, Draw.WHITE);
        String v = Money.format(e.amount());
        Draw.str(g, v, x + w - 6 - Draw.width(v, 1, true), y + 4, 1, Draw.GREEN, true);
    }

    private List<Item> blocks() {
        if (blocks == null) {
            blocks = new ArrayList<>();
            for (Block block : BuiltInRegistries.BLOCK) {
                Item item = block.asItem();
                if (item != Items.AIR && !blocks.contains(item)) blocks.add(item);
            }
        }
        return blocks;
    }

    private boolean has(Item item) {
        return minecraft.player != null && minecraft.player.getInventory().hasAnyMatching(s -> s.is(item));
    }

    private static String name(Item item) { return item.getDefaultInstance().getHoverName().getString(); }

    /** Returns the block to draw spinning, if any. */
    private Item auction(GuiGraphics g) {
        AuctionRun run = StreamMoney.run;
        if (run != null) {
            title(g, "Auction", run.preview ? "A preview is running" : "Your auction is live");
            Draw.round(g, CX, 42, CW, 90, 10, Draw.PANEL);
            g.renderItem(run.item.getDefaultInstance(), CX + 12, 54);
            Draw.str(g, run.itemName, CX + 36, 58, Draw.WHITE);
            Draw.str(g, "Top bid: " + Money.format(run.auction.topAmount())
                    + (run.auction.topBidder() == null ? "" : " by " + run.auction.topBidder()), CX + 12, 78, Draw.GOLD);
            long left = Math.max(0, run.endsAt - Clock.now()) / 1000;
            Draw.str(g, "Time left: " + left / 60 + ":" + String.format("%02d", left % 60), CX + 12, 92, Draw.CYAN);
            Draw.str(g, "Ending early or cancelling: pay back the bidders.", CX + 12, 112, Draw.MUTED);
            button(g, CX, 142, CW / 2 - 4, 22, "End now", Draw.GOLD, true, () -> {
                StreamMoney.finishAuction();
                onClose();
            });
            button(g, CX + CW / 2 + 4, 142, CW / 2 - 4, 22, "Cancel auction", Draw.RED, false, StreamMoney::cancelAuction);
            return null;
        }

        title(g, "Auction", "Pick any block, then start");
        field(g, search, CX, 37, 128);
        chip(g, CX + 133, 37, 28, "All", !mineOnly, () -> { mineOnly = false; scrollTarget = 0; });
        chip(g, CX + 163, 37, 32, "Mine", mineOnly, () -> { mineOnly = true; scrollTarget = 0; });

        String q = search.text.toLowerCase(Locale.ROOT);
        List<Item> list = blocks().stream()
                .filter(i -> (q.isEmpty() || name(i).toLowerCase(Locale.ROOT).contains(q)) && (!mineOnly || has(i)))
                .toList();

        int gx = CX, gy = 57, gw = COLS * CELL, gh = 8 * CELL;
        int rows = (list.size() + COLS - 1) / COLS;
        float maxScroll = Math.max(0, rows * CELL - gh);
        scrollTarget = Math.max(0, Math.min(scrollTarget, maxScroll));
        scroll += (scrollTarget - scroll) * Math.min(1, frame * 18);
        Draw.round(g, gx - 2, gy - 2, gw + 9, gh + 4, 7, Draw.PANEL);
        g.enableScissor(gx, gy, gx + gw, gy + gh);
        Item hovered = null;
        boolean inGrid = over(gx, gy, gw, gh);
        for (int i = (int) (scroll / CELL) * COLS; i < list.size(); i++) {
            int x = gx + i % COLS * CELL;
            int y = gy + i / COLS * CELL - (int) scroll;
            if (y >= gy + gh) break;
            Item item = list.get(i);
            boolean isOver = inGrid && over(x, y, CELL, CELL);
            if (isOver) hovered = item;
            if (item == selected) Draw.panel(g, x + 1, y + 1, CELL - 2, CELL - 2, 4, Draw.alpha(Draw.GOLD, 0.35f), Draw.GOLD);
            else if (isOver) Draw.round(g, x, y, CELL, CELL, 4, Draw.PANEL_LIGHT);
            g.renderItem(item.getDefaultInstance(), x + 2, y + 2);
            if (has(item)) Draw.round(g, x + 14, y + 14, 5, 5, 2, Draw.GREEN);
            if (inGrid) hits.add(new Hit(x, Math.max(y, gy), CELL, Math.min(y + CELL, gy + gh) - Math.max(y, gy), () -> {
                selected = item;
                status = "";
                Sounds.coin(1.5f);
            }));
        }
        g.disableScissor();
        if (maxScroll > 0) {
            int bar = Math.max(12, (int) (gh * gh / (rows * (float) CELL)));
            Draw.round(g, gx + gw + 2, gy + (int) ((gh - bar) * scroll / maxScroll), 3, bar, 1, Draw.GOLD);
        }
        if (list.isEmpty()) Draw.center(g, "No blocks found", gx + gw / 2f, gy + 40, 1, Draw.MUTED, false);
        Draw.str(g, list.size() + " blocks - green dot: you have it", CX, 222, 0.75f, Draw.MUTED, false);

        // right column
        int rx = CX + 202, rw = W - rx - 8;
        Draw.round(g, rx, 37, rw, 60, 8, Draw.PANEL);
        if (selected == null) Draw.center(g, "Pick a block", rx + rw / 2f, 63, 1, Draw.MUTED, false);
        Draw.center(g, selected == null ? "" : Draw.fit(name(selected), rw), rx + rw / 2f, 101, 1, Draw.GOLD, false);
        Draw.str(g, "Worth", rx, 114, Draw.MUTED);
        field(g, worth, rx + 38, 111, rw - 38);
        Draw.str(g, "Min bid", rx, 132, Draw.MUTED);
        field(g, minBid, rx + 38, 129, rw - 38);
        int[] options = {1, 2, 5, 10};
        for (int i = 0; i < options.length; i++) {
            int m = options[i];
            chip(g, rx + i * 24, 148, 22, m + "m", minutes == m, () -> minutes = m);
        }
        button(g, rx, 168, rw, 22, "START AUCTION", Draw.GOLD, true, () -> start(false));
        button(g, rx, 195, rw, 16, "Preview (fake bids)", Draw.CYAN, false, () -> start(true));
        Draw.center(g, status, CX + CW / 2f, 235, 1, Draw.RED, false);

        if (hovered != null) {
            g.nextStratum();
            String n = name(hovered);
            int tw = font.width(n) + 10;
            int tx = (int) Math.min(mx + 8, W - tw - 4), ty = (int) Math.max(4, my - 18);
            Draw.panel(g, tx, ty, tw, 15, 5, 0xFF05060F, Draw.GOLD);
            Draw.str(g, n, tx + 5, ty + 4, Draw.WHITE);
        }
        return selected;
    }

    private void start(boolean preview) {
        Item item = selected;
        long value = Money.parse(worth.text).orElse(0);
        long min = Money.parse(minBid.text).orElse(0);
        if (preview) {
            if (item == null) item = Items.DIAMOND_BLOCK;
            if (value <= 0) value = 10_000_000;
            if (min <= 0) min = 1_000_000;
        } else if (item == null) {
            status = "Pick a block first";
        } else if (!has(item)) {
            status = "You need that block in your inventory";
        } else if (value <= 0 || min <= 0) {
            status = "Enter what it is worth and a minimum bid";
        }
        if (!preview && !status.isEmpty()) return;
        StreamMoney.startAuction(item, value, min, preview ? 45_000 : minutes * 60_000L, preview);
        onClose();
    }

    private void label(GuiGraphics g, String text, int y) { Draw.str(g, text, CX, y + 4, Draw.MUTED); }

    private void alerts(GuiGraphics g) {
        Config c = StreamMoney.config;
        title(g, "Alerts", "What pops up when someone pays you");
        label(g, "Position", 44);
        chip(g, CX + 90, 44, 50, "Top", !c.alertsAtBottom, () -> { c.alertsAtBottom = false; c.save(); });
        chip(g, CX + 144, 44, 50, "Bottom", c.alertsAtBottom, () -> { c.alertsAtBottom = true; c.save(); });
        label(g, "Seconds shown", 66);
        int[] secs = {3, 5, 7, 10};
        for (int i = 0; i < secs.length; i++) {
            int s = secs[i];
            chip(g, CX + 90 + i * 34, 66, 30, s + "s", c.alertSeconds == s, () -> { c.alertSeconds = s; c.save(); });
        }
        label(g, "Volume", 88);
        int[] vols = {0, 25, 50, 75, 100};
        for (int i = 0; i < vols.length; i++) {
            int v = vols[i];
            chip(g, CX + 90 + i * 34, 88, 30, v == 0 ? "Off" : v + "%", c.volume == v, () -> {
                c.volume = v;
                c.save();
                Sounds.coin(1f);
            });
        }
        label(g, "Only show from", 110);
        field(g, minAlert, CX + 90, 110, 80);

        Draw.str(g, "Try them", CX, 140, 1, Draw.WHITE, true);
        button(g, CX, 154, 92, 26, "Small  $250K", Draw.CYAN, false, () -> Alerts.add("TestPlayer", 250_000));
        button(g, CX + 98, 154, 92, 26, "Big  $5M", Draw.GOLD, false, () -> Alerts.add("TestPlayer", 5_000_000));
        button(g, CX + 196, 154, 92, 26, "MEGA  $50M", Draw.PURPLE, false, () -> Alerts.add("TestPlayer", 50_000_000));
        Draw.str(g, "Big from $1M, mega from $10M.", CX, 188, Draw.MUTED);
    }

    private void supporters(GuiGraphics g) {
        Config c = StreamMoney.config;
        title(g, "Supporters", "Who paid you the most this session");
        var top = StreamMoney.stats.top(9);
        if (top.isEmpty()) Draw.str(g, "No supporters yet.", CX, 48, Draw.MUTED);
        for (int i = 0; i < top.size(); i++) row(g, top.get(i), CX, 40 + i * 18, CW, "#" + (i + 1));
        button(g, CX, 214, CW, 22, c.showSupporters ? "Top 3 on screen: ON" : "Top 3 on screen: OFF",
                Draw.GOLD, c.showSupporters, () -> { c.showSupporters = !c.showSupporters; c.save(); });
    }

    private void packs(GuiGraphics g) {
        PackRepository repo = minecraft.getResourcePackRepository();
        if (packPicks == null) {
            repo.reload();
            packPicks = new ArrayList<>(repo.getSelectedIds());
        }
        title(g, "Resource Packs", "Click a pack, then Apply");
        List<Pack> packs = repo.getAvailablePacks().stream().filter(p -> !p.isRequired()).toList();
        int visible = 8;
        scrollTarget = Math.max(0, Math.min(scrollTarget, Math.max(0, packs.size() - visible) * 20));
        int first = Math.round(scrollTarget / 20);
        if (packs.isEmpty()) Draw.str(g, "You have no resource packs yet.", CX, 48, Draw.MUTED);
        for (int i = first; i < packs.size() && i < first + visible; i++) {
            Pack pack = packs.get(i);
            boolean on = packPicks.contains(pack.getId());
            int y = 40 + (i - first) * 20;
            float a = hoverOf("pack" + pack.getId(), over(CX, y, CW, 18));
            Draw.round(g, CX, y, CW, 18, 6, Draw.mix(Draw.PANEL, Draw.PANEL_LIGHT, a));
            Draw.str(g, Draw.fit(pack.getTitle().getString(), CW - 50), CX + 8, y + 5, on ? Draw.WHITE : Draw.MUTED);
            Draw.round(g, CX + CW - 32, y + 4, 24, 10, 5, on ? Draw.GREEN : 0xFF3A3F6B);
            Draw.round(g, CX + CW - (on ? 18 : 31), y + 5, 8, 8, 4, Draw.WHITE);
            hits.add(new Hit(CX, y, CW, 18, () -> {
                if (!packPicks.remove(pack.getId())) packPicks.add(pack.getId());
            }));
        }
        button(g, CX, 214, CW / 2 - 4, 22, "Apply", Draw.GOLD, true, () -> {
            repo.setSelected(packPicks);
            minecraft.options.updateResourcePacks(repo);
            packPicks = null;
        });
        button(g, CX + CW / 2 + 4, 214, CW / 2 - 4, 22, "Full pack screen", Draw.CYAN, false, () ->
                minecraft.setScreen(new PackSelectionScreen(repo, r -> {
                    minecraft.options.updateResourcePacks(r);
                    minecraft.setScreen(new MenuScreen());
                }, minecraft.getResourcePackDirectory(), Component.translatable("resourcePack.title"))));
    }

    private void settings(GuiGraphics g) {
        Config c = StreamMoney.config;
        title(g, "Settings", "Saved automatically");
        label(g, "Confirm /pay from", 44);
        field(g, confirmAt, CX + 102, 44, 90);
        Draw.str(g, "Asks you before paying " + Money.format(c.confirmAt) + " or more.", CX, 66, Draw.MUTED);
        label(g, "Auction card at", 86);
        String[] sides = {"Left", "Middle", "Right"};
        for (int i = 0; i < 3; i++) {
            int side = i;
            chip(g, CX + 102 + i * 50, 86, 46, sides[i], c.cardSide == side, () -> { c.cardSide = side; c.save(); });
        }
        label(g, "Card size", 108);
        int[] sizes = {60, 75, 90, 110};
        for (int i = 0; i < sizes.length; i++) {
            int s = sizes[i];
            chip(g, CX + 102 + i * 38, 108, 34, s + "%", c.cardSize == s, () -> { c.cardSize = s; c.save(); });
        }
    }

    // ---------- input ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        float x = ((float) event.x() - originX) / scale, y = ((float) event.y() - originY) / scale;
        focused = null;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (x >= h.x() && x < h.x() + h.w() && y >= h.y() && y < h.y() + h.h()) {
                Sounds.play(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1f, 0.3f);
                h.action().run();
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scrollTarget -= (float) sy * (tab == Tab.PACKS ? 20 : CELL * 2);
        return true;
    }

    private void typed(Field f) {
        if (f == search) scrollTarget = 0;
        Config c = StreamMoney.config;
        if (f == confirmAt) Money.parse(f.text).ifPresent(v -> {
            if (v > 0) {
                c.confirmAt = v;
                c.save();
            }
        });
        if (f == minAlert) {
            c.minAlert = Money.parse(f.text).orElse(0);
            c.save();
        }
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (focused != null && focused.text.length() < focused.max && event.codepoint() >= 32) {
            focused.text += Character.toString(event.codepoint());
            typed(focused);
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (focused != null) {
            if (event.key() == GLFW.GLFW_KEY_BACKSPACE && !focused.text.isEmpty()) {
                focused.text = focused.text.substring(0, focused.text.length() - 1);
                typed(focused);
            }
            if (event.key() == GLFW.GLFW_KEY_ESCAPE || event.key() == GLFW.GLFW_KEY_ENTER) focused = null;
            return true;
        }
        if (StreamMoney.menuKey.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
