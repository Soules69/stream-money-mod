package dev.streammoney;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class SettingsScreen extends Screen {
    private EditBox confirmAt, minAlert, volume;

    SettingsScreen() {
        super(Component.literal("Stream Money settings"));
    }

    @Override
    protected void init() {
        Config c = StreamMoney.config;
        confirmAt = box(40, "" + c.confirmAt);
        minAlert = box(70, "" + c.minAlert);
        volume = box(100, "" + Math.round(c.volume * 100));
        addRenderableWidget(Button.builder(position(), b -> {
            c.alertsAtBottom = !c.alertsAtBottom;
            b.setMessage(position());
        }).bounds(width / 2 - 100, 130, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Test alert"), b -> {
            save();
            StreamMoney.alert(minecraft.player.getGameProfile().name(), "TestPlayer paid you $50M!", 50_000_000L);
            onClose();
        }).bounds(width / 2 - 100, 155, 95, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Save"), b -> {
            save();
            onClose();
        }).bounds(width / 2 + 5, 155, 95, 20).build());
    }

    private EditBox box(int y, String value) {
        EditBox box = new EditBox(font, width / 2, y, 100, 20, Component.empty());
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private Component position() {
        return Component.literal("Alert position: " + (StreamMoney.config.alertsAtBottom ? "bottom" : "top"));
    }

    private void save() {
        Config c = StreamMoney.config;
        c.confirmAt = Money.parse(confirmAt.getValue()).orElse(c.confirmAt);
        c.minAlert = Money.parse(minAlert.getValue()).orElse(c.minAlert);
        long v = Money.parse(volume.getValue()).orElse(Math.round(c.volume * 100));
        c.volume = Math.min(100, v) / 100f;
        c.save();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 15, 0xFFFFFFFF);
        String[] labels = {"Confirm /pay from", "Smallest alert", "Volume (0-100)"};
        for (int i = 0; i < labels.length; i++) {
            g.drawString(font, labels[i], width / 2 - 110, 46 + i * 30, 0xFFFFFFFF);
        }
    }
}
