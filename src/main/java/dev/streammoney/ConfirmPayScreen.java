package dev.streammoney;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** "Are you sure?" popup for large /pay commands. */
final class ConfirmPayScreen extends Screen {
    private final String command;
    private final long openedAt = Clock.now();

    ConfirmPayScreen(String command) {
        super(Component.literal("Confirm payment"));
        this.command = command;
    }

    /** Confirm unlocks after 1 second, so a double-click can't pay. */
    private boolean ready() { return Clock.now() - openedAt >= 1000; }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xB0100610);
    }

    private boolean over(double x, double y, int bx) {
        return x >= bx && x < bx + 100 && y >= height / 2 + 24 && y < height / 2 + 46;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        String[] p = command.trim().split("\\s+");
        float in = Draw.easeBack((Clock.now() - openedAt) / 300f);
        Draw.push(g, width / 2f, height / 2f, 0.8f + 0.2f * in);
        Draw.glow(g, -120, -62, 240, 124, 14, Draw.ORANGE, 1.6f);
        Draw.panel(g, -120, -62, 240, 124, 14, Draw.BG, Draw.ORANGE);
        Draw.center(g, "BIG PAYMENT - ARE YOU SURE?", 0, -52, 1, Draw.ORANGE, true);
        Draw.head(g, p[1], -12, -38, 24);
        Draw.center(g, "Pay " + p[1], 0, -9, 1.1f, Draw.WHITE, false);
        Draw.center(g, Money.format(Money.parse(p[2]).orElse(0)), 0, 3, 2.2f, Draw.GOLD, true);
        Draw.pop(g);

        int y = height / 2 + 24;
        int left = width / 2 - 105, right = width / 2 + 5;
        float wait = Draw.clamp((Clock.now() - openedAt) / 1000f);
        Draw.round(g, left, y, 100, 22, 7, ready() ? over(mouseX, mouseY, left) ? 0xFF8CFFB0 : Draw.GREEN : Draw.PANEL_LIGHT);
        if (!ready()) Draw.round(g, left + 4, y + 18, (int) (92 * wait), 2, 1, Draw.GREEN);
        Draw.center(g, "Confirm", left + 50, y + 7, 1, ready() ? 0xFF07210F : Draw.MUTED, true);
        Draw.round(g, right, y, 100, 22, 7, over(mouseX, mouseY, right) ? Draw.RED : Draw.PANEL_LIGHT);
        Draw.center(g, "Cancel", right + 50, y + 7, 1, Draw.WHITE, true);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (over(event.x(), event.y(), width / 2 - 105) && ready()) {
            onClose();
            StreamMoney.sendConfirmed(command);
        } else if (over(event.x(), event.y(), width / 2 + 5)) {
            onClose();
        }
        return true;
    }
}
