package dev.streammoney;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import org.lwjgl.glfw.GLFW;

public class StreamMoney implements ClientModInitializer {
    static Config config;
    static final Stats stats = new Stats();
    /** The running auction, or null. */
    static AuctionRun run;
    static KeyMapping menuKey;
    /** The last chat message that looked like it was about money, to help when alerts don't match. */
    static String lastMoneyMessage = "";

    private static String heldCommand;
    private static boolean sendingConfirmed;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("streammoney", "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.streammoney.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) onMessage(message.getString());
        });

        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> {
            if (sendingConfirmed || !Money.needsConfirm(command, config.confirmAt)) return true;
            heldCommand = command; // popup opens next tick, after chat has closed
            return false;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (heldCommand != null) {
                client.setScreen(new ConfirmPayScreen(heldCommand));
                heldCommand = null;
            }
            while (menuKey.consumeClick()) client.setScreen(new MenuScreen());
            tickAuction();
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("streammoney", "overlay"),
                (graphics, delta) -> Hud.render(graphics));
    }

    static void sendConfirmed(String command) {
        Minecraft client = Minecraft.getInstance();
        if (client.getConnection() == null) return;
        sendingConfirmed = true;
        try {
            client.getConnection().sendCommand(command);
        } finally {
            sendingConfirmed = false;
        }
    }

    static void onMessage(String raw) {
        String text = raw.trim();
        String lower = text.toLowerCase();
        if (lower.contains("paid") || lower.contains("$")) lastMoneyMessage = text;
        Matcher m;
        try {
            m = Pattern.compile(config.payPattern).matcher(text);
        } catch (PatternSyntaxException e) {
            return;
        }
        if (!m.find() || m.groupCount() < 2) return;
        long amount = Money.parse(m.group(2)).orElse(0);
        if (amount > 0) received(m.group(1), amount);
    }

    static void received(String player, long amount) {
        stats.add(player, amount);
        if (run != null && !run.preview) run.bid(player, amount);
        if (amount >= config.minAlert) Alerts.add(player, amount);
    }

    static void startAuction(Item item, long worth, long minBid, long durationMs, boolean preview) {
        AuctionHud.result = null;
        Alerts.clear();
        run = new AuctionRun(item, worth, minBid, durationMs, preview);
        Sounds.levelUp();
    }

    static void cancelAuction() { run = null; }

    static void finishAuction() {
        if (run == null) return;
        AuctionRun done = run;
        run = null;
        String winner = done.auction.end();
        AuctionHud.show(new AuctionHud.Result(done.item, done.itemName, winner,
                done.auction.topAmount(), done.preview, Clock.now()));
    }

    private static void tickAuction() {
        if (run == null) return;
        if (run.preview) {
            // made-up bids so the animations can be tried without two real bidders
            long age = Clock.now() - run.startedAt;
            long length = run.endsAt - run.startedAt;
            String[] names = {"DemoAlex", "DemoSam", "DemoKim", "DemoAlex", "DemoSam"};
            long[] units = {2, 3, 5, 6, 8};
            if (run.demoStep < names.length && age > length * (run.demoStep + 1) / 7) {
                run.bid(names[run.demoStep], run.minBid * units[run.demoStep] / 2);
                run.demoStep++;
            }
        }
        if (Clock.now() >= run.endsAt) finishAuction();
    }
}
