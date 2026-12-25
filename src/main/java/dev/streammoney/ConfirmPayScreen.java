package dev.streammoney;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class ConfirmPayScreen extends Screen {
    private final String command;
    private Button confirm;
    private int ticks;

    ConfirmPayScreen(String command) {
        super(Component.literal("Confirm payment"));
        this.command = command;
    }

    @Override
    protected void init() {
        confirm = addRenderableWidget(Button.builder(Component.literal("Confirm"), b -> {
            onClose();
            StreamMoney.sendConfirmed(command);
        }).bounds(width / 2 - 105, height / 2 + 10, 100, 20).build());
        confirm.active = ticks >= 20; // 1 second, so a double-click can't pay
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
                .bounds(width / 2 + 5, height / 2 + 10, 100, 20).build());
    }

    @Override
    public void tick() {
        if (++ticks >= 20) confirm.active = true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        String[] p = command.trim().split("\\s+");
        String text = "Pay " + p[1] + " " + Hud.money(Money.parse(p[2]).orElse(0)) + "?";
        g.drawCenteredString(font, text, width / 2, height / 2 - 20, 0xFFFFD54A);
    }
}
