package dev.streammoney;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

final class Hud {
    static void render(GuiGraphics g) {
        // the menu draws its own spinning block, and only one can be on screen
        if (Minecraft.getInstance().screen instanceof MenuScreen) return;
        boolean auction = AuctionHud.showing();
        if (StreamMoney.config.showSupporters) supporters(g);
        AuctionHud.render(g);
        Alerts.render(g, auction);
    }

    private static void supporters(GuiGraphics g) {
        List<Stats.Entry> top = StreamMoney.stats.top(3);
        if (top.isEmpty()) return;
        int w = 118, h = 17 + top.size() * 13;
        int x = StreamMoney.config.cardSide == 0 ? g.guiWidth() - w - 6 : 6;
        int y = g.guiHeight() / 2 - h / 2;
        Draw.panel(g, x, y, w, h, 8, 0xC00E1020, Draw.alpha(Draw.GOLD, 0.6f));
        Draw.str(g, "TOP SUPPORTERS", x + 7, y + 5, 1f, Draw.GOLD, true);
        for (int i = 0; i < top.size(); i++) {
            Stats.Entry e = top.get(i);
            int ry = y + 17 + i * 13;
            Draw.head(g, e.player(), x + 6, ry, 10);
            String value = Money.format(e.amount());
            int vw = Draw.width(value, 1f, false);
            Draw.str(g, Draw.fit(e.player(), w - vw - 30), x + 20, ry + 1, Draw.WHITE);
            Draw.str(g, value, x + w - 6 - vw, ry + 1, Draw.GREEN);
        }
    }
}
