package dev.streammoney;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.item.ItemStack;

final class Hud {
    private static final long SHOW_MS = 5000;
    private static final int[] COLORS = {0xFFFFD54A, 0xFF5CE1E6, 0xFFFF6B9A, 0xFF7CFC7C};
    private static StreamMoney.Alert current;
    private static long startedAt;

    static void render(GuiGraphics g) {
        renderAlert(g);
        renderAuction(g);
    }

    private static void renderAlert(GuiGraphics g) {
        long now = System.currentTimeMillis();
        if (current == null || now - startedAt > SHOW_MS) {
            current = StreamMoney.alerts.poll();
            if (current == null) return;
            startedAt = now;
            StreamMoney.playSound();
        }
        Minecraft client = Minecraft.getInstance();
        long age = now - startedAt;
        double slide = Math.min(1.0, Math.min(age, SHOW_MS - age) / 300.0);
        int width = client.font.width(current.text()) + 40;
        int x = (g.guiWidth() - width) / 2;
        boolean bottom = StreamMoney.config.alertsAtBottom;
        int rest = bottom ? g.guiHeight() - 90 : 20;
        int hidden = bottom ? g.guiHeight() : -30;
        int y = (int) (hidden + (rest - hidden) * Math.max(0, slide));

        g.fill(x, y, x + width, y + 26, 0xE0101018);
        g.fill(x, y + 24, x + width, y + 26, COLORS[0]);
        PlayerInfo info = client.getConnection() == null ? null
                : client.getConnection().getPlayerInfo(current.player());
        if (info != null) PlayerFaceRenderer.draw(g, info.getSkin(), x + 5, y + 5, 16);
        g.drawString(client.font, current.text(), x + 28, y + 9, 0xFFFFFFFF);

        // more confetti for bigger payments
        int pieces = current.amount() >= 10_000_000L ? 120 : current.amount() >= 1_000_000L ? 60 : 25;
        for (int i = 0; i < pieces; i++) {
            int cx = x - 30 + (i * 47) % (width + 60);
            int cy = y + 26 + (int) ((age / 20 + (i * 29) % 60) % 80);
            g.fill(cx, cy, cx + 2, cy + 3, COLORS[i % COLORS.length]);
        }
    }

    private static void renderAuction(GuiGraphics g) {
        Auction auction = StreamMoney.auction;
        if (auction == null) return;
        Minecraft client = Minecraft.getInstance();
        ItemStack stack = StreamMoney.auctionItem.getDefaultInstance();
        long left = Math.max(0, (StreamMoney.auctionEndsAt - System.currentTimeMillis() + 999) / 1000);
        String top = auction.topBidder();
        String[] lines = {
                "AUCTION: " + stack.getHoverName().getString(),
                "Worth: " + money(StreamMoney.auctionWorth),
                "Minimum bid: " + money(StreamMoney.auctionMin),
                "Top: " + (top == null ? "no bids yet" : top),
                "Time left: " + left / 60 + ":" + String.format("%02d", left % 60),
                "/pay me to bid - 2 bidders needed"
        };
        g.fill(6, 6, 190, 76, 0xC0101018);
        g.renderItem(stack, 168, 10);
        for (int i = 0; i < lines.length; i++) {
            g.drawString(client.font, lines[i], 10, 11 + i * 11, i == 0 ? COLORS[0] : 0xFFFFFFFF);
        }
    }

    static String money(long v) {
        return "$" + String.format("%,d", v);
    }
}
