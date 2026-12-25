package dev.streammoney;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

final class AuctionScreen extends Screen {
    private static final int RESULTS = 5;
    private EditBox search, worth, minBid, minutes;
    private final List<Button> results = new ArrayList<>();
    private final Item[] shown = new Item[RESULTS];
    private Item selected;
    private String status = "";

    AuctionScreen() {
        super(Component.literal("Block auction"));
    }

    @Override
    protected void init() {
        results.clear();
        if (StreamMoney.auction != null) {
            addRenderableWidget(Button.builder(Component.literal("Cancel running auction"), b -> {
                StreamMoney.auction = null;
                onClose();
            }).bounds(width / 2 - 100, height / 2, 200, 20).build());
            return;
        }
        search = box(width / 2 - 155, 35, 150);
        for (int i = 0; i < RESULTS; i++) {
            int index = i;
            results.add(addRenderableWidget(Button.builder(Component.empty(), b -> selected = shown[index])
                    .bounds(width / 2 - 155, 60 + i * 22, 150, 20).build()));
        }
        worth = box(width / 2 + 55, 35, 100);
        minBid = box(width / 2 + 55, 60, 100);
        minutes = box(width / 2 + 55, 85, 100);
        minutes.setValue("2");
        addRenderableWidget(Button.builder(Component.literal("Start auction"), b -> start())
                .bounds(width / 2 + 5, 115, 150, 20).build());
        search.setResponder(this::filter);
        filter("");
    }

    private EditBox box(int x, int y, int w) {
        return addRenderableWidget(new EditBox(font, x, y, w, 20, Component.empty()));
    }

    private void filter(String query) {
        String q = query.toLowerCase(Locale.ROOT);
        int n = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            Item item = block.asItem();
            if (item == Items.AIR) continue;
            String name = item.getDefaultInstance().getHoverName().getString();
            if (!name.toLowerCase(Locale.ROOT).contains(q)) continue;
            shown[n] = item;
            results.get(n).setMessage(Component.literal(name));
            results.get(n).visible = true;
            if (++n == RESULTS) break;
        }
        for (; n < RESULTS; n++) results.get(n).visible = false;
    }

    private void start() {
        long value = Money.parse(worth.getValue()).orElse(0);
        long min = Money.parse(minBid.getValue()).orElse(0);
        long mins = Money.parse(minutes.getValue()).orElse(0);
        if (selected == null) status = "Pick a block first";
        else if (!minecraft.player.getInventory().hasAnyMatching(s -> s.is(selected)))
            status = "You need that block in your inventory";
        else if (value <= 0 || min <= 0) status = "Enter worth and minimum bid";
        else if (mins < 1 || mins > 60) status = "Minutes: 1 to 60";
        else {
            StreamMoney.auction = new Auction(min);
            StreamMoney.auctionItem = selected;
            StreamMoney.auctionWorth = value;
            StreamMoney.auctionMin = min;
            StreamMoney.auctionEndsAt = System.currentTimeMillis() + mins * 60_000;
            onClose();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 15, 0xFFFFFFFF);
        if (StreamMoney.auction != null) return;
        g.drawString(font, "Worth", width / 2 + 5, 41, 0xFFFFFFFF);
        g.drawString(font, "Min bid", width / 2 + 5, 66, 0xFFFFFFFF);
        g.drawString(font, "Minutes", width / 2 + 5, 91, 0xFFFFFFFF);
        if (selected != null) g.renderItem(selected.getDefaultInstance(), width / 2 + 5, 145);
        g.drawString(font, status, width / 2 + 25, 150, 0xFFFF6B6B);
    }
}
